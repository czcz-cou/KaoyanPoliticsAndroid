package com.md16.politics.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class StudyBook(val title: String, val statsShortTitle: String) {
    MD16("魔笛16题", "魔笛16题"),
    XIAO4("肖四", "肖四主观题"),
    HANDBOOK("背诵手册", "背诵手册"),
    XI_FOCUS("习思想", "习思想重点")
}

@Serializable
enum class MasteryLevel(
    val title: String,
    val buttonTitle: String,
    val tintColorHex: Long
) {
    UNSTARTED("未标记", "未标记", 0xFF8C8C8C),
    LEARNING("生疏", "生疏", 0xFFD94141),
    FAMILIAR("模糊", "模糊", 0xFFD98A1E),
    MASTERED("已熟记", "熟记", 0xFF2E8B57);

    val tintColor: Color get() = Color(tintColorHex)

    val progressWeight: Double
        get() = when (this) {
            UNSTARTED -> 0.0
            LEARNING -> 0.30
            FAMILIAR -> 0.65
            MASTERED -> 1.0
        }

    fun displayColor(isDark: Boolean): Color = if (!isDark) {
        tintColor
    } else {
        when (this) {
            UNSTARTED -> Color(0xFFA0A4AE)
            LEARNING -> Color(0xFFFF7070)
            FAMILIAR -> Color(0xFFF3B04A)
            MASTERED -> Color(0xFF4ECB82)
        }
    }

    companion object {
        val selectableLevels: List<MasteryLevel> = listOf(LEARNING, FAMILIAR, MASTERED)
    }
}

@Serializable
data class SubQuestionProgress(
    val subQuestionId: String,
    val mastery: MasteryLevel = MasteryLevel.UNSTARTED,
    val isBookmarked: Boolean = false,
    val personalNote: String = ""
)

enum class ReciteMode(val title: String) {
    FULL("全文精读"),
    CLOZE("挖空背诵"),
    OUTLINE("提纲默背")
}

@Serializable
enum class AppThemePreference(val title: String) {
    PAPER("纸质护眼"),
    LIGHT("纯净浅色"),
    DARK("深色夜间"),
    DYNAMIC("莫奈取色")
}

@Serializable
enum class AudioPlayScope(val title: String) {
    QUESTION_AND_ANSWER("问题＋答案"),
    ANSWER_ONLY("仅听答案"),
    MIND_MAP_AND_ANSWER("脑图＋答案");

    fun displayTitle(book: StudyBook): String = when (book) {
        StudyBook.MD16 -> title
        StudyBook.XIAO4 -> when (this) {
            QUESTION_AND_ANSWER -> "设问＋答案"
            ANSWER_ONLY -> "仅听答案"
            MIND_MAP_AND_ANSWER -> "附录速背"
        }
        StudyBook.HANDBOOK -> when (this) {
            QUESTION_AND_ANSWER -> "标题＋要点"
            ANSWER_ONLY -> "仅听要点"
            MIND_MAP_AND_ANSWER -> "仅红字重点"
        }
        StudyBook.XI_FOCUS -> when (this) {
            QUESTION_AND_ANSWER -> "标题＋重点"
            ANSWER_ONLY -> "仅听重点"
            MIND_MAP_AND_ANSWER -> "仅听提纲"
        }
    }
}

@Serializable
enum class AudioLoopMode(val title: String, val shortLabel: String) {
    SEQUENTIAL_ALL("16题顺序连播", "顺序连播"),
    SINGLE_SUB_QUESTION("单小问循环", "单问循环"),
    SINGLE_TOPIC("单大题循环", "单题循环"),
    WEAK_AND_BOOKMARKED("仅播生疏/模糊/收藏", "薄弱循环"),
    BOOKMARKED_ONLY("仅播收藏题目", "收藏循环");

    fun shortLabel(book: StudyBook): String = when (this) {
        SEQUENTIAL_ALL -> "顺序连播"
        SINGLE_SUB_QUESTION -> if (book == StudyBook.MD16 || book == StudyBook.XIAO4) "单问循环" else "单篇循环"
        SINGLE_TOPIC -> when (book) {
            StudyBook.MD16, StudyBook.XIAO4 -> "单题循环"
            StudyBook.HANDBOOK -> "同科循环"
            StudyBook.XI_FOCUS -> "同板块"
        }
        WEAK_AND_BOOKMARKED -> "薄弱循环"
        BOOKMARKED_ONLY -> "收藏循环"
    }
}

enum class Xiao4AudioSource {
    APPENDIX,
    FULL_ANSWER
}

data class AudioTrackItem(
    val id: String,
    val book: StudyBook,
    val rawId: String,
    val groupId: String,
    val badgeText: String,
    val badgeColorHex: Long,
    val shortCode: String,
    val title: String,
    val subtitle: String,
    val previewStem: String,
    val previewBody: String? = null,
    val characterCount: Int = 0,
    val estimatedListenSeconds: Int = 15,
    val xiao4Source: Xiao4AudioSource? = null
) {
    val badgeColor: Color get() = Color(badgeColorHex)
}

enum class SleepTimerOption(val minutes: Int, val title: String, val shortTitle: String) {
    OFF(0, "关闭定时", "定时"),
    END_OF_CURRENT(-1, "播完本小问停止", "本问止"),
    MIN_15(15, "15 分钟后停止", "15分"),
    MIN_30(30, "30 分钟后停止", "30分"),
    MIN_45(45, "45 分钟后停止", "45分"),
    MIN_60(60, "60 分钟后停止", "60分")
}

@Serializable
enum class CustomTTSProtocol(val title: String) {
    OPENAI_COMPATIBLE("OpenAI 兼容接口"),
    AZURE_SPEECH("微软 Azure 官方")
}

@Serializable
data class CustomTTSConfig(
    val protocolType: CustomTTSProtocol = CustomTTSProtocol.OPENAI_COMPATIBLE,
    val endpointURL: String = "",
    val apiKey: String = "",
    val model: String = "FunAudioLLM/CosyVoice2-0.5B",
    val voice: String = "FunAudioLLM/CosyVoice2-0.5B:anna",
    val displayLabel: String = ""
) {
    val trimmedEndpoint: String get() = endpointURL.trim()
    val trimmedKey: String get() = apiKey.trim()
    val trimmedModel: String get() = model.trim()
    val trimmedVoice: String get() = voice.trim()

    val isReady: Boolean
        get() = trimmedEndpoint.isNotEmpty() &&
            trimmedVoice.isNotEmpty() &&
            (trimmedEndpoint.startsWith("https://", ignoreCase = true) ||
                trimmedEndpoint.startsWith("http://", ignoreCase = true))

    val effectiveDisplayName: String
        get() {
            val custom = displayLabel.trim()
            if (custom.isNotEmpty()) return custom
            if (trimmedVoice.isNotEmpty()) {
                val shortVoice = trimmedVoice.substringAfterLast(':')
                return "在线大模型 · $shortVoice"
            }
            return "自定义在线语音"
        }

    companion object {
        fun azureXiaoxiaoPreset(existingKey: String = "") = CustomTTSConfig(
            protocolType = CustomTTSProtocol.AZURE_SPEECH,
            endpointURL = "https://eastasia.tts.speech.microsoft.com/cognitiveservices/v1",
            apiKey = existingKey,
            model = "",
            voice = "zh-CN-XiaoxiaoNeural",
            displayLabel = "Azure 晓晓 · 真人女声"
        )

        fun siliconFlowCosyVoicePreset(existingKey: String = "") = CustomTTSConfig(
            protocolType = CustomTTSProtocol.OPENAI_COMPATIBLE,
            endpointURL = "https://api.siliconflow.cn/v1/audio/speech",
            apiKey = existingKey,
            model = "FunAudioLLM/CosyVoice2-0.5B",
            voice = "FunAudioLLM/CosyVoice2-0.5B:anna",
            displayLabel = "CosyVoice2 · 安娜女声"
        )

        fun openAIPreset(existingKey: String = "") = CustomTTSConfig(
            protocolType = CustomTTSProtocol.OPENAI_COMPATIBLE,
            endpointURL = "https://api.openai.com/v1/audio/speech",
            apiKey = existingKey,
            model = "gpt-4o-mini-tts",
            voice = "nova",
            displayLabel = "OpenAI · Nova"
        )
    }
}

@Serializable
data class AppSettings(
    val examDateIso: String = "2026-12-19",
    val themePreference: AppThemePreference = AppThemePreference.PAPER,
    val fontSizeScale: Float = 1.0f,
    val highlightKeywordsInFullMode: Boolean = true,
    val autoExpandMindMap: Boolean = true,
    val speechRateMultiplier: Float = 1.0f,
    val selectedVoiceId: String? = null,
    val audioScope: AudioPlayScope = AudioPlayScope.QUESTION_AND_ANSWER,
    val audioLoopMode: AudioLoopMode = AudioLoopMode.SEQUENTIAL_ALL,
    val customTTS: CustomTTSConfig = CustomTTSConfig(),
    val useOnlyCustomCloze: Boolean = false
)

@Serializable
data class PersistedStudyState(
    val progressById: Map<String, SubQuestionProgress> = emptyMap(),
    val settings: AppSettings = AppSettings(),
    val lastStudiedSubQuestionId: String? = null,
    val customClozeByKey: Map<String, List<String>> = emptyMap()
)

// MARK: - Offline Neural Audio Manifest Models

@Serializable
data class OfflineAudioManifest(
    val version: String,
    val voices: List<OfflineVoicePack> = emptyList()
)

@Serializable
data class OfflineVoicePack(
    val id: String,
    val name: String,
    val subtitle: String,
    val badge: String,
    val sampleFile: String,
    val sampleStartSec: Double,
    val sampleEndSec: Double,
    val tracks: Map<String, OfflineTrack> = emptyMap()
)

@Serializable
data class OfflineTrack(
    val file: String,
    val durationSec: Double,
    val segments: List<OfflineSegment> = emptyList()
)

@Serializable
data class OfflineSegment(
    val kind: String,
    val paragraphIndex: Int? = null,
    val displayText: String,
    val startSec: Double,
    val endSec: Double
)

data class VoiceProfile(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val badge: String,
    val isOnline: Boolean = false
)

data class SpeechSegment(
    val index: Int,
    val kind: Kind,
    val paragraphIndex: Int?,
    val displayText: String,
    val spokenText: String = displayText,
    val startSec: Double,
    val endSec: Double
) {
    enum class Kind(val raw: String) {
        HEADER("header"),
        MIND_MAP("mindMap"),
        QUESTION("question"),
        ANSWER_PARAGRAPH("answerParagraph");

        companion object {
            fun fromRaw(raw: String): Kind? = entries.firstOrNull { it.raw == raw }
        }
    }
}

data class SubjectProgressInfo(
    val mastered: Int,
    val total: Int,
    val ratio: Float
)

/**
 * Full-app backup payload across all 4 isolated study books.
 * Sensitive credentials (custom TTS API key) are ALWAYS stripped on export.
 */
@Serializable
data class StudyBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long = 0L,
    val appVersion: String = "2.8.0",
    val md16: PersistedStudyState = PersistedStudyState(),
    val xiao4: PersistedXiao4State = PersistedXiao4State(),
    val handbook: PersistedHandbookState = PersistedHandbookState(),
    val xiFocus: PersistedXiFocusState = PersistedXiFocusState()
)
