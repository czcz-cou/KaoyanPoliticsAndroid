package com.md16.politics.data

import android.content.Context
import com.md16.politics.model.XiFocusMeta
import com.md16.politics.model.XiFocusPayload
import com.md16.politics.model.XiFocusSection
import com.md16.politics.model.XiFocusTopic
import kotlinx.serialization.json.Json

class XiFocusRepository(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val meta: XiFocusMeta
    val topics: List<XiFocusTopic>

    private val topicMap: Map<String, XiFocusTopic>

    init {
        val raw = context.assets.open("XiFocusData.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val payload = json.decodeFromString(XiFocusPayload.serializer(), raw)
        meta = payload.meta
        topics = payload.topics
        topicMap = topics.associateBy { it.id }
    }

    val totalPointsCount: Int
        get() = topics.sumOf { it.points.size }

    fun topic(id: String): XiFocusTopic? = topicMap[id]

    fun topicsIn(section: XiFocusSection): List<XiFocusTopic> =
        topics.filter { it.sectionCategory == section }

    fun previousTopic(beforeId: String): XiFocusTopic? {
        val idx = topics.indexOfFirst { it.id == beforeId }
        return if (idx > 0) topics[idx - 1] else null
    }

    fun nextTopic(afterId: String): XiFocusTopic? {
        val idx = topics.indexOfFirst { it.id == afterId }
        return if (idx in 0 until topics.lastIndex) topics[idx + 1] else null
    }
}
