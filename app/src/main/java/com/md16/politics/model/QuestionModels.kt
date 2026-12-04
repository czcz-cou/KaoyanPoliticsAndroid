package com.md16.politics.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class SubjectCategory(
    val shortName: String,
    val fullName: String,
    val badgeColorHex: Long
) {
    MARXISM("马原", "马克思主义基本原理", 0xFF6B4C9A),
    XI_THOUGHT("习思想", "习思想与毛中特", 0xFFB8292F),
    HISTORY("史纲", "中国近现代史纲要", 0xFFB86B21),
    ETHICS("思修", "思想道德与法治", 0xFF2B7A5B),
    CONTEMPORARY("当代", "当代世界经济与政治", 0xFF24639C);

    val badgeColor: Color get() = Color(badgeColorHex)

    companion object {
        fun fromRaw(raw: String): SubjectCategory =
            entries.firstOrNull { it.shortName == raw } ?: MARXISM
    }
}

@Serializable
data class DatasetMeta(
    val title: String,
    val subtitle: String,
    val version: String,
    val totalTopics: Int,
    val totalSubQuestions: Int
)

@Serializable
data class QuestionsPayload(
    val meta: DatasetMeta,
    val topics: List<QuestionTopic>
)

@Serializable
data class MindMapNode(
    val label: String,
    val detail: String
) {
    val stableId: String get() = "$label::$detail"
}

@Serializable
data class AnswerParagraph(
    val pointLabel: String,
    val text: String,
    val clozeKeywords: List<String> = emptyList()
) {
    val stableId: String get() = "$pointLabel::${text.take(16)}"
}

@Serializable
data class SubQuestion(
    val id: String,
    val topicId: Int,
    val index: Int,
    val mindMapTitle: String,
    val mindMap: List<MindMapNode> = emptyList(),
    val question: String,
    val paragraphs: List<AnswerParagraph> = emptyList()
) {
    val shortCode: String get() = "第 $topicId 题（$index）"
    val characterCount: Int get() = paragraphs.sumOf { it.text.length }
    val clozeCount: Int get() = paragraphs.sumOf { it.clozeKeywords.size }
    val estimatedListenSeconds: Int
        get() = maxOf(20, ((characterCount + question.length) / 4.2).toInt())
}

@Serializable
data class QuestionTopic(
    val id: Int,
    val subject: String,
    val title: String,
    val shortTitle: String,
    val tags: List<String> = emptyList(),
    val subQuestions: List<SubQuestion> = emptyList()
) {
    val subjectCategory: SubjectCategory get() = SubjectCategory.fromRaw(subject)
}
