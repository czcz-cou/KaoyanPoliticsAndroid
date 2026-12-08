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
import com.md16.politics.data.QuestionRepository
import com.md16.politics.data.StudyStore
import com.md16.politics.model.AudioLoopMode
import com.md16.politics.model.AudioPlayScope
import com.md16.politics.model.CustomTTSConfig
import com.md16.politics.model.OfflineAudioManifest
import com.md16.politics.model.OfflineTrack
import com.md16.politics.model.OfflineVoicePack
import com.md16.politics.model.SleepTimerOption
import com.md16.politics.model.SpeechSegment
import com.md16.politics.model.SubQuestion
import com.md16.politics.model.VoiceProfile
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
    val hasActiveSession: Boolean get() = currentSubQuestion != null && (isPlaying || isPaused || isSynthesizingOnline)
    val isUsingCustomOnlineVoice: Boolean get() = activeVoice?.id == AudioPlaybackManager.CUSTOM_ONLINE_VOICE_ID
    val currentSegment: SpeechSegment? get() = segments.getOrNull(currentSegmentIndex)
    val currentParagraphIndex: Int? get() = currentSegment?.paragraphIndex
    val progressFraction: Float
        get() = if (segments.isEmpty()) 0f else (currentSegmentIndex + 1).toFloat() / segments.size.toFloat()
    val activeMiniTitle: String
        get() = currentSubQuestion?.let { "${it.shortCode} · ${it.mindMapTitle}" } ?: "魔笛16题"
    val activeMiniSubtitle: String
        get() = if (isSynthesizingOnline) "正在合成在线语音…" else (currentSegment?.displayText ?: currentSubQuestion?.question ?: "")
}

class AudioPlaybackManager(
    private val context: Context,
    private val repository: QuestionRepository,
    private val store: StudyStore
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

    private fun loadManifest() {
        try {
            val raw = context.assets.open("OfflineAudio/manifest.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val manifest = json.decodeFromString(OfflineAudioManifest.serializer(), raw)
            packsById = manifest.voices.associateBy { it.id }
            val profiles = manifest.voices.map {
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
            subtitle = "${cfg.protocolType.title} · 自动本地缓存，播过即可离线秒播",
            badge = "在线＋缓存",
            isOnline = true
        )
    }

    private fun rebuildVoicesAndSelectInitial() {
        val offline = _uiState.value.offlineVoices
        val custom = buildCustomVoiceProfile()
        val all = if (custom != null) offline + custom else offline
        val preferred = store.currentState.settings.selectedVoiceId
        val chosen = all.firstOrNull { it.id == preferred } ?: offline.firstOrNull() ?: all.firstOrNull()
        if (chosen != null && preferred != chosen.id) {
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
                currentSubQuestion = initialSq
            )
        }
    }

    fun refreshCustomVoiceAvailability(selectCustomIfReady: Boolean = false) {
        val offline = _uiState.value.offlineVoices
        val custom = buildCustomVoiceProfile()
        val all = if (custom != null) offline + custom else offline
        _uiState.update { it.copy(customOnlineVoice = custom, availableVoices = all) }

        if (selectCustomIfReady && custom != null) {
            selectVoice(custom)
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
        val wasPlaying = _uiState.value.isPlaying || _uiState.value.isSynthesizingOnline
        val currentSq = _uiState.value.currentSubQuestion
        val currentPara = _uiState.value.currentParagraphIndex

        _uiState.update { it.copy(activeVoice = profile, lastPlaybackError = null) }
        store.updateSettings { it.copy(selectedVoiceId = profile.id) }
        stopPreview()

        if (wasPlaying && currentSq != null) {
            play(subQuestion = currentSq, startingAtParagraph = currentPara)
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

    fun play(
        subQuestion: SubQuestion,
        startingAtParagraph: Int? = null,
        overrideScope: AudioPlayScope? = null
    ) {
        stopPreview()
        teardownPlayer()
        _uiState.update { it.copy(lastPlaybackError = null) }

        val playScope = overrideScope ?: store.currentState.settings.audioScope
        store.markVisited(subQuestion.id)
        isAdvancingTrack = false

        if (_uiState.value.isUsingCustomOnlineVoice) {
            startCustomOnlinePlayback(subQuestion, playScope, startingAtParagraph)
            return
        }

        val voice = _uiState.value.activeVoice ?: _uiState.value.offlineVoices.firstOrNull()
        val pack = voice?.let { packsById[it.id] }
        val track = pack?.tracks?.get(subQuestion.id)
        if (track == null) {
            _uiState.update {
                it.copy(
                    currentSubQuestion = subQuestion,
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
                            lastPlaybackError = "离线音频解码异常（错误码 $what），请重试或切换女声"
                        )
                    }
                    syncServiceState(active = true, allowForegroundStart = false)
                }
                true // Consume error so Android does not trigger OnCompletionListener runaway skip
            }

            player.setOnCompletionListener {
                if (mediaPlayer === player && _uiState.value.isPlaying && !isAdvancingTrack) {
                    isAdvancingTrack = true
                    handleFinishedSubQuestion()
                }
            }

            _uiState.update {
                it.copy(
                    currentSubQuestion = subQuestion,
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
            state.isPaused && state.currentSubQuestion != null -> resume()
            else -> {
                val target = state.currentSubQuestion ?: repository.allSubQuestions.firstOrNull()
                if (target != null) play(target)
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
        if (!_uiState.value.isPaused) return
        val player = mediaPlayer
        if (player != null) {
            requestAudioFocus()
            applyCurrentVolume(player)
            applySpeedToPlayer(player)
            runCatching { player.start() }
            _uiState.update { it.copy(isPlaying = true, isPaused = false, lastPlaybackError = null) }
            syncServiceState(active = true, allowForegroundStart = true)
        } else if (_uiState.value.isUsingCustomOnlineVoice && _uiState.value.currentSegmentIndex in _uiState.value.segments.indices) {
            playOnlineSegment(_uiState.value.currentSegmentIndex)
        } else {
            _uiState.value.currentSubQuestion?.let { play(it) }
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
        val current = _uiState.value.currentSubQuestion
        if (current == null) {
            repository.allSubQuestions.firstOrNull()?.let { play(it) }
            return
        }
        play(resolveNextSubQuestion(current, respectLoop = false))
    }

    fun playPreviousTrack() {
        val current = _uiState.value.currentSubQuestion ?: return
        val queue = currentPlaylistQueue()
        if (queue.isEmpty()) return
        val idx = queue.indexOfFirst { it.id == current.id }
        val prev = if (idx >= 0) {
            queue[(idx - 1 + queue.size) % queue.size]
        } else {
            repository.previousSubQuestion(current.id) ?: return
        }
        play(prev)
    }

    fun jumpToSegment(index: Int) {
        val segments = _uiState.value.segments
        if (index !in segments.indices) return
        if (_uiState.value.isUsingCustomOnlineVoice) {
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
        if (state.isUsingCustomOnlineVoice) return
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
        if (state.isUsingCustomOnlineVoice) {
            return if (state.segments.isEmpty()) PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN
            else (state.currentSegmentIndex * 1000L)
        }
        val player = mediaPlayer ?: return PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN
        return runCatching { player.currentPosition.toLong().coerceAtLeast(0L) }
            .getOrDefault(PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN)
    }

    fun currentDurationMs(): Long {
        val state = _uiState.value
        if (state.isUsingCustomOnlineVoice) {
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
        if (_uiState.value.isUsingCustomOnlineVoice) {
            mediaPlayer?.let { if (_uiState.value.isPlaying) applySpeedToPlayer(it) }
            val sq = _uiState.value.currentSubQuestion
            if (sq != null && _uiState.value.hasActiveSession) {
                val oldDisplay = _uiState.value.currentSegment?.displayText
                val rebuilt = buildOnlineSegments(sq, store.currentState.settings.audioScope)
                val matchIdx = oldDisplay?.let { old -> rebuilt.indexOfFirst { it.displayText == old } }?.takeIf { it >= 0 }
                if (matchIdx != null) {
                    _uiState.update { it.copy(segments = rebuilt, currentSegmentIndex = matchIdx) }
                } else if (rebuilt.isNotEmpty()) {
                    _uiState.update { it.copy(segments = rebuilt, currentSegmentIndex = 0) }
                    if (_uiState.value.isPlaying) playOnlineSegment(0)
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
        val oldDisplay = _uiState.value.currentSegment?.displayText
        val newSegments = filterSegments(track, playScope)

        if (_uiState.value.isPlaying) {
            applySpeedToPlayer(player)
        }

        val matchIdx = oldDisplay?.let { old -> newSegments.indexOfFirst { it.displayText == old } }
            ?.takeIf { it >= 0 }

        if (matchIdx != null) {
            _uiState.update { it.copy(segments = newSegments, currentSegmentIndex = matchIdx) }
        } else if (newSegments.isNotEmpty()) {
            _uiState.update { it.copy(segments = newSegments, currentSegmentIndex = 0) }
            seekAndStart(player, newSegments[0].startSec, shouldPlay = _uiState.value.isPlaying)
        }
        syncServiceState(active = _uiState.value.hasActiveSession, allowForegroundStart = false, metadataOnly = true)
    }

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

    // MARK: - Custom Online TTS Pipeline

    private fun startCustomOnlinePlayback(
        subQuestion: SubQuestion,
        playScope: AudioPlayScope,
        startingAtParagraph: Int?
    ) {
        val built = buildOnlineSegments(subQuestion, playScope)
        if (built.isEmpty()) {
            stop()
            return
        }
        val startIdx = startingAtParagraph?.let { p ->
            built.indexOfFirst { it.paragraphIndex == p }.takeIf { it >= 0 }
        } ?: 0

        _uiState.update {
            it.copy(
                currentSubQuestion = subQuestion,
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
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isPaused = false,
                    isSynthesizingOnline = false,
                    lastPlaybackError = "自定义在线语音未配置完成，请检查配置或切回内置离线女声"
                )
            }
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
                    handleFinishedSubQuestion()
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

    private fun buildOnlineSegments(sq: SubQuestion, playScope: AudioPlayScope): List<SpeechSegment> {
        val topicTitle = repository.topic(sq.topicId)?.title.orEmpty()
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
                        handleFinishedSubQuestion()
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

    private fun handleFinishedSubQuestion() {
        if (checkSleepDeadlineReached()) return
        if (_uiState.value.sleepTimerOption == SleepTimerOption.END_OF_CURRENT) {
            pause()
            cancelSleepTimer()
            return
        }
        val current = _uiState.value.currentSubQuestion ?: run {
            stop()
            return
        }
        play(resolveNextSubQuestion(current, respectLoop = true))
    }

    private fun resolveNextSubQuestion(current: SubQuestion, respectLoop: Boolean): SubQuestion {
        val mode = store.currentState.settings.audioLoopMode
        if (respectLoop && mode == AudioLoopMode.SINGLE_SUB_QUESTION) return current
        val queue = currentPlaylistQueue()
        if (queue.isEmpty()) return current
        val idx = queue.indexOfFirst { it.id == current.id }
        return if (idx >= 0) queue[(idx + 1) % queue.size] else queue.first()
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
    }
}
