package com.md16.politics.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class StudyBook(val title: String) {
    MD16("魔笛16题"),
    HANDBOOK("背诵手册")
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
    DARK("深色夜间")
}

@Serializable
enum class AudioPlayScope(val title: String) {
    QUESTION_AND_ANSWER("问题＋答案"),
    ANSWER_ONLY("仅听答案"),
    MIND_MAP_AND_ANSWER("脑图＋答案")
}

@Serializable
enum class AudioLoopMode(val title: String, val shortLabel: String) {
    SEQUENTIAL_ALL("16题顺序连播", "顺序连播"),
    SINGLE_SUB_QUESTION("单小问循环", "单问循环"),
    SINGLE_TOPIC("单大题循环", "单题循环"),
    WEAK_AND_BOOKMARKED("仅播生疏/模糊/收藏", "薄弱循环"),
    BOOKMARKED_ONLY("仅播收藏题目", "收藏循环")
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
data class AppSettings(
    val examDateIso: String = "2026-12-19",
    val themePreference: AppThemePreference = AppThemePreference.PAPER,
    val fontSizeScale: Float = 1.0f,
    val highlightKeywordsInFullMode: Boolean = true,
    val autoExpandMindMap: Boolean = true,
    val speechRateMultiplier: Float = 1.0f,
    val selectedVoiceId: String? = null,
    val audioScope: AudioPlayScope = AudioPlayScope.QUESTION_AND_ANSWER,
    val audioLoopMode: AudioLoopMode = AudioLoopMode.SEQUENTIAL_ALL
)

@Serializable
data class PersistedStudyState(
    val progressById: Map<String, SubQuestionProgress> = emptyMap(),
    val settings: AppSettings = AppSettings(),
    val lastStudiedSubQuestionId: String? = null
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
    val badge: String
)

data class SpeechSegment(
    val index: Int,
    val kind: Kind,
    val paragraphIndex: Int?,
    val displayText: String,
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
