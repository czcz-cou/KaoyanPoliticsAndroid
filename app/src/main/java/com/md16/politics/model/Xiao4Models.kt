package com.md16.politics.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class Xiao4Set(
    val number: Int,
    val shortName: String,
    val badgeText: String,
    val badgeColorHex: Long
) {
    SET1(1, "第一套", "卷一", 0xFF1B6B50),
    SET2(2, "第二套", "卷二", 0xFF24639C),
    SET3(3, "第三套", "卷三", 0xFF9C4221),
    SET4(4, "第四套", "卷四", 0xFF6B4C9A);

    val badgeColor: Color get() = Color(badgeColorHex)

    companion object {
        fun fromNumber(num: Int): Xiao4Set = entries.firstOrNull { it.number == num } ?: SET1
    }
}

enum class Xiao4Subject(
    val shortName: String,
    val questionNumber: Int,
    val fullName: String,
    val badgeColorHex: Long
) {
    MARXISM("马原", 34, "第 34 题 · 马克思主义基本原理", 0xFF6B4C9A),
    XI_THOUGHT("习概", 35, "第 35 题 · 习近平新时代中国特色社会主义思想概论", 0xFFB8292F),
    HISTORY("史纲", 36, "第 36 题 · 中国近现代史纲要", 0xFFB86B21),
    ETHICS("思法", 37, "第 37 题 · 思想道德与法治", 0xFF2B7A5B),
    CONTEMPORARY("当代", 38, "第 38 题 · 当代世界经济与政治", 0xFF24639C);

    val badgeColor: Color get() = Color(badgeColorHex)
    val chipTitle: String get() = "$questionNumber$shortName"

    companion object {
        fun fromRaw(raw: String): Xiao4Subject =
            entries.firstOrNull { it.shortName == raw } ?: MARXISM
    }
}

@Serializable
data class Xiao4Meta(
    val title: String,
    val subtitle: String,
    val version: String,
    val totalSets: Int = 4,
    val totalQuestions: Int = 20,
    val totalSubQuestions: Int = 40
)

@Serializable
data class Xiao4Payload(
    val meta: Xiao4Meta,
    val questions: List<Xiao4Question>
)

@Serializable
data class Xiao4SubQuestion(
    val id: String,
    val index: Int,
    val question: String,
    val outlineTitle: String = "",
    val outlinePoints: List<String> = emptyList(),
    val outlineClozeKeywords: List<List<String>> = emptyList(),
    val answerNote: String = "",
    val paragraphs: List<AnswerParagraph> = emptyList()
) {
    val outlineParagraphs: List<AnswerParagraph>
        get() = outlinePoints.mapIndexed { idx, text ->
            val kws = outlineClozeKeywords.getOrNull(idx).orEmpty()
            AnswerParagraph(pointLabel = "提纲 ${idx + 1}", text = text, clozeKeywords = kws)
        }

    val characterCount: Int get() = paragraphs.sumOf { it.text.length }
    val outlineCharacterCount: Int get() = outlinePoints.sumOf { it.length }
    val clozeCount: Int get() = paragraphs.sumOf { it.clozeKeywords.size }
    val outlineClozeCount: Int get() = outlineClozeKeywords.sumOf { it.size }
}

@Serializable
data class Xiao4Question(
    val id: String,
    val setNumber: Int,
    val questionNumber: Int,
    val subject: String,
    val title: String,
    val subQuestions: List<Xiao4SubQuestion> = emptyList()
) {
    val setCategory: Xiao4Set get() = Xiao4Set.fromNumber(setNumber)
    val subjectCategory: Xiao4Subject get() = Xiao4Subject.fromRaw(subject)
    val shortCode: String get() = "${setCategory.badgeText} · 第${questionNumber}题"
    val totalClozeCount: Int get() = subQuestions.sumOf { it.clozeCount }
    val totalOutlineClozeCount: Int get() = subQuestions.sumOf { it.outlineClozeCount }
}

data class Xiao4SubItem(
    val question: Xiao4Question,
    val subQuestion: Xiao4SubQuestion
)

@Serializable
data class PersistedXiao4State(
    val progressById: Map<String, SubQuestionProgress> = emptyMap(),
    val lastStudiedSubQuestionId: String? = null,
    val customClozeByKey: Map<String, List<String>> = emptyMap()
)
