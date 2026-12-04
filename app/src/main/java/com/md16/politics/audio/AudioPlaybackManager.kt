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
import com.md16.politics.data.QuestionRepository
import com.md16.politics.data.StudyStore
import com.md16.politics.model.AudioLoopMode
import com.md16.politics.model.AudioPlayScope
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

data class AudioUiState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val currentSubQuestion: SubQuestion? = null,
    val currentSegmentIndex: Int = 0,
    val segments: List<SpeechSegment> = emptyList(),
    val availableVoices: List<VoiceProfile> = emptyList(),
    val activeVoice: VoiceProfile? = null,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingSeconds: Int? = null,
    val isPreviewingVoiceId: String? = null
) {
    val hasActiveSession: Boolean get() = currentSubQuestion != null && (isPlaying || isPaused)
    val currentSegment: SpeechSegment? get() = segments.getOrNull(currentSegmentIndex)
    val currentParagraphIndex: Int? get() = currentSegment?.paragraphIndex
    val progressFraction: Float
        get() = if (segments.isEmpty()) 0f else (currentSegmentIndex + 1).toFloat() / segments.size.toFloat()
    val activeMiniTitle: String
        get() = currentSubQuestion?.let { "${it.shortCode} · ${it.mindMapTitle}" } ?: "魔笛16题"
    val activeMiniSubtitle: String
        get() = currentSegment?.displayText ?: currentSubQuestion?.question ?: ""
}

class AudioPlaybackManager(
    private val context: Context,
    private val repository: QuestionRepository,
    private val store: StudyStore
) {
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

    private var previewPlayer: MediaPlayer? = null
    private var previewJob: Job? = null
    private var sleepJob: Job? = null

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var resumeOnFocusGain = false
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
                if (_uiState.value.isPlaying) pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_uiState.value.isPlaying) {
                    resumeOnFocusGain = true
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (resumeOnFocusGain && _uiState.value.isPaused) {
                    resumeOnFocusGain = false
                    resume()
                }
            }
        }
    }

    init {
        loadManifest()
        initActiveVoiceAndTrack()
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
                    badge = it.badge
                )
            }
            _uiState.update { it.copy(availableVoices = profiles, activeVoice = profiles.firstOrNull()) }
        } catch (_: Exception) {
            // Audio pack not bundled (e.g., dev build without assets)
        }
    }

    private fun initActiveVoiceAndTrack() {
        val preferred = store.currentState.settings.selectedVoiceId
        val voices = _uiState.value.availableVoices
        val chosen = voices.firstOrNull { it.id == preferred } ?: voices.firstOrNull()
        if (chosen != null && preferred != chosen.id) {
            store.updateSettings { it.copy(selectedVoiceId = chosen.id) }
        }
        val initialSq = store.currentState.lastStudiedSubQuestionId
            ?.let { repository.subQuestion(it) }
            ?: repository.allSubQuestions.firstOrNull()
        _uiState.update { it.copy(activeVoice = chosen, currentSubQuestion = initialSq) }
    }

    fun selectVoice(profile: VoiceProfile) {
        val wasPlaying = _uiState.value.isPlaying
        val currentSq = _uiState.value.currentSubQuestion
        val currentPara = _uiState.value.currentParagraphIndex

        _uiState.update { it.copy(activeVoice = profile) }
        store.updateSettings { it.copy(selectedVoiceId = profile.id) }
        stopPreview()

        if (wasPlaying && currentSq != null) {
            play(subQuestion = currentSq, startingAtParagraph = currentPara)
        }
    }

    fun previewVoice(profile: VoiceProfile) {
        if (_uiState.value.isPlaying) pause()
        stopPreview()

        val pack = packsById[profile.id] ?: return
        try {
            val afd = context.assets.openFd("OfflineAudio/${pack.sampleFile}")
            val player = MediaPlayer().apply {
                setAudioAttributes(buildSpeechAttributes())
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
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
        } catch (_: Exception) {
            stopPreview()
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

        val playScope = overrideScope ?: store.currentState.settings.audioScope
        store.markVisited(subQuestion.id)
        isAdvancingTrack = false

        val voice = _uiState.value.activeVoice ?: _uiState.value.availableVoices.firstOrNull()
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
            val afd = context.assets.openFd("OfflineAudio/${track.file}")
            val player = MediaPlayer().apply {
                setAudioAttributes(buildSpeechAttributes())
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                prepare()
            }
            mediaPlayer = player
            currentTrack = track

            requestAudioFocus()
            registerNoisyReceiver()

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
                    isPaused = false
                )
            }

            seekAndStart(player, filtered[startIdx].startSec, shouldPlay = true)
            startTicker(player)
            syncServiceState(active = true)
        } catch (_: Exception) {
            stop()
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        when {
            state.isPlaying -> pause()
            state.isPaused && state.currentSubQuestion != null -> resume()
            else -> {
                val target = state.currentSubQuestion ?: repository.allSubQuestions.firstOrNull()
                if (target != null) play(target)
            }
        }
    }

    fun pause() {
        if (!_uiState.value.isPlaying) return
        runCatching { mediaPlayer?.pause() }
        _uiState.update { it.copy(isPlaying = false, isPaused = true) }
        syncServiceState(active = true)
    }

    fun resume() {
        if (!_uiState.value.isPaused) return
        val player = mediaPlayer
        if (player != null) {
            requestAudioFocus()
            applySpeedToPlayer(player)
            runCatching { player.start() }
            _uiState.update { it.copy(isPlaying = true, isPaused = false) }
            syncServiceState(active = true)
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
                currentSegmentIndex = 0
            )
        }
        syncServiceState(active = false)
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
        val player = mediaPlayer ?: return
        if (index !in segments.indices) return
        _uiState.update { it.copy(currentSegmentIndex = index, isPlaying = true, isPaused = false) }
        requestAudioFocus()
        seekAndStart(player, segments[index].startSec, shouldPlay = true)
        syncServiceState(active = true)
    }

    fun applyAudioSettingsChange() {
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
        syncServiceState(active = _uiState.value.hasActiveSession)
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

    fun setSleepTimer(option: SleepTimerOption) {
        sleepJob?.cancel()
        sleepJob = null
        when (option) {
            SleepTimerOption.OFF, SleepTimerOption.END_OF_CURRENT -> {
                _uiState.update { it.copy(sleepTimerOption = option, sleepRemainingSeconds = null) }
            }
            else -> {
                var remaining = option.minutes * 60
                _uiState.update { it.copy(sleepTimerOption = option, sleepRemainingSeconds = remaining) }
                sleepJob = scope.launch {
                    while (isActive && remaining > 0) {
                        delay(1000)
                        remaining -= 1
                        if (remaining <= 0) {
                            pause()
                            cancelSleepTimer()
                            break
                        } else {
                            _uiState.update { it.copy(sleepRemainingSeconds = remaining) }
                        }
                    }
                }
            }
        }
    }

    private fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        _uiState.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepRemainingSeconds = null) }
    }

    private fun seekAndStart(player: MediaPlayer, seconds: Double, shouldPlay: Boolean) {
        lastSeekMillis = System.currentTimeMillis()
        val targetMs = maxOf(0L, (seconds * 1000.0).toLong())
        runCatching {
            player.seekTo(targetMs, MediaPlayer.SEEK_CLOSEST)
            if (shouldPlay) {
                applySpeedToPlayer(player)
                if (!player.isPlaying) player.start()
            }
        }
    }

    private fun applySpeedToPlayer(player: MediaPlayer) {
        val rate = store.currentState.settings.speechRateMultiplier.coerceIn(0.75f, 1.5f)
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
                val state = _uiState.value
                if (!state.isPlaying || state.segments.isEmpty()) continue
                if (System.currentTimeMillis() - lastSeekMillis < 160L) continue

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
                    }
                    continue
                }

                val nextIdx = state.segments.indexOfFirst { it.startSec > currentSec }
                if (nextIdx >= 0) {
                    _uiState.update { it.copy(currentSegmentIndex = nextIdx) }
                    seekAndStart(player, state.segments[nextIdx].startSec, shouldPlay = true)
                }
            }
        }
    }

    private fun handleFinishedSubQuestion() {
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
        val allowed = when (playScope) {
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
        var idx = 0
        return track.segments.mapNotNull { seg ->
            val kind = SpeechSegment.Kind.fromRaw(seg.kind) ?: return@mapNotNull null
            if (kind !in allowed) return@mapNotNull null
            SpeechSegment(
                index = idx++,
                kind = kind,
                paragraphIndex = seg.paragraphIndex,
                displayText = seg.displayText,
                startSec = seg.startSec,
                endSec = seg.endSec
            )
        }
    }

    private fun teardownPlayer() {
        tickJob?.cancel()
        tickJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        currentTrack = null
    }

    private fun buildSpeechAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

    private fun requestAudioFocus() {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(buildSpeechAttributes())
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
        focusRequest = req
        audioManager.requestAudioFocus(req)
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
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

    private fun syncServiceState(active: Boolean) {
        try {
            val intent = Intent(context, AudioPlaybackService::class.java).apply {
                action = if (active) AudioPlaybackService.ACTION_SYNC else AudioPlaybackService.ACTION_STOP
            }
            if (active) {
                context.startForegroundService(intent)
            } else {
                context.stopService(intent)
            }
        } catch (_: Exception) {
            // Best-effort foreground notification sync
        }
    }
}
