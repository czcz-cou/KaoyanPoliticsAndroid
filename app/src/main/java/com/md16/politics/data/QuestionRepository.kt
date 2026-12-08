package com.md16.politics.data

import android.content.Context
import com.md16.politics.model.DatasetMeta
import com.md16.politics.model.QuestionTopic
import com.md16.politics.model.QuestionsPayload
import com.md16.politics.model.SubQuestion
import kotlinx.serialization.json.Json

class QuestionRepository(rawJson: String) {
    constructor(context: Context) : this(
        context.assets.open("QuestionsData.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
    )

    val meta: DatasetMeta
    val topics: List<QuestionTopic>
    val allSubQuestions: List<SubQuestion>

    private val topicMap: Map<Int, QuestionTopic>
    private val subQuestionMap: Map<String, SubQuestion>

    init {
        val json = Json { ignoreUnknownKeys = true }
        val payload = json.decodeFromString(QuestionsPayload.serializer(), rawJson)
        meta = payload.meta
        topics = payload.topics
        allSubQuestions = topics.flatMap { it.subQuestions }
        topicMap = topics.associateBy { it.id }
        subQuestionMap = allSubQuestions.associateBy { it.id }
    }

    fun topic(id: Int): QuestionTopic? = topicMap[id]
    fun subQuestion(id: String): SubQuestion? = subQuestionMap[id]

    fun previousTopic(beforeId: Int): QuestionTopic? {
        val idx = topics.indexOfFirst { it.id == beforeId }
        return if (idx > 0) topics[idx - 1] else null
    }

    fun nextTopic(afterId: Int): QuestionTopic? {
        val idx = topics.indexOfFirst { it.id == afterId }
        return if (idx in 0 until topics.lastIndex) topics[idx + 1] else null
    }

    fun previousSubQuestion(beforeId: String): SubQuestion? {
        val idx = allSubQuestions.indexOfFirst { it.id == beforeId }
        if (idx < 0 || allSubQuestions.isEmpty()) return null
        return allSubQuestions[(idx - 1 + allSubQuestions.size) % allSubQuestions.size]
    }
}
