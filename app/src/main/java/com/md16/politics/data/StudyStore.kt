package com.md16.politics.data

import android.content.Context
import com.md16.politics.model.AppSettings
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.PersistedStudyState
import com.md16.politics.model.QuestionTopic
import com.md16.politics.model.SubQuestion
import com.md16.politics.model.SubQuestionProgress
import com.md16.politics.model.SubjectCategory
import com.md16.politics.model.SubjectProgressInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class StudyStore(
    context: Context,
    val repository: QuestionRepository
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }
    private val stateFile = File(context.filesDir, "md16_study_state_v1.json")

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<PersistedStudyState> = _state.asStateFlow()

    val currentState: PersistedStudyState get() = _state.value

    fun progress(subQuestionId: String, snapshot: PersistedStudyState = _state.value): SubQuestionProgress =
        snapshot.progressById[subQuestionId] ?: SubQuestionProgress(subQuestionId = subQuestionId)

    fun topicMasteryRatio(topic: QuestionTopic, snapshot: PersistedStudyState = _state.value): Float {
        if (topic.subQuestions.isEmpty()) return 0f
        val totalScore = topic.subQuestions.sumOf { sq ->
            when (progress(sq.id, snapshot).mastery) {
                MasteryLevel.UNSTARTED -> 0.0
                MasteryLevel.LEARNING -> 0.3
                MasteryLevel.FAMILIAR -> 0.65
                MasteryLevel.MASTERED -> 1.0
            }
        }
        return (totalScore / topic.subQuestions.size).toFloat()
    }

    /**
     * Pure single-select mastery toggle:
     * switching states never stacks review counts; tapping the selected state clears it back to UNSTARTED.
     */
    fun toggleMastery(subQuestionId: String, level: MasteryLevel): MasteryLevel {
        var resultLevel = MasteryLevel.UNSTARTED
        _state.update { old ->
            val record = old.progressById[subQuestionId] ?: SubQuestionProgress(subQuestionId)
            val next = if (record.mastery == level) MasteryLevel.UNSTARTED else level
            resultLevel = next
            val updatedMap = old.progressById.toMutableMap()
            updatedMap[subQuestionId] = record.copy(mastery = next)
            old.copy(progressById = updatedMap, lastStudiedSubQuestionId = subQuestionId)
        }
        persist()
        return resultLevel
    }

    fun toggleBookmark(subQuestionId: String): Boolean {
        var bookmarked = false
        _state.update { old ->
            val record = old.progressById[subQuestionId] ?: SubQuestionProgress(subQuestionId)
            val next = !record.isBookmarked
            bookmarked = next
            val updatedMap = old.progressById.toMutableMap()
            updatedMap[subQuestionId] = record.copy(isBookmarked = next)
            old.copy(progressById = updatedMap)
        }
        persist()
        return bookmarked
    }

    fun updateNote(subQuestionId: String, note: String) {
        _state.update { old ->
            val record = old.progressById[subQuestionId] ?: SubQuestionProgress(subQuestionId)
            val updatedMap = old.progressById.toMutableMap()
            updatedMap[subQuestionId] = record.copy(personalNote = note)
            old.copy(progressById = updatedMap)
        }
        persist()
    }

    fun markVisited(subQuestionId: String) {
        if (_state.value.lastStudiedSubQuestionId == subQuestionId) return
        _state.update { it.copy(lastStudiedSubQuestionId = subQuestionId) }
        persist()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _state.update { old -> old.copy(settings = transform(old.settings)) }
        persist()
    }

    fun hasCustomCloze(key: String, snapshot: PersistedStudyState = _state.value): Boolean =
        snapshot.customClozeByKey.containsKey(key)

    fun effectiveClozeKeywords(
        key: String,
        defaults: List<String>,
        snapshot: PersistedStudyState = _state.value
    ): List<String> {
        snapshot.customClozeByKey[key]?.let { return it }
        return if (snapshot.settings.useOnlyCustomCloze) emptyList() else defaults
    }

    fun setCustomClozeKeywords(key: String, keywords: List<String>) {
        val cleaned = keywords.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        _state.update { old ->
            val updated = old.customClozeByKey.toMutableMap()
            updated[key] = cleaned
            old.copy(customClozeByKey = updated)
        }
        persist()
    }

    fun resetCustomCloze(key: String) {
        _state.update { old ->
            val updated = old.customClozeByKey.toMutableMap()
            updated.remove(key)
            old.copy(customClozeByKey = updated)
        }
        persist()
    }

    fun resetAllProgress() {
        _state.update { old ->
            old.copy(
                progressById = emptyMap(),
                lastStudiedSubQuestionId = null,
                customClozeByKey = emptyMap()
            )
        }
        persist()
    }

    companion object {
        fun clozeKey(subQuestionId: String, paragraphIndex: Int): String = "${subQuestionId}::p$paragraphIndex"
    }

    fun daysUntilExam(snapshot: PersistedStudyState = _state.value): Int {
        return try {
            val exam = LocalDate.parse(snapshot.settings.examDateIso)
            val today = LocalDate.now()
            maxOf(0L, ChronoUnit.DAYS.between(today, exam)).toInt()
        } catch (_: Exception) {
            0
        }
    }

    fun bookmarkedSubQuestions(snapshot: PersistedStudyState = _state.value): List<SubQuestion> =
        repository.allSubQuestions.filter { progress(it.id, snapshot).isBookmarked }

    fun weakAndBookmarkedSubQuestions(snapshot: PersistedStudyState = _state.value): List<SubQuestion> {
        val filtered = repository.allSubQuestions.filter { sq ->
            val p = progress(sq.id, snapshot)
            p.mastery == MasteryLevel.LEARNING || p.mastery == MasteryLevel.FAMILIAR || p.isBookmarked
        }
        return filtered.ifEmpty { repository.allSubQuestions }
    }

    fun countByMastery(level: MasteryLevel, snapshot: PersistedStudyState = _state.value): Int =
        repository.allSubQuestions.count { progress(it.id, snapshot).mastery == level }

    fun overallProgressRatio(snapshot: PersistedStudyState = _state.value): Float {
        val total = maxOf(1, repository.allSubQuestions.size)
        val mastered = countByMastery(MasteryLevel.MASTERED, snapshot)
        val familiar = countByMastery(MasteryLevel.FAMILIAR, snapshot)
        val learning = countByMastery(MasteryLevel.LEARNING, snapshot)
        val weighted = mastered + familiar * 0.6 + learning * 0.25
        return (weighted / total).toFloat().coerceIn(0f, 1f)
    }

    fun subjectProgress(category: SubjectCategory, snapshot: PersistedStudyState = _state.value): SubjectProgressInfo {
        val subs = repository.topics.filter { it.subjectCategory == category }.flatMap { it.subQuestions }
        val mastered = subs.count { progress(it.id, snapshot).mastery == MasteryLevel.MASTERED }
        val weighted = subs.sumOf { sq ->
            when (progress(sq.id, snapshot).mastery) {
                MasteryLevel.UNSTARTED -> 0.0
                MasteryLevel.LEARNING -> 0.3
                MasteryLevel.FAMILIAR -> 0.65
                MasteryLevel.MASTERED -> 1.0
            }
        }
        val ratio = if (subs.isEmpty()) 0f else (weighted / subs.size).toFloat()
        return SubjectProgressInfo(mastered = mastered, total = subs.size, ratio = ratio)
    }

    private fun loadState(): PersistedStudyState {
        if (!stateFile.exists()) return PersistedStudyState()
        return try {
            json.decodeFromString(PersistedStudyState.serializer(), stateFile.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            PersistedStudyState()
        }
    }

    private fun persist() {
        try {
            val encoded = json.encodeToString(PersistedStudyState.serializer(), _state.value)
            val tmp = File(stateFile.parentFile, "${stateFile.name}.tmp")
            tmp.writeText(encoded, Charsets.UTF_8)
            tmp.renameTo(stateFile)
        } catch (_: Exception) {
            // Best-effort persistence
        }
    }
}
