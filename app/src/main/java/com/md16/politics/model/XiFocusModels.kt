package com.md16.politics.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

/**
 * 11 thematic modules from 《习思想重点整理》.
 */
enum class XiFocusSection(
    val shortName: String,
    val fullName: String,
    val badgeColorHex: Long
) {
    PLAN_15("十五五规划", "“十五五”规划", 0xFFB8292F),
    PARTY_LEADERSHIP("党的领导", "党的全面领导", 0xFFA82026),
    ECONOMY("经济建设", "经济建设", 0xFFC05621),
    EDU_TECH_TALENT("教育科技", "教育科技人才", 0xFF24639C),
    POLITICS("政治建设", "政治建设", 0xFF7B2C5F),
    CULTURE("文化建设", "文化建设", 0xFF6B4C9A),
    SOCIETY("社会建设", "社会建设", 0xFFB86B21),
    ECOLOGY("生态建设", "生态建设", 0xFF2B7A5B),
    SECURITY("国家安全", "国家安全", 0xFF1E517B),
    GOVERNANCE("从严治党", "全面从严治党", 0xFF9C1F27),
    PARTY_BUILDING("党的建设", "党的建设", 0xFF8C3B1A);

    val badgeColor: Color get() = Color(badgeColorHex)

    companion object {
        fun fromRaw(raw: String): XiFocusSection =
            entries.firstOrNull { it.shortName == raw } ?: PLAN_15
    }
}

@Serializable
data class XiFocusMeta(
    val title: String,
    val subtitle: String,
    val version: String,
    val totalTopics: Int,
    val totalPoints: Int = 0
)

@Serializable
data class XiFocusPayload(
    val meta: XiFocusMeta,
    val topics: List<XiFocusTopic>
)

@Serializable
data class XiFocusPoint(
    val label: String,
    val text: String,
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
data class XiFocusTopic(
    val id: String,
    val section: String,
    val sectionTitle: String,
    val number: Int,
    val title: String,
    val points: List<XiFocusPoint> = emptyList()
) {
    val sectionCategory: XiFocusSection get() = XiFocusSection.fromRaw(section)
    val shortCode: String get() = "$section · 专题 $number"
    val characterCount: Int get() = points.sumOf { it.text.length }
    val clozeCount: Int get() = points.sumOf { it.clozeKeywords.size }
}

@Serializable
data class PersistedXiFocusState(
    val progressById: Map<String, SubQuestionProgress> = emptyMap(),
    val lastStudiedTopicId: String? = null,
    val customClozeByKey: Map<String, List<String>> = emptyMap()
)
