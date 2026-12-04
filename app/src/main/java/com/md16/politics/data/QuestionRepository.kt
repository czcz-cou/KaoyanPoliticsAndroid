package com.md16.politics.data

import android.content.Context
import com.md16.politics.model.DatasetMeta
import com.md16.politics.model.QuestionTopic
import com.md16.politics.model.QuestionsPayload
import com.md16.politics.model.SubQuestion
import kotlinx.serialization.json.Json

class QuestionRepository(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val meta: DatasetMeta
    val topics: List<QuestionTopic>
    val allSubQuestions: List<SubQuestion>

    private val topicMap: Map<Int, QuestionTopic>
    private val subQuestionMap: Map<String, SubQuestion>

    init {
        val raw = context.assets.open("QuestionsData.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val payload = json.decodeFromString(QuestionsPayload.serializer(), raw)
        meta = payload.meta
        topics = payload.topics
        allSubQuestions = topics.flatMap { it.subQuestions }
        topicMap = topics.associateBy { it.id }
        subQuestionMap = allSubQuestions.associateBy { it.id }
    }

    fun topic(id: Int): QuestionTopic? = topicMap[id]
    fun subQuestion(id: String): SubQuestion? = subQuestionMap[id]

    fun previousSubQuestion(beforeId: String): SubQuestion? {
        val idx = allSubQuestions.indexOfFirst { it.id == beforeId }
        if (idx < 0 || allSubQuestions.isEmpty()) return null
        return allSubQuestions[(idx - 1 + allSubQuestions.size) % allSubQuestions.size]
    }
}
