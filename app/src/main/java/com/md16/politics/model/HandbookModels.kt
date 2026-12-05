package com.md16.politics.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class HandbookSubject(
    val shortName: String,
    val fullName: String,
    val badgeColorHex: Long
) {
    MARXISM("马原", "马克思主义基本原理", 0xFF6B4C9A),
    XI_THOUGHT("习概", "习近平新时代中国特色社会主义思想概论", 0xFFB8292F),
    HISTORY_MAO("毛史", "毛中特与中国近现代史纲要", 0xFFB86B21),
    ETHICS("思法", "思想道德与法治", 0xFF2B7A5B),
    CONTEMPORARY("当代", "当代世界经济与政治", 0xFF24639C);

    val badgeColor: Color get() = Color(badgeColorHex)

    companion object {
        fun fromRaw(raw: String): HandbookSubject =
            entries.firstOrNull { it.shortName == raw } ?: MARXISM
    }
}

@Serializable
data class HandbookMeta(
    val title: String,
    val subtitle: String,
    val version: String,
    val totalTopics: Int
)

@Serializable
data class HandbookPayload(
    val meta: HandbookMeta,
    val topics: List<HandbookTopic>
)

@Serializable
data class HandbookPoint(
    val label: String,
    val text: String,
    val isKeyPoint: Boolean = false,
    val clozeKeywords: List<String> = emptyList()
) {
    val stableId: String get() = "$label::${text.take(16)}"

    fun toAnswerParagraph(): AnswerParagraph = AnswerParagraph(
        pointLabel = label,
        text = text,
        clozeKeywords = clozeKeywords
    )
}

@Serializable
data class HandbookTopic(
    val id: String,
    val subject: String,
    val number: Int,
    val title: String,
    val isKeyTopic: Boolean = false,
    val points: List<HandbookPoint> = emptyList()
) {
    val subjectCategory: HandbookSubject get() = HandbookSubject.fromRaw(subject)
    val shortCode: String get() = "$subject · 考点 $number"
    val characterCount: Int get() = points.sumOf { it.text.length }
    val clozeCount: Int get() = points.sumOf { it.clozeKeywords.size }
    val keyPointCount: Int get() = points.count { it.isKeyPoint }
}

@Serializable
data class PersistedHandbookState(
    val progressById: Map<String, SubQuestionProgress> = emptyMap(),
    val lastStudiedTopicId: String? = null,
    val customClozeByKey: Map<String, List<String>> = emptyMap()
)
