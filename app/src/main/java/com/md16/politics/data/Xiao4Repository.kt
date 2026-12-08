package com.md16.politics.data

import android.content.Context
import com.md16.politics.model.Xiao4Meta
import com.md16.politics.model.Xiao4Payload
import com.md16.politics.model.Xiao4Question
import com.md16.politics.model.Xiao4Set
import com.md16.politics.model.Xiao4SubItem
import com.md16.politics.model.Xiao4Subject
import kotlinx.serialization.json.Json

class Xiao4Repository(rawJson: String) {
    constructor(context: Context) : this(
        context.assets.open("Xiao4Data.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
    )

    val meta: Xiao4Meta
    val questions: List<Xiao4Question>
    val allSubItems: List<Xiao4SubItem>

    private val questionMap: Map<String, Xiao4Question>

    init {
        val json = Json { ignoreUnknownKeys = true }
        val payload = json.decodeFromString(Xiao4Payload.serializer(), rawJson)
        meta = payload.meta
        questions = payload.questions
        questionMap = questions.associateBy { it.id }
        allSubItems = questions.flatMap { q -> q.subQuestions.map { sq -> Xiao4SubItem(q, sq) } }
    }

    fun question(id: String): Xiao4Question? = questionMap[id]

    fun questionsIn(set: Xiao4Set): List<Xiao4Question> =
        questions.filter { it.setCategory == set }

    fun questionsIn(subject: Xiao4Subject): List<Xiao4Question> =
        questions.filter { it.subjectCategory == subject }

    fun previousQuestion(beforeId: String): Xiao4Question? {
        val idx = questions.indexOfFirst { it.id == beforeId }
        return if (idx > 0) questions[idx - 1] else null
    }

    fun nextQuestion(afterId: String): Xiao4Question? {
        val idx = questions.indexOfFirst { it.id == afterId }
        return if (idx in 0 until questions.lastIndex) questions[idx + 1] else null
    }
}
