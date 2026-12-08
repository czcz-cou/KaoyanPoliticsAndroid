package com.md16.politics.data

import android.content.Context
import com.md16.politics.model.HandbookMeta
import com.md16.politics.model.HandbookPayload
import com.md16.politics.model.HandbookSubject
import com.md16.politics.model.HandbookTopic
import kotlinx.serialization.json.Json

class HandbookRepository(rawJson: String) {
    constructor(context: Context) : this(
        context.assets.open("HandbookData.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
    )

    val meta: HandbookMeta
    val topics: List<HandbookTopic>

    private val topicMap: Map<String, HandbookTopic>

    init {
        val json = Json { ignoreUnknownKeys = true }
        val payload = json.decodeFromString(HandbookPayload.serializer(), rawJson)
        meta = payload.meta
        topics = payload.topics
        topicMap = topics.associateBy { it.id }
    }

    fun topic(id: String): HandbookTopic? = topicMap[id]

    fun topicsIn(subject: HandbookSubject): List<HandbookTopic> =
        topics.filter { it.subjectCategory == subject }

    fun previousTopic(beforeId: String): HandbookTopic? {
        val idx = topics.indexOfFirst { it.id == beforeId }
        return if (idx > 0) topics[idx - 1] else null
    }

    fun nextTopic(afterId: String): HandbookTopic? {
        val idx = topics.indexOfFirst { it.id == afterId }
        return if (idx in 0 until topics.lastIndex) topics[idx + 1] else null
    }
}
