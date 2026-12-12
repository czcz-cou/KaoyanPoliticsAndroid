package com.md16.politics.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.SystemClock
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import com.md16.politics.data.HandbookRepository
import com.md16.politics.data.HandbookStore
import com.md16.politics.data.QuestionRepository
import com.md16.politics.data.StudyStore
import com.md16.politics.data.XiFocusRepository
import com.md16.politics.data.XiFocusStore
import com.md16.politics.data.Xiao4Repository
import com.md16.politics.data.Xiao4Store
import com.md16.politics.model.AudioLoopMode
import com.md16.politics.model.AudioPlayScope
import com.md16.politics.model.AudioTrackItem
import com.md16.politics.model.CustomTTSConfig
import com.md16.politics.model.HandbookSubject
import com.md16.politics.model.HandbookTopic
import com.md16.politics.model.OfflineAudioManifest
import com.md16.politics.model.OfflineTrack
import com.md16.politics.model.OfflineVoicePack
import com.md16.politics.model.SleepTimerOption
import com.md16.politics.model.SpeechSegment
import com.md16.politics.model.StudyBook
import com.md16.politics.model.SubQuestion
import com.md16.politics.model.SubjectCategory
import com.md16.politics.model.VoiceProfile
import com.md16.politics.model.XiFocusSection
import com.md16.politics.model.XiFocusTopic
import com.md16.politics.model.Xiao4AudioSource
import com.md16.politics.model.Xiao4Question
import com.md16.politics.model.Xiao4SubQuestion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

data class AudioUiState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isSynthesizingOnline: Boolean = false,
    val lastPlaybackError: String? = null,
    val currentBook: StudyBook = StudyBook.MD16,
    val currentTrackItem: AudioTrackItem? = null,
    val currentSubQuestion: SubQuestion? = null,
    val currentSegmentIndex: Int = 0,
    val segments: List<SpeechSegment> = emptyList(),
    val offlineVoices: List<VoiceProfile> = emptyList(),
    val customOnlineVoice: VoiceProfile? = null,
    val availableVoices: List<VoiceProfile> = emptyList(),
    val activeVoice: VoiceProfile? = null,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingSeconds: Int? = null,
    val isPreviewingVoiceId: String? = null
) {
    val hasActiveSession: Boolean
        get() = (currentTrackItem != null || currentSubQuestion != null) &&
            (isPlaying || isPaused || isSynthesizingOnline)

    val isOnlineOnlyBook: Boolean get() = currentBook != StudyBook.MD16
    val isUsingCustomOnlineVoice: Boolean get() = activeVoice?.id == AudioPlaybackManager.CUSTOM_ONLINE_VOICE_ID
    val isUsingOnlinePipelineForCurrentTrack: Boolean get() = isOnlineOnlyBook || isUsingCustomOnlineVoice
    val isCustomOnlineReady: Boolean get() = customOnlineVoice != null

    val effectiveVoiceDisplayName: String
        get() = if (isOnlineOnlyBook) {
            customOnlineVoice?.displayName ?: "未配置在线大模型语音"
        } else {
            activeVoice?.displayName ?: "晴岚 · 温柔陪伴女声"
        }

    val effectiveVoiceBadge: String
        get() = if (isOnlineOnlyBook) {
            if (customOnlineVoice != null) "在线大模型" else "待配置"
        } else {
            activeVoice?.badge ?: "离线真人感"
        }

    val currentSegment: SpeechSegment? get() = segments.getOrNull(currentSegmentIndex)
    val currentParagraphIndex: Int? get() = currentSegment?.paragraphIndex
    val progressFraction: Float
        get() = if (segments.isEmpty()) 0f else (currentSegmentIndex + 1).toFloat() / segments.size.toFloat()

    val activeMiniTitle: String
        get() = currentTrackItem?.let { item ->
            if (item.book == StudyBook.MD16) {
                "${item.shortCode} · ${item.subtitle}"
            } else {
                "${item.book.title} · ${item.shortCode}"
            }
        } ?: currentSubQuestion?.let { "${it.shortCode} · ${it.mindMapTitle}" } ?: "魔笛16题"

    val activeMiniSubtitle: String
        get() = when {
            isSynthesizingOnline -> "正在合成在线语音…"
            currentSegment != null -> currentSegment!!.displayText
            currentTrackItem != null -> currentTrackItem!!.title
            else -> currentSubQuestion?.question.orEmpty()
        }
}

class AudioPlaybackManager(
    private val context: Context,
    private val repository: QuestionRepository,
    private val store: StudyStore,
    private val xiao4Repository: Xiao4Repository? = null,
    private val handbookRepository: HandbookRepository? = null,
    private val xiFocusRepository: XiFocusRepository? = null,
    private val xiao4Store: Xiao4Store? = null,
    private val handbookStore: HandbookStore? = null,
    private val xiFocusStore: XiFocusStore? = null
) {
    val customClient = CustomTTSClient(context)

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(AudioUiState())
    val uiState: StateFlow<AudioUiState> = _uiState.asStateFlow()

    private var packsById: Map<String, OfflineVoicePack> = emptyMap()
    private var mediaPlayer: MediaPlayer? = null
    private var currentTrack: OfflineTrack? = null
    private var tickJob: Job? = null
    private var lastSeekMillis: Long = 0L
    private var isAdvancingTrack = false

    private var onlinePlayToken: String = ""
    private var onlineSynthJob: Job? = null
    private var onlinePrefetchJob: Job? = null

    private var previewPlayer: MediaPlayer? = null
    private var previewJob: Job? = null

    private var sleepJob: Job? = null
    private var sleepDeadlineElapsedMs: Long? = null

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var resumeOnFocusGain = false
    private var isDucked = false
    private var noisyReceiverRegistered = false

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                if (_uiState.value.isPlaying) pause()
            }
        }
    }

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                resumeOnFocusGain = false
                isDucked = false
                if (_uiState.value.isPlaying || _uiState.value.isSynthesizingOnline) pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                isDucked = false
                if (_uiState.value.isPlaying || _uiState.value.isSynthesizingOnline) {
                    resumeOnFocusGain = true
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                isDucked = true
                runCatching { mediaPlayer?.setVolume(DUCK_VOLUME, DUCK_VOLUME) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                isDucked = false
                runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
                if (resumeOnFocusGain && _uiState.value.isPaused) {
                    resumeOnFocusGain = false
                    resume()
                }
            }
        }
    }

    init {
        loadManifest()
        rebuildVoicesAndSelectInitial()
    }

    fun isCustomOnlineReady(): Boolean = store.currentState.settings.customTTS.isReady

    private fun loadManifest() {
        try {
            val raw = context.assets.open("OfflineAudio/manifest.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val manifest = json.decodeFromString(OfflineAudioManifest.serializer(), raw)
            val keptVoices = filterSupportedOfflineVoices(manifest.voices)
            packsById = keptVoices.associateBy { it.id }
            val profiles = keptVoices.map {
                VoiceProfile(
                    id = it.id,
                    displayName = it.name,
                    subtitle = it.subtitle,
                    badge = it.badge,
                    isOnline = false
                )
            }
            _uiState.update { it.copy(offlineVoices = profiles) }
        } catch (e: Exception) {
            runCatching { Log.w(TAG, "OfflineAudio manifest unavailable", e) }
        }
    }

    private fun buildCustomVoiceProfile(): VoiceProfile? {
        val cfg = store.currentState.settings.customTTS
        if (!cfg.isReady) return null
        return VoiceProfile(
            id = CUSTOM_ONLINE_VOICE_ID,
            displayName = cfg.effectiveDisplayName,
            subtitle = "${cfg.protocolType.title} · 全四套资料通用 · 自动本地缓存秒播",
            badge = "在线＋缓存",
            isOnline = true
        )
    }

    private fun rebuildVoicesAndSelectInitial() {
        val offline = _uiState.value.offlineVoices
        val custom = buildCustomVoiceProfile()
        val all = if (custom != null) offline + custom else offline
        val preferred = store.currentState.settings.selectedVoiceId
            ?.takeUnless { it in REMOVED_VOICE_IDS }
        val chosen = all.firstOrNull { it.id == preferred } ?: offline.firstOrNull() ?: all.firstOrNull()
        if (chosen != null && store.currentState.settings.selectedVoiceId != chosen.id) {
            store.updateSettings { it.copy(selectedVoiceId = chosen.id) }
        }
        val initialSq = store.currentState.lastStudiedSubQuestionId
            ?.let { repository.subQuestion(it) }
            ?: repository.allSubQuestions.firstOrNull()
        _uiState.update {
            it.copy(
                customOnlineVoice = custom,
                availableVoices = all,
                activeVoice = chosen,
                currentBook = StudyBook.MD16,
                currentSubQuestion = initialSq,
                currentTrackItem = initialSq?.let { sq -> makeTrackItem(sq) }
            )
        }
    }

    // MARK: - Book & Voice Selection

    fun selectBook(book: StudyBook) {
        val cur = _uiState.value
        if (cur.currentBook == book && cur.currentTrackItem?.book == book) return
        stopPreview()
        teardownPlayer()
        abandonAudioFocus()
        unregisterNoisyReceiver()
        val nextItem = defaultTrackItem(book)
        val nextSq = if (book == StudyBook.MD16) nextItem?.let { repository.subQuestion(it.rawId) } else null
        _uiState.update {
            it.copy(
                isPlaying = false,
                isPaused = false,
                isSynthesizingOnline = false,
                lastPlaybackError = null,
                currentBook = book,
                currentTrackItem = nextItem,
                currentSubQuestion = nextSq,
                segments = emptyList(),
                currentSegmentIndex = 0
            )
        }
        syncServiceState(active = false, allowForegroundStart = false)
    }

    fun refreshCustomVoiceAvailability(selectCustomIfReady: Boolean = false) {
        val offline = _uiState.value.offlineVoices
        val custom = buildCustomVoiceProfile()
        val all = if (custom != null) offline + custom else offline
        _uiState.update { it.copy(customOnlineVoice = custom, availableVoices = all) }

        if (selectCustomIfReady && custom != null) {
            _uiState.update { it.copy(lastPlaybackError = null) }
            if (_uiState.value.currentBook == StudyBook.MD16) {
                selectVoice(custom)
            } else {
                _uiState.update { it.copy(activeVoice = custom) }
                store.updateSettings { it.copy(selectedVoiceId = custom.id) }
            }
        } else if (_uiState.value.activeVoice?.id == CUSTOM_ONLINE_VOICE_ID) {
            if (custom != null) {
                _uiState.update { it.copy(activeVoice = custom) }
            } else {
                offline.firstOrNull()?.let { selectVoice(it) }
            }
        }
    }

    fun switchToDefaultOfflineVoice() {
        _uiState.update { it.copy(lastPlaybackError = null) }
        _uiState.value.offlineVoices.firstOrNull()?.let { selectVoice(it) }
    }

    fun selectVoice(profile: VoiceProfile) {
        val state = _uiState.value
        val wasPlaying = state.isPlaying || state.isSynthesizingOnline
        val currentItem = state.currentTrackItem
        val currentPara = state.currentParagraphIndex

        _uiState.update { it.copy(activeVoice = profile, lastPlaybackError = null) }
        store.updateSettings { it.copy(selectedVoiceId = profile.id) }
        stopPreview()

        if (wasPlaying && currentItem != null && currentItem.book == StudyBook.MD16) {
            playItem(item = currentItem, startingAtParagraph = currentPara)
        }
    }

    fun previewVoice(profile: VoiceProfile) {
        if (profile.isOnline) {
            val cfg = store.currentState.settings.customTTS
            if (!cfg.isReady) return
            scope.launch { previewCustomConfig(cfg) }
            return
        }

        if (_uiState.value.isPlaying) pause()
        stopPreview()

        val pack = packsById[profile.id] ?: return
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(buildSpeechAttributes())
                context.assets.openFd("OfflineAudio/${pack.sampleFile}").use { afd ->
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                setOnErrorListener { _, _, _ ->
                    stopPreview()
                    true
                }
                prepare()
                seekTo((pack.sampleStartSec * 1000).toLong(), MediaPlayer.SEEK_CLOSEST)
            }
            previewPlayer = player
            _uiState.update { it.copy(isPreviewingVoiceId = profile.id) }
            player.start()

            val endMs = (pack.sampleEndSec * 1000).toLong()
            previewJob = scope.launch {
                while (isActive && previewPlayer === player) {
                    val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(endMs)
                    if (pos >= endMs || !player.isPlaying) {
                        stopPreview()
                        break
                    }
                    delay(80)
                }
            }
        } catch (e: Exception) {
            runCatching { Log.e(TAG, "Preview playback failed", e) }
            stopPreview()
        }
    }

    suspend fun previewCustomConfig(config: CustomTTSConfig): Result<Unit> {
        if (_uiState.value.isPlaying) pause()
        stopPreview()

        _uiState.update { it.copy(isPreviewingVoiceId = CUSTOM_ONLINE_VOICE_ID) }
        val sampleText = "任何成功的实践，都是真理尺度与价值尺度的统一。"
        return try {
            val file = customClient.synthesizeOrCached(sampleText, config)
            if (_uiState.value.isPreviewingVoiceId != CUSTOM_ONLINE_VOICE_ID) return Result.success(Unit)
            val player = MediaPlayer().apply {
                setAudioAttributes(buildSpeechAttributes())
                setDataSource(file.absolutePath)
                setOnErrorListener { _, _, _ ->
                    runCatching { file.delete() }
                    stopPreview()
                    true
                }
                prepare()
                setOnCompletionListener { stopPreview() }
            }
            previewPlayer = player
            player.start()
            Result.success(Unit)
        } catch (e: Exception) {
            stopPreview()
            Result.failure(e)
        }
    }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
        runCatching { previewPlayer?.stop() }
        runCatching { previewPlayer?.release() }
        previewPlayer = null
        _uiState.update { it.copy(isPreviewingVoiceId = null) }
    }

    // MARK: - Playback Controls (All 4 Study Books)

    fun isCurrentTrack(
        book: StudyBook,
        rawId: String,
        state: AudioUiState = _uiState.value
    ): Boolean {
        val active = state.isPlaying || state.isPaused || state.isSynthesizingOnline
        if (!active) return false
        state.currentTrackItem?.let { item ->
            return item.book == book && item.rawId == rawId
        }
        return book == StudyBook.MD16 && state.currentSubQuestion?.id == rawId
    }

    fun isPlayingParagraph(
        book: StudyBook,
        rawId: String,
        paragraphIndex: Int,
        expectedKind: SpeechSegment.Kind? = null,
        state: AudioUiState = _uiState.value
    ): Boolean {
        if (!state.isPlaying && !state.isSynthesizingOnline) return false
        val matchesTrack = state.currentTrackItem?.let { it.book == book && it.rawId == rawId }
            ?: (book == StudyBook.MD16 && state.currentSubQuestion?.id == rawId)
        if (!matchesTrack) return false
        val seg = state.currentSegment ?: return false
        if (seg.paragraphIndex != paragraphIndex) return false
        if (expectedKind != null && seg.kind != expectedKind) return false
        return true
    }

    fun play(
        subQuestion: SubQuestion,
        startingAtParagraph: Int? = null,
        overrideScope: AudioPlayScope? = null
    ) {
        playItem(
            item = makeTrackItem(subQuestion),
            startingAtParagraph = startingAtParagraph,
            overrideScope = overrideScope
        )
    }

    fun playXiao4(
        question: Xiao4Question,
        subQuestion: Xiao4SubQuestion,
        source: Xiao4AudioSource? = null,
        startingAtParagraph: Int? = null,
        overrideScope: AudioPlayScope? = null
    ) {
        playItem(
            item = makeTrackItem(question, subQuestion, source),
            startingAtParagraph = startingAtParagraph,
            overrideScope = overrideScope
        )
    }

    fun playHandbook(
        topic: HandbookTopic,
        startingAtParagraph: Int? = null,
        overrideScope: AudioPlayScope? = null
    ) {
        playItem(
            item = makeTrackItem(topic),
            startingAtParagraph = startingAtParagraph,
            overrideScope = overrideScope
        )
    }

    fun playXiFocus(
        topic: XiFocusTopic,
        startingAtParagraph: Int? = null,
        overrideScope: AudioPlayScope? = null
    ) {
        playItem(
            item = makeTrackItem(topic),
            startingAtParagraph = startingAtParagraph,
            overrideScope = overrideScope
        )
    }

    fun playItem(
        item: AudioTrackItem,
        startingAtParagraph: Int? = null,
        overrideScope: AudioPlayScope? = null
    ) {
        stopPreview()
        teardownPlayer()
        isAdvancingTrack = false

        val playScope = overrideScope ?: store.currentState.settings.audioScope
        markVisited(item)

        val md16Sq = if (item.book == StudyBook.MD16) repository.subQuestion(item.rawId) else null
        _uiState.update {
            it.copy(
                currentBook = item.book,
                currentTrackItem = item,
                currentSubQuestion = md16Sq,
                lastPlaybackError = null
            )
        }

        val useOnlinePipeline = (item.book != StudyBook.MD16) || _uiState.value.isUsingCustomOnlineVoice
        if (useOnlinePipeline) {
            startCustomOnlinePlayback(item, playScope, startingAtParagraph)
            return
        }

        val sq = md16Sq ?: run {
            stop()
            return
        }
        val voice = _uiState.value.activeVoice ?: _uiState.value.offlineVoices.firstOrNull()
        val pack = voice?.let { packsById[it.id] }
        val track = pack?.tracks?.get(sq.id)
        if (track == null) {
            _uiState.update {
                it.copy(
                    currentBook = StudyBook.MD16,
                    currentTrackItem = item,
                    currentSubQuestion = sq,
                    isPlaying = false,
                    isPaused = false,
                    segments = emptyList()
                )
            }
            return
        }

        val filtered = filterSegments(track, playScope)
        if (filtered.isEmpty()) {
            stop()
            return
        }

        val startIdx = startingAtParagraph?.let { p ->
            filtered.indexOfFirst { it.paragraphIndex == p }.takeIf { it >= 0 }
        } ?: 0

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(buildSpeechAttributes())
                context.assets.openFd("OfflineAudio/${track.file}").use { afd ->
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                prepare()
            }
            mediaPlayer = player
            currentTrack = track
            applyCurrentVolume(player)

            requestAudioFocus()
            registerNoisyReceiver()

            player.setOnErrorListener { mp, what, extra ->
                if (mediaPlayer === mp) {
                    runCatching { Log.e(TAG, "Offline MediaPlayer error: what=$what extra=$extra") }
                    teardownMediaPlayerOnly()
                    _uiState.update {
                        it.copy(
                            isPlaying = false,
                            isPaused = true,
                            lastPlaybackError = "离线音频解码异常（错误码 $what），请重试或切换在线大模型语音"
                        )
                    }
                    syncServiceState(active = true, allowForegroundStart = false)
                }
                true
            }

            player.setOnCompletionListener {
                if (mediaPlayer === player && _uiState.value.isPlaying && !isAdvancingTrack) {
                    isAdvancingTrack = true
                    handleFinishedTrack()
                }
            }

            _uiState.update {
                it.copy(
                    currentBook = StudyBook.MD16,
                    currentTrackItem = item,
                    currentSubQuestion = sq,
                    segments = filtered,
                    currentSegmentIndex = startIdx,
                    isPlaying = true,
                    isPaused = false,
                    isSynthesizingOnline = false
                )
            }

            seekAndStart(player, filtered[startIdx].startSec, shouldPlay = true)
            startTicker(player)
            syncServiceState(active = true, allowForegroundStart = true)
        } catch (e: Exception) {
            runCatching { Log.e(TAG, "Offline track play failed", e) }
            stop()
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        when {
            state.isPlaying || state.isSynthesizingOnline -> pause()
            state.isPaused && (state.currentTrackItem != null || state.currentSubQuestion != null) -> resume()
            else -> {
                val target = state.currentTrackItem ?: defaultTrackItem(state.currentBook)
                if (target != null) {
                    playItem(target)
                } else {
                    repository.allSubQuestions.firstOrNull()?.let { play(it) }
                }
            }
        }
    }

    fun pause() {
        if (!_uiState.value.isPlaying && !_uiState.value.isSynthesizingOnline) return
        onlinePlayToken = UUID.randomUUID().toString()
        onlineSynthJob?.cancel()
        onlinePrefetchJob?.cancel()
        runCatching { mediaPlayer?.pause() }
        _uiState.update { it.copy(isPlaying = false, isSynthesizingOnline = false, isPaused = true) }
        syncServiceState(active = true, allowForegroundStart = false)
    }

    fun resume() {
        val state = _uiState.value
        if (!state.isPaused) return
        val player = mediaPlayer
        if (player != null) {
            requestAudioFocus()
            applyCurrentVolume(player)
            applySpeedToPlayer(player)
            runCatching { player.start() }
            _uiState.update { it.copy(isPlaying = true, isPaused = false, lastPlaybackError = null) }
            syncServiceState(active = true, allowForegroundStart = true)
        } else if (state.isUsingOnlinePipelineForCurrentTrack && state.currentSegmentIndex in state.segments.indices) {
            playOnlineSegment(state.currentSegmentIndex)
        } else {
            state.currentTrackItem?.let { playItem(it) }
                ?: state.currentSubQuestion?.let { play(it) }
        }
    }

    fun stop() {
        teardownPlayer()
        abandonAudioFocus()
        unregisterNoisyReceiver()
        cancelSleepTimer()
        _uiState.update {
            it.copy(
                isPlaying = false,
                isPaused = false,
                isSynthesizingOnline = false,
                lastPlaybackError = null,
                currentSegmentIndex = 0
            )
        }
        syncServiceState(active = false, allowForegroundStart = false)
    }

    fun playNextTrack() {
        val state = _uiState.value
        val current = state.currentTrackItem ?: defaultTrackItem(state.currentBook) ?: return
        playItem(resolveNextTrack(current, respectLoop = false))
    }

    fun playPreviousTrack() {
        val state = _uiState.value
        val current = state.currentTrackItem ?: defaultTrackItem(state.currentBook) ?: return
        val queue = currentPlaylistItems(current.book)
        if (queue.isEmpty()) return
        val idx = queue.indexOfFirst { it.rawId == current.rawId }
        val prev = if (idx >= 0) {
            queue[(idx - 1 + queue.size) % queue.size]
        } else {
            queue.first()
        }
        playItem(preservingXiao4Source(prev, from = current))
    }

    fun jumpToSegment(index: Int) {
        val state = _uiState.value
        val segments = state.segments
        if (index !in segments.indices) return
        if (state.isUsingOnlinePipelineForCurrentTrack) {
            playOnlineSegment(index)
            return
        }
        val player = mediaPlayer ?: return
        _uiState.update { it.copy(currentSegmentIndex = index, isPlaying = true, isPaused = false) }
        requestAudioFocus()
        seekAndStart(player, segments[index].startSec, shouldPlay = true)
        syncServiceState(active = true, allowForegroundStart = true)
    }

    fun seekToMs(posMs: Long) {
        val state = _uiState.value
        if (state.isUsingOnlinePipelineForCurrentTrack) return
        val player = mediaPlayer ?: return
        val clamped = posMs.coerceAtLeast(0L)
        val sec = clamped / 1000.0
        val matchedIdx = state.segments.indexOfFirst { sec >= it.startSec - 0.05 && sec < it.endSec }
            .takeIf { it >= 0 }
            ?: state.segments.indexOfLast { sec >= it.startSec }.coerceAtLeast(0)
        if (matchedIdx in state.segments.indices) {
            _uiState.update { it.copy(currentSegmentIndex = matchedIdx) }
        }
        lastSeekMillis = SystemClock.elapsedRealtime()
        runCatching { player.seekTo(clamped, MediaPlayer.SEEK_CLOSEST) }
        syncServiceState(active = true, allowForegroundStart = false, metadataOnly = true)
    }

    fun currentPositionMs(): Long {
        val state = _uiState.value
        if (state.isUsingOnlinePipelineForCurrentTrack) {
            return if (state.segments.isEmpty()) PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN
            else (state.currentSegmentIndex * 1000L)
        }
        val player = mediaPlayer ?: return PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN
        return runCatching { player.currentPosition.toLong().coerceAtLeast(0L) }
            .getOrDefault(PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN)
    }

    fun currentDurationMs(): Long {
        val state = _uiState.value
        if (state.isUsingOnlinePipelineForCurrentTrack) {
            return if (state.segments.isEmpty()) 0L else state.segments.size * 1000L
        }
        val track = currentTrack
        if (track != null && track.durationSec > 0.0) {
            return (track.durationSec * 1000.0).toLong()
        }
        return runCatching { mediaPlayer?.duration?.toLong()?.coerceAtLeast(0L) ?: 0L }.getOrDefault(0L)
    }

    fun currentPlaybackRate(): Float =
        store.currentState.settings.speechRateMultiplier.coerceIn(0.75f, 1.5f)

    fun applyAudioSettingsChange() {
        val state = _uiState.value
        if (state.isUsingOnlinePipelineForCurrentTrack) {
            mediaPlayer?.let { if (state.isPlaying) applySpeedToPlayer(it) }
            val currentItem = state.currentTrackItem
            if (currentItem != null && state.hasActiveSession) {
                val effectiveItem = if (currentItem.book == StudyBook.XIAO4 && currentItem.xiao4Source != null) {
                    currentItem.copy(xiao4Source = null).also { updated ->
                        _uiState.update { it.copy(currentTrackItem = updated) }
                    }
                } else {
                    currentItem
                }
                val oldDisplay = state.currentSegment?.displayText
                val rebuilt = buildOnlineSegments(effectiveItem, store.currentState.settings.audioScope)
                val matchIdx = oldDisplay?.let { old -> rebuilt.indexOfFirst { it.displayText == old } }
                    ?.takeIf { it >= 0 }
                if (matchIdx != null) {
                    _uiState.update { it.copy(segments = rebuilt, currentSegmentIndex = matchIdx) }
                } else if (rebuilt.isNotEmpty()) {
                    _uiState.update { it.copy(segments = rebuilt, currentSegmentIndex = 0) }
                    if (state.isPlaying) playOnlineSegment(0)
                }
            }
            if (_uiState.value.hasActiveSession) {
                syncServiceState(active = true, allowForegroundStart = false, metadataOnly = true)
            }
            return
        }

        val player = mediaPlayer ?: return
        val track = currentTrack ?: return
        val playScope = store.currentState.settings.audioScope
        val oldDisplay = state.currentSegment?.displayText
        val newSegments = filterSegments(track, playScope)

        if (state.isPlaying) {
            applySpeedToPlayer(player)
        }

        val matchIdx = oldDisplay?.let { old -> newSegments.indexOfFirst { it.displayText == old } }
            ?.takeIf { it >= 0 }

        if (matchIdx != null) {
            _uiState.update { it.copy(segments = newSegments, currentSegmentIndex = matchIdx) }
        } else if (newSegments.isNotEmpty()) {
            _uiState.update { it.copy(segments = newSegments, currentSegmentIndex = 0) }
            seekAndStart(player, newSegments[0].startSec, shouldPlay = state.isPlaying)
        }
        syncServiceState(active = _uiState.value.hasActiveSession, allowForegroundStart = false, metadataOnly = true)
    }

    // MARK: - Playlists & Track Builders (All 4 Books)

    fun currentPlaylistQueue(): List<SubQuestion> {
        val mode = store.currentState.settings.audioLoopMode
        return when (mode) {
            AudioLoopMode.SEQUENTIAL_ALL, AudioLoopMode.SINGLE_SUB_QUESTION -> repository.allSubQuestions
            AudioLoopMode.SINGLE_TOPIC -> {
                val topicId = _uiState.value.currentSubQuestion?.topicId
                topicId?.let { repository.topic(it)?.subQuestions } ?: repository.allSubQuestions
            }
            AudioLoopMode.WEAK_AND_BOOKMARKED -> store.weakAndBookmarkedSubQuestions()
            AudioLoopMode.BOOKMARKED_ONLY -> {
                store.bookmarkedSubQuestions().ifEmpty { repository.allSubQuestions }
            }
        }
    }

    fun currentPlaylistItems(targetBook: StudyBook = _uiState.value.currentBook): List<AudioTrackItem> {
        val mode = store.currentState.settings.audioLoopMode
        val curItem = _uiState.value.currentTrackItem
        return when (targetBook) {
            StudyBook.MD16 -> currentPlaylistQueue().map { makeTrackItem(it) }

            StudyBook.XIAO4 -> {
                val repo = xiao4Repository ?: return emptyList()
                val all = repo.allSubItems
                val list = when (mode) {
                    AudioLoopMode.SEQUENTIAL_ALL, AudioLoopMode.SINGLE_SUB_QUESTION -> all
                    AudioLoopMode.SINGLE_TOPIC -> {
                        val qId = curItem?.takeIf { it.book == StudyBook.XIAO4 }?.groupId
                        qId?.let { repo.question(it) }?.let { q ->
                            q.subQuestions.map { sq -> com.md16.politics.model.Xiao4SubItem(q, sq) }
                        } ?: all
                    }
                    AudioLoopMode.WEAK_AND_BOOKMARKED -> xiao4Store?.weakAndBookmarkedItems() ?: all
                    AudioLoopMode.BOOKMARKED_ONLY -> {
                        xiao4Store?.bookmarkedItems()?.ifEmpty { all } ?: all
                    }
                }
                list.map { makeTrackItem(it.question, it.subQuestion) }
            }

            StudyBook.HANDBOOK -> {
                val repo = handbookRepository ?: return emptyList()
                val all = repo.topics
                val list = when (mode) {
                    AudioLoopMode.SEQUENTIAL_ALL, AudioLoopMode.SINGLE_SUB_QUESTION -> all
                    AudioLoopMode.SINGLE_TOPIC -> {
                        val subjRaw = curItem?.takeIf { it.book == StudyBook.HANDBOOK }?.groupId
                        val subj = HandbookSubject.entries.firstOrNull { it.shortName == subjRaw }
                        subj?.let { repo.topicsIn(it).ifEmpty { all } } ?: all
                    }
                    AudioLoopMode.WEAK_AND_BOOKMARKED -> handbookStore?.weakAndBookmarkedTopics() ?: all
                    AudioLoopMode.BOOKMARKED_ONLY -> {
                        handbookStore?.bookmarkedTopics()?.ifEmpty { all } ?: all
                    }
                }
                list.map { makeTrackItem(it) }
            }

            StudyBook.XI_FOCUS -> {
                val repo = xiFocusRepository ?: return emptyList()
                val all = repo.topics
                val list = when (mode) {
                    AudioLoopMode.SEQUENTIAL_ALL, AudioLoopMode.SINGLE_SUB_QUESTION -> all
                    AudioLoopMode.SINGLE_TOPIC -> {
                        val secRaw = curItem?.takeIf { it.book == StudyBook.XI_FOCUS }?.groupId
                        val sec = XiFocusSection.entries.firstOrNull { it.shortName == secRaw }
                        sec?.let { repo.topicsIn(it).ifEmpty { all } } ?: all
                    }
                    AudioLoopMode.WEAK_AND_BOOKMARKED -> xiFocusStore?.weakAndBookmarkedTopics() ?: all
                    AudioLoopMode.BOOKMARKED_ONLY -> {
                        xiFocusStore?.bookmarkedTopics()?.ifEmpty { all } ?: all
                    }
                }
                list.map { makeTrackItem(it) }
            }
        }
    }

    fun defaultTrackItem(book: StudyBook): AudioTrackItem? = when (book) {
        StudyBook.MD16 -> {
            val sq = store.currentState.lastStudiedSubQuestionId
                ?.let { repository.subQuestion(it) }
                ?: repository.allSubQuestions.firstOrNull()
            sq?.let { makeTrackItem(it) }
        }
        StudyBook.XIAO4 -> {
            val repo = xiao4Repository ?: return null
            val lastId = xiao4Store?.currentState?.lastStudiedSubQuestionId
            val match = lastId?.let { id -> repo.allSubItems.firstOrNull { it.subQuestion.id == id } }
                ?: repo.allSubItems.firstOrNull()
            match?.let { makeTrackItem(it.question, it.subQuestion) }
        }
        StudyBook.HANDBOOK -> {
            val repo = handbookRepository ?: return null
            val lastId = handbookStore?.currentState?.lastStudiedTopicId
            val topic = lastId?.let { repo.topic(it) } ?: repo.topics.firstOrNull()
            topic?.let { makeTrackItem(it) }
        }
        StudyBook.XI_FOCUS -> {
            val repo = xiFocusRepository ?: return null
            val lastId = xiFocusStore?.currentState?.lastStudiedTopicId
            val topic = lastId?.let { repo.topic(it) } ?: repo.topics.firstOrNull()
            topic?.let { makeTrackItem(it) }
        }
    }

    fun makeTrackItem(sq: SubQuestion): AudioTrackItem {
        val topic = repository.topic(sq.topicId)
        val subject = topic?.subjectCategory ?: SubjectCategory.MARXISM
        return AudioTrackItem(
            id = "md16::${sq.id}",
            book = StudyBook.MD16,
            rawId = sq.id,
            groupId = sq.topicId.toString(),
            badgeText = subject.shortName,
            badgeColorHex = subject.badgeColorHex,
            shortCode = sq.shortCode,
            title = topic?.title ?: sq.mindMapTitle,
            subtitle = sq.mindMapTitle,
            previewStem = sq.question,
            previewBody = sq.paragraphs.firstOrNull()?.text,
            characterCount = sq.characterCount,
            estimatedListenSeconds = sq.estimatedListenSeconds,
            xiao4Source = null
        )
    }

    fun makeTrackItem(
        question: Xiao4Question,
        subQuestion: Xiao4SubQuestion,
        source: Xiao4AudioSource? = null
    ): AudioTrackItem {
        val charCount = if (source == Xiao4AudioSource.APPENDIX && subQuestion.outlineCharacterCount > 0) {
            subQuestion.outlineCharacterCount
        } else {
            maxOf(subQuestion.characterCount, subQuestion.outlineCharacterCount)
        }
        val estSec = maxOf(12, ((charCount + subQuestion.question.length) / 4.0).toInt())
        val bodyPreview = if (source == Xiao4AudioSource.APPENDIX) {
            subQuestion.outlinePoints.firstOrNull()
        } else {
            subQuestion.paragraphs.firstOrNull()?.text ?: subQuestion.outlinePoints.firstOrNull()
        }
        return AudioTrackItem(
            id = "xiao4::${subQuestion.id}::${source?.name ?: "auto"}",
            book = StudyBook.XIAO4,
            rawId = subQuestion.id,
            groupId = question.id,
            badgeText = "${question.setCategory.badgeText} · ${question.subject}",
            badgeColorHex = question.setCategory.badgeColorHex,
            shortCode = "${question.shortCode}(${subQuestion.index})",
            title = question.title,
            subtitle = subQuestion.outlineTitle.ifEmpty { question.subjectCategory.fullName },
            previewStem = subQuestion.question,
            previewBody = bodyPreview,
            characterCount = charCount,
            estimatedListenSeconds = estSec,
            xiao4Source = source
        )
    }

    fun makeTrackItem(topic: HandbookTopic): AudioTrackItem {
        val estSec = maxOf(12, ((topic.characterCount + topic.title.length) / 4.0).toInt())
        val firstPt = topic.points.firstOrNull()?.let { pt ->
            if (pt.label.isEmpty()) pt.text else "${pt.label}：${pt.text}"
        } ?: topic.title
        val secondPt = topic.points.getOrNull(1)?.let { pt ->
            if (pt.label.isEmpty()) pt.text else "${pt.label}：${pt.text}"
        }
        return AudioTrackItem(
            id = "handbook::${topic.id}",
            book = StudyBook.HANDBOOK,
            rawId = topic.id,
            groupId = topic.subject,
            badgeText = topic.subject,
            badgeColorHex = topic.subjectCategory.badgeColorHex,
            shortCode = topic.shortCode,
            title = topic.title,
            subtitle = if (topic.isKeyTopic) {
                "核心必背 · ${topic.points.size} 条要点"
            } else {
                "${topic.subjectCategory.fullName} · ${topic.points.size} 条要点"
            },
            previewStem = firstPt,
            previewBody = secondPt,
            characterCount = topic.characterCount,
            estimatedListenSeconds = estSec,
            xiao4Source = null
        )
    }

    fun makeTrackItem(topic: XiFocusTopic): AudioTrackItem {
        val estSec = maxOf(12, ((topic.characterCount + topic.title.length) / 4.0).toInt())
        val firstPt = topic.points.firstOrNull()?.let { pt ->
            if (pt.label.isEmpty()) pt.text else "${pt.label}：${pt.text}"
        } ?: topic.title
        val secondPt = topic.points.getOrNull(1)?.let { pt ->
            if (pt.label.isEmpty()) pt.text else "${pt.label}：${pt.text}"
        }
        return AudioTrackItem(
            id = "xifocus::${topic.id}",
            book = StudyBook.XI_FOCUS,
            rawId = topic.id,
            groupId = topic.section,
            badgeText = topic.section,
            badgeColorHex = topic.sectionCategory.badgeColorHex,
            shortCode = topic.shortCode,
            title = topic.title,
            subtitle = "${topic.sectionTitle} · ${topic.points.size} 条重点",
            previewStem = firstPt,
            previewBody = secondPt,
            characterCount = topic.characterCount,
            estimatedListenSeconds = estSec,
            xiao4Source = null
        )
    }

    private fun markVisited(item: AudioTrackItem) {
        when (item.book) {
            StudyBook.MD16 -> store.markVisited(item.rawId)
            StudyBook.XIAO4 -> xiao4Store?.markVisited(item.rawId)
            StudyBook.HANDBOOK -> handbookStore?.markVisited(item.rawId)
            StudyBook.XI_FOCUS -> xiFocusStore?.markVisited(item.rawId)
        }
    }

    private fun preservingXiao4Source(target: AudioTrackItem, from: AudioTrackItem): AudioTrackItem {
        if (target.book != StudyBook.XIAO4 || from.xiao4Source == null) return target
        val match = xiao4Repository?.allSubItems?.firstOrNull { it.subQuestion.id == target.rawId }
            ?: return target
        return makeTrackItem(match.question, match.subQuestion, from.xiao4Source)
    }

    /**
     * Monotonic Doze-proof sleep timer anchored to SystemClock.elapsedRealtime().
     */
    fun setSleepTimer(option: SleepTimerOption) {
        sleepJob?.cancel()
        sleepJob = null
        sleepDeadlineElapsedMs = null
        when (option) {
            SleepTimerOption.OFF, SleepTimerOption.END_OF_CURRENT -> {
                _uiState.update { it.copy(sleepTimerOption = option, sleepRemainingSeconds = null) }
            }
            else -> {
                val totalMs = option.minutes * 60_000L
                val deadline = SystemClock.elapsedRealtime() + totalMs
                sleepDeadlineElapsedMs = deadline
                _uiState.update { it.copy(sleepTimerOption = option, sleepRemainingSeconds = option.minutes * 60) }
                sleepJob = scope.launch {
                    while (isActive) {
                        delay(500)
                        if (checkSleepDeadlineReached()) break
                    }
                }
            }
        }
    }

    private fun checkSleepDeadlineReached(): Boolean {
        val deadline = sleepDeadlineElapsedMs ?: return false
        val remainingMs = deadline - SystemClock.elapsedRealtime()
        if (remainingMs <= 0L) {
            pause()
            cancelSleepTimer()
            return true
        }
        val remainingSec = ((remainingMs + 999L) / 1000L).toInt()
        if (_uiState.value.sleepRemainingSeconds != remainingSec) {
            _uiState.update { it.copy(sleepRemainingSeconds = remainingSec) }
        }
        return false
    }

    // MARK: - Custom Online TTS Pipeline (All 4 Books + SHA-256 Disk Cache + Prefetch)

    private fun startCustomOnlinePlayback(
        item: AudioTrackItem,
        playScope: AudioPlayScope,
        startingAtParagraph: Int?
    ) {
        val built = buildOnlineSegments(item, playScope)
        if (built.isEmpty()) {
            stop()
            return
        }
        val startIdx = startingAtParagraph?.let { p ->
            built.indexOfFirst { it.paragraphIndex == p }.takeIf { it >= 0 }
        } ?: 0

        _uiState.update {
            it.copy(
                currentBook = item.book,
                currentTrackItem = item,
                currentSubQuestion = if (item.book == StudyBook.MD16) repository.subQuestion(item.rawId) else null,
                segments = built,
                currentSegmentIndex = startIdx
            )
        }
        playOnlineSegment(startIdx)
    }

    private fun playOnlineSegment(index: Int) {
        if (checkSleepDeadlineReached()) return
        val segments = _uiState.value.segments
        val config = store.currentState.settings.customTTS
        if (index !in segments.indices || !config.isReady) {
            val book = _uiState.value.currentTrackItem?.book ?: _uiState.value.currentBook
            val errorMsg = if (book == StudyBook.MD16) {
                "自定义在线语音未配置完成，请检查配置或切回内置离线女声「晴岚」"
            } else {
                "「${book.statsShortTitle}」使用在线大模型语音朗读，请先配置 API 接口（支持微软 Azure / 硅基 CosyVoice2 / OpenAI）"
            }
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isPaused = false,
                    isSynthesizingOnline = false,
                    lastPlaybackError = errorMsg
                )
            }
            syncServiceState(active = false, allowForegroundStart = false)
            return
        }

        teardownMediaPlayerOnly()
        val token = UUID.randomUUID().toString()
        onlinePlayToken = token
        onlineSynthJob?.cancel()
        onlinePrefetchJob?.cancel()

        _uiState.update {
            it.copy(
                currentSegmentIndex = index,
                lastPlaybackError = null,
                isSynthesizingOnline = true,
                isPlaying = false,
                isPaused = false
            )
        }
        syncServiceState(active = true, allowForegroundStart = true)

        val seg = segments[index]
        onlineSynthJob = scope.launch {
            try {
                val file = customClient.synthesizeOrCached(seg.spokenText, config)
                if (onlinePlayToken != token) return@launch
                playCachedSegmentFile(file, seg.spokenText, index, token, config)
            } catch (e: Exception) {
                if (onlinePlayToken != token) return@launch
                _uiState.update {
                    it.copy(
                        isSynthesizingOnline = false,
                        isPlaying = false,
                        isPaused = true,
                        lastPlaybackError = e.message ?: "在线语音请求失败"
                    )
                }
                syncServiceState(active = true, allowForegroundStart = false)
            }
        }
    }

    private fun playCachedSegmentFile(
        file: File,
        spokenText: String,
        segmentIndex: Int,
        token: String,
        config: CustomTTSConfig
    ) {
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(buildSpeechAttributes())
                setDataSource(file.absolutePath)
                prepare()
            }
            mediaPlayer = player
            requestAudioFocus()
            registerNoisyReceiver()
            applyCurrentVolume(player)
            applySpeedToPlayer(player)

            player.setOnErrorListener { mp, what, extra ->
                if (onlinePlayToken == token && mediaPlayer === mp) {
                    runCatching { Log.e(TAG, "Online MediaPlayer error: what=$what extra=$extra") }
                    runCatching { file.delete() }
                    scope.launch { customClient.invalidateCache(spokenText, config) }
                    teardownMediaPlayerOnly()
                    _uiState.update {
                        it.copy(
                            isSynthesizingOnline = false,
                            isPlaying = false,
                            isPaused = true,
                            lastPlaybackError = "缓存音频解码失败（错误码 $what），已清理坏缓存，请点击重试"
                        )
                    }
                    syncServiceState(active = true, allowForegroundStart = false)
                }
                true
            }

            player.setOnCompletionListener {
                if (onlinePlayToken != token || mediaPlayer !== player) return@setOnCompletionListener
                if (checkSleepDeadlineReached()) return@setOnCompletionListener
                val nextIdx = segmentIndex + 1
                if (nextIdx in _uiState.value.segments.indices) {
                    playOnlineSegment(nextIdx)
                } else if (!isAdvancingTrack) {
                    isAdvancingTrack = true
                    handleFinishedTrack()
                }
            }

            _uiState.update {
                it.copy(
                    isSynthesizingOnline = false,
                    isPlaying = true,
                    isPaused = false
                )
            }
            player.start()
            syncServiceState(active = true, allowForegroundStart = true)

            // Prefetch next 2 segments in background for seamless transitions
            val segs = _uiState.value.segments
            val upcoming = ((segmentIndex + 1)..minOf(segmentIndex + 2, segs.lastIndex))
                .map { segs[it].spokenText }
            if (upcoming.isNotEmpty()) {
                onlinePrefetchJob = scope.launch(Dispatchers.IO) {
                    for (txt in upcoming) {
                        if (!isActive) break
                        runCatching { customClient.synthesizeOrCached(txt, config) }
                    }
                }
            }
        } catch (e: Exception) {
            runCatching { file.delete() }
            scope.launch { customClient.invalidateCache(spokenText, config) }
            _uiState.update {
                it.copy(
                    isSynthesizingOnline = false,
                    isPlaying = false,
                    isPaused = true,
                    lastPlaybackError = e.message ?: "无法播放缓存音频，已清除损坏文件请重试"
                )
            }
            syncServiceState(active = true, allowForegroundStart = false)
        }
    }

    private fun buildOnlineSegments(item: AudioTrackItem, playScope: AudioPlayScope): List<SpeechSegment> =
        when (item.book) {
            StudyBook.MD16 -> {
                val sq = repository.subQuestion(item.rawId) ?: return emptyList()
                buildMD16Segments(
                    sq = sq,
                    topicTitle = repository.topic(sq.topicId)?.title.orEmpty(),
                    playScope = playScope
                )
            }
            StudyBook.XIAO4 -> {
                val match = xiao4Repository?.allSubItems?.firstOrNull { it.subQuestion.id == item.rawId }
                    ?: return emptyList()
                buildXiao4Segments(
                    question = match.question,
                    subQuestion = match.subQuestion,
                    playScope = playScope,
                    explicitSource = item.xiao4Source
                )
            }
            StudyBook.HANDBOOK -> {
                val topic = handbookRepository?.topic(item.rawId) ?: return emptyList()
                buildHandbookSegments(topic = topic, playScope = playScope)
            }
            StudyBook.XI_FOCUS -> {
                val topic = xiFocusRepository?.topic(item.rawId) ?: return emptyList()
                buildXiFocusSegments(topic = topic, playScope = playScope)
            }
        }

    // MARK: - Helpers

    private fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        sleepDeadlineElapsedMs = null
        _uiState.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepRemainingSeconds = null) }
    }

    private fun seekAndStart(player: MediaPlayer, seconds: Double, shouldPlay: Boolean) {
        lastSeekMillis = SystemClock.elapsedRealtime()
        val targetMs = maxOf(0L, (seconds * 1000.0).toLong())
        runCatching {
            player.seekTo(targetMs, MediaPlayer.SEEK_CLOSEST)
            if (shouldPlay) {
                applyCurrentVolume(player)
                applySpeedToPlayer(player)
                if (!player.isPlaying) player.start()
            }
        }
    }

    private fun applyCurrentVolume(player: MediaPlayer) {
        val vol = if (isDucked) DUCK_VOLUME else 1.0f
        runCatching { player.setVolume(vol, vol) }
    }

    private fun applySpeedToPlayer(player: MediaPlayer) {
        val rate = currentPlaybackRate()
        runCatching {
            val params = player.playbackParams
            params.speed = rate
            params.pitch = 1.0f
            player.playbackParams = params
        }
    }

    private fun startTicker(player: MediaPlayer) {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive && mediaPlayer === player) {
                delay(80)
                if (checkSleepDeadlineReached()) break
                val state = _uiState.value
                if (!state.isPlaying || state.segments.isEmpty()) continue
                if (SystemClock.elapsedRealtime() - lastSeekMillis < 160L) continue

                val currentSec = runCatching { player.currentPosition / 1000.0 }.getOrNull() ?: continue
                val lastEnd = state.segments.last().endSec
                if (currentSec >= lastEnd - 0.05) {
                    if (!isAdvancingTrack) {
                        isAdvancingTrack = true
                        handleFinishedTrack()
                    }
                    continue
                }

                val activeIdx = state.segments.indexOfFirst {
                    currentSec >= it.startSec - 0.04 && currentSec < it.endSec
                }
                if (activeIdx >= 0) {
                    if (activeIdx != state.currentSegmentIndex) {
                        _uiState.update { it.copy(currentSegmentIndex = activeIdx) }
                        syncServiceState(active = true, allowForegroundStart = false, metadataOnly = true)
                    }
                    continue
                }

                val nextIdx = state.segments.indexOfFirst { it.startSec > currentSec }
                if (nextIdx >= 0) {
                    _uiState.update { it.copy(currentSegmentIndex = nextIdx) }
                    seekAndStart(player, state.segments[nextIdx].startSec, shouldPlay = true)
                    syncServiceState(active = true, allowForegroundStart = false, metadataOnly = true)
                }
            }
        }
    }

    private fun handleFinishedTrack() {
        if (checkSleepDeadlineReached()) return
        if (_uiState.value.sleepTimerOption == SleepTimerOption.END_OF_CURRENT) {
            pause()
            cancelSleepTimer()
            return
        }
        val current = _uiState.value.currentTrackItem ?: run {
            stop()
            return
        }
        playItem(resolveNextTrack(current, respectLoop = true))
    }

    private fun resolveNextTrack(current: AudioTrackItem, respectLoop: Boolean): AudioTrackItem {
        val mode = store.currentState.settings.audioLoopMode
        if (respectLoop && mode == AudioLoopMode.SINGLE_SUB_QUESTION) return current
        val queue = currentPlaylistItems(current.book)
        if (queue.isEmpty()) return current
        val idx = queue.indexOfFirst { it.rawId == current.rawId }
        val next = if (idx >= 0) queue[(idx + 1) % queue.size] else queue.first()
        return preservingXiao4Source(next, from = current)
    }

    private fun filterSegments(track: OfflineTrack, playScope: AudioPlayScope): List<SpeechSegment> {
        val allowed = allowedKinds(playScope)
        var idx = 0
        return track.segments.mapNotNull { seg ->
            val kind = SpeechSegment.Kind.fromRaw(seg.kind) ?: return@mapNotNull null
            if (kind !in allowed) return@mapNotNull null
            SpeechSegment(
                index = idx++,
                kind = kind,
                paragraphIndex = seg.paragraphIndex,
                displayText = seg.displayText,
                spokenText = seg.displayText,
                startSec = seg.startSec,
                endSec = seg.endSec
            )
        }
    }

    private fun teardownMediaPlayerOnly() {
        tickJob?.cancel()
        tickJob = null
        runCatching { mediaPlayer?.setOnErrorListener(null) }
        runCatching { mediaPlayer?.setOnCompletionListener(null) }
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun teardownPlayer() {
        onlinePlayToken = UUID.randomUUID().toString()
        onlineSynthJob?.cancel()
        onlineSynthJob = null
        onlinePrefetchJob?.cancel()
        onlinePrefetchJob = null
        teardownMediaPlayerOnly()
        currentTrack = null
    }

    private fun buildSpeechAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

    private fun requestAudioFocus() {
        abandonAudioFocus()
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(buildSpeechAttributes())
            .setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
        focusRequest = req
        audioManager.requestAudioFocus(req)
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
        focusRequest = null
        isDucked = false
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(noisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(noisyReceiver, filter)
        }
        noisyReceiverRegistered = true
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching { context.unregisterReceiver(noisyReceiver) }
        noisyReceiverRegistered = false
    }

    private fun syncServiceState(
        active: Boolean,
        allowForegroundStart: Boolean = true,
        metadataOnly: Boolean = false
    ) {
        try {
            val intent = Intent(context, AudioPlaybackService::class.java).apply {
                action = when {
                    !active -> AudioPlaybackService.ACTION_STOP
                    metadataOnly -> AudioPlaybackService.ACTION_UPDATE_META
                    else -> AudioPlaybackService.ACTION_SYNC
                }
            }
            if (!active) {
                context.stopService(intent)
                return
            }
            if (AudioPlaybackService.isRunning) {
                context.startService(intent)
            } else if (allowForegroundStart) {
                context.startForegroundService(intent)
            }
        } catch (e: Exception) {
            runCatching { Log.w(TAG, "Service state sync skipped", e) }
        }
    }

    companion object {
        private const val TAG = "AudioPlaybackManager"
        private const val DUCK_VOLUME = 0.25f
        const val CUSTOM_ONLINE_VOICE_ID = "custom_online"
        val REMOVED_VOICE_IDS: Set<String> = setOf("matcha_baker")

        fun filterSupportedOfflineVoices(voices: List<OfflineVoicePack>): List<OfflineVoicePack> =
            voices.filterNot { it.id in REMOVED_VOICE_IDS }

        fun allowedKinds(playScope: AudioPlayScope): Set<SpeechSegment.Kind> = when (playScope) {
            AudioPlayScope.QUESTION_AND_ANSWER -> setOf(
                SpeechSegment.Kind.HEADER,
                SpeechSegment.Kind.QUESTION,
                SpeechSegment.Kind.ANSWER_PARAGRAPH
            )
            AudioPlayScope.ANSWER_ONLY -> setOf(SpeechSegment.Kind.ANSWER_PARAGRAPH)
            AudioPlayScope.MIND_MAP_AND_ANSWER -> setOf(
                SpeechSegment.Kind.HEADER,
                SpeechSegment.Kind.MIND_MAP,
                SpeechSegment.Kind.ANSWER_PARAGRAPH
            )
        }

        fun buildMD16Segments(
            sq: SubQuestion,
            topicTitle: String,
            playScope: AudioPlayScope
        ): List<SpeechSegment> {
            val raw = mutableListOf<SpeechSegment>()
            var idx = 0

            raw.add(
                SpeechSegment(
                    index = idx++,
                    kind = SpeechSegment.Kind.HEADER,
                    paragraphIndex = null,
                    displayText = "${sq.shortCode} · ${sq.mindMapTitle}",
                    spokenText = "第${sq.topicId}题，$topicTitle，第${sq.index}小问。",
                    startSec = 0.0,
                    endSec = 0.0
                )
            )

            for (sentence in CustomTTSClient.splitIntoSentences(sq.question)) {
                raw.add(
                    SpeechSegment(
                        index = idx++,
                        kind = SpeechSegment.Kind.QUESTION,
                        paragraphIndex = null,
                        displayText = sentence,
                        spokenText = sentence,
                        startSec = 0.0,
                        endSec = 0.0
                    )
                )
            }

            raw.add(
                SpeechSegment(
                    index = idx++,
                    kind = SpeechSegment.Kind.MIND_MAP,
                    paragraphIndex = null,
                    displayText = "速记脑图：${sq.mindMapTitle}",
                    spokenText = "先回顾速记脑图，${sq.mindMapTitle}。",
                    startSec = 0.0,
                    endSec = 0.0
                )
            )
            for (node in sq.mindMap) {
                val line = "${node.label}：${node.detail}"
                raw.add(
                    SpeechSegment(
                        index = idx++,
                        kind = SpeechSegment.Kind.MIND_MAP,
                        paragraphIndex = null,
                        displayText = line,
                        spokenText = line,
                        startSec = 0.0,
                        endSec = 0.0
                    )
                )
            }

            sq.paragraphs.forEachIndexed { pIdx, para ->
                for (sentence in CustomTTSClient.splitIntoSentences(para.text)) {
                    raw.add(
                        SpeechSegment(
                            index = idx++,
                            kind = SpeechSegment.Kind.ANSWER_PARAGRAPH,
                            paragraphIndex = pIdx,
                            displayText = sentence,
                            spokenText = sentence,
                            startSec = 0.0,
                            endSec = 0.0
                        )
                    )
                }
            }

            val allowed = allowedKinds(playScope)
            return raw.filter { it.kind in allowed }.mapIndexed { newIdx, s -> s.copy(index = newIdx) }
        }

        fun buildXiao4Segments(
            question: Xiao4Question,
            subQuestion: Xiao4SubQuestion,
            playScope: AudioPlayScope,
            explicitSource: Xiao4AudioSource? = null
        ): List<SpeechSegment> {
            val useAppendix = if (explicitSource != null) {
                explicitSource == Xiao4AudioSource.APPENDIX && subQuestion.outlinePoints.isNotEmpty()
            } else {
                playScope == AudioPlayScope.MIND_MAP_AND_ANSWER && subQuestion.outlinePoints.isNotEmpty()
            }

            val out = mutableListOf<SpeechSegment>()
            var idx = 0
            val includeHeaderAndQuestion = (explicitSource != null) || (playScope != AudioPlayScope.ANSWER_ONLY)

            if (includeHeaderAndQuestion) {
                val headerSubtitle = subQuestion.outlineTitle.ifEmpty { question.title }
                out.add(
                    SpeechSegment(
                        index = idx++,
                        kind = SpeechSegment.Kind.HEADER,
                        paragraphIndex = null,
                        displayText = "${question.shortCode}(${subQuestion.index}) · $headerSubtitle",
                        spokenText = "肖四${question.setCategory.shortName}，第${question.questionNumber}题，${question.subject}，第${subQuestion.index}问。",
                        startSec = 0.0,
                        endSec = 0.0
                    )
                )
                for (sentence in CustomTTSClient.splitIntoSentences(subQuestion.question)) {
                    out.add(
                        SpeechSegment(
                            index = idx++,
                            kind = SpeechSegment.Kind.QUESTION,
                            paragraphIndex = null,
                            displayText = sentence,
                            spokenText = sentence,
                            startSec = 0.0,
                            endSec = 0.0
                        )
                    )
                }
            }

            if (useAppendix) {
                if (subQuestion.outlineTitle.isNotEmpty()) {
                    out.add(
                        SpeechSegment(
                            index = idx++,
                            kind = SpeechSegment.Kind.MIND_MAP,
                            paragraphIndex = null,
                            displayText = "附录速背：${subQuestion.outlineTitle}",
                            spokenText = "附录速背提纲，${subQuestion.outlineTitle}。",
                            startSec = 0.0,
                            endSec = 0.0
                        )
                    )
                }
                subQuestion.outlinePoints.forEachIndexed { ptIdx, pt ->
                    for (sentence in CustomTTSClient.splitIntoSentences(pt)) {
                        out.add(
                            SpeechSegment(
                                index = idx++,
                                kind = SpeechSegment.Kind.MIND_MAP,
                                paragraphIndex = ptIdx,
                                displayText = sentence,
                                spokenText = sentence,
                                startSec = 0.0,
                                endSec = 0.0
                            )
                        )
                    }
                }
            } else {
                subQuestion.paragraphs.forEachIndexed { pIdx, para ->
                    for (sentence in CustomTTSClient.splitIntoSentences(para.text)) {
                        out.add(
                            SpeechSegment(
                                index = idx++,
                                kind = SpeechSegment.Kind.ANSWER_PARAGRAPH,
                                paragraphIndex = pIdx,
                                displayText = sentence,
                                spokenText = sentence,
                                startSec = 0.0,
                                endSec = 0.0
                            )
                        )
                    }
                }
            }

            return out
        }

        fun buildHandbookSegments(
            topic: HandbookTopic,
            playScope: AudioPlayScope
        ): List<SpeechSegment> {
            val out = mutableListOf<SpeechSegment>()
            var idx = 0

            if (playScope != AudioPlayScope.ANSWER_ONLY) {
                out.add(
                    SpeechSegment(
                        index = idx++,
                        kind = SpeechSegment.Kind.HEADER,
                        paragraphIndex = null,
                        displayText = "${topic.shortCode} · ${topic.title}",
                        spokenText = "背诵手册，${topic.subject}考点${topic.number}，${topic.title}。",
                        startSec = 0.0,
                        endSec = 0.0
                    )
                )
            }

            val hasRedKeyPoints = topic.points.any { it.isKeyPoint }
            val onlyRedKeys = (playScope == AudioPlayScope.MIND_MAP_AND_ANSWER) && hasRedKeyPoints

            topic.points.forEachIndexed { ptIdx, pt ->
                if (onlyRedKeys && !pt.isKeyPoint) return@forEachIndexed
                val sentences = CustomTTSClient.splitIntoSentences(pt.text)
                sentences.forEachIndexed { sIdx, sentence ->
                    val spokenPrefix = if (sIdx == 0 && pt.label.isNotEmpty() && !sentence.startsWith(pt.label)) {
                        "${pt.label}，"
                    } else {
                        ""
                    }
                    val displayPrefix = if (sIdx == 0 && pt.label.isNotEmpty()) "【${pt.label}】" else ""
                    out.add(
                        SpeechSegment(
                            index = idx++,
                            kind = SpeechSegment.Kind.ANSWER_PARAGRAPH,
                            paragraphIndex = ptIdx,
                            displayText = "$displayPrefix$sentence",
                            spokenText = "$spokenPrefix$sentence",
                            startSec = 0.0,
                            endSec = 0.0
                        )
                    )
                }
            }

            return out
        }

        fun buildXiFocusSegments(
            topic: XiFocusTopic,
            playScope: AudioPlayScope
        ): List<SpeechSegment> {
            val out = mutableListOf<SpeechSegment>()
            var idx = 0

            if (playScope != AudioPlayScope.ANSWER_ONLY) {
                out.add(
                    SpeechSegment(
                        index = idx++,
                        kind = SpeechSegment.Kind.HEADER,
                        paragraphIndex = null,
                        displayText = "${topic.shortCode} · ${topic.title}",
                        spokenText = "习思想重点，${topic.sectionTitle}，专题${topic.number}，${topic.title}。",
                        startSec = 0.0,
                        endSec = 0.0
                    )
                )
            }

            if (playScope == AudioPlayScope.MIND_MAP_AND_ANSWER) {
                topic.points.forEachIndexed { ptIdx, pt ->
                    val line = pt.label.ifEmpty { pt.text }
                    out.add(
                        SpeechSegment(
                            index = idx++,
                            kind = SpeechSegment.Kind.MIND_MAP,
                            paragraphIndex = ptIdx,
                            displayText = line,
                            spokenText = line,
                            startSec = 0.0,
                            endSec = 0.0
                        )
                    )
                }
                return out
            }

            topic.points.forEachIndexed { ptIdx, pt ->
                val sentences = CustomTTSClient.splitIntoSentences(pt.text)
                sentences.forEachIndexed { sIdx, sentence ->
                    val spokenPrefix = if (sIdx == 0 && pt.label.isNotEmpty() && !sentence.startsWith(pt.label)) {
                        "${pt.label}，"
                    } else {
                        ""
                    }
                    val displayPrefix = if (sIdx == 0 && pt.label.isNotEmpty()) "【${pt.label}】" else ""
                    out.add(
                        SpeechSegment(
                            index = idx++,
                            kind = SpeechSegment.Kind.ANSWER_PARAGRAPH,
                            paragraphIndex = ptIdx,
                            displayText = "$displayPrefix$sentence",
                            spokenText = "$spokenPrefix$sentence",
                            startSec = 0.0,
                            endSec = 0.0
                        )
                    )
                }
            }

            return out
        }
    }
}
