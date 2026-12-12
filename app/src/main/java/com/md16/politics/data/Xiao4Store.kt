package com.md16.politics.data

import android.content.Context
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.PersistedXiao4State
import com.md16.politics.model.SubQuestionProgress
import com.md16.politics.model.SubjectProgressInfo
import com.md16.politics.model.Xiao4Set
import com.md16.politics.model.Xiao4SubItem
import com.md16.politics.model.Xiao4Subject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * Strictly isolated mastery, bookmark & custom-cloze store for 《肖四主观题》.
 */
class Xiao4Store(
    private val stateFile: File,
    val repository: Xiao4Repository
) {
    constructor(context: Context, repository: Xiao4Repository) : this(
        stateFile = File(context.filesDir, "xiao4_study_state_v1.json"),
        repository = repository
    )

    private val _state = MutableStateFlow(
        PersistenceIO.loadWithBackup(stateFile, PersistedXiao4State.serializer()) { PersistedXiao4State() }
    )
    val state: StateFlow<PersistedXiao4State> = _state.asStateFlow()

    val currentState: PersistedXiao4State get() = _state.value

    fun progress(subQuestionId: String, snapshot: PersistedXiao4State = _state.value): SubQuestionProgress =
        snapshot.progressById[subQuestionId] ?: SubQuestionProgress(subQuestionId = subQuestionId)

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
        persist(debounceMs = 250L)
    }

    fun hasCustomCloze(key: String, snapshot: PersistedXiao4State = _state.value): Boolean =
        snapshot.customClozeByKey.containsKey(key)

    fun effectiveClozeKeywords(
        key: String,
        defaults: List<String>,
        useOnlyCustom: Boolean,
        snapshot: PersistedXiao4State = _state.value
    ): List<String> {
        snapshot.customClozeByKey[key]?.let { return it }
        return if (useOnlyCustom) emptyList() else defaults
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
        _state.update { PersistedXiao4State() }
        persist()
    }

    fun applyRestoredState(restored: PersistedXiao4State) {
        _state.value = restored
        persist()
    }

    fun flushPendingSave() {
        PersistenceIO.flush(stateFile)
    }

    companion object {
        fun clozeKey(subQuestionId: String, paragraphIndex: Int): String = "${subQuestionId}::p$paragraphIndex"
        fun outlineClozeKey(subQuestionId: String, pointIndex: Int): String = "${subQuestionId}::o$pointIndex"
    }

    fun bookmarkedItems(snapshot: PersistedXiao4State = _state.value): List<Xiao4SubItem> =
        repository.allSubItems.filter { progress(it.subQuestion.id, snapshot).isBookmarked }

    fun weakAndBookmarkedItems(snapshot: PersistedXiao4State = _state.value): List<Xiao4SubItem> {
        val filtered = repository.allSubItems.filter { item ->
            val p = progress(item.subQuestion.id, snapshot)
            p.mastery == MasteryLevel.LEARNING || p.mastery == MasteryLevel.FAMILIAR || p.isBookmarked
        }
        return filtered.ifEmpty { repository.allSubItems }
    }

    fun countByMastery(level: MasteryLevel, snapshot: PersistedXiao4State = _state.value): Int =
        repository.allSubItems.count { progress(it.subQuestion.id, snapshot).mastery == level }

    fun overallProgressRatio(snapshot: PersistedXiao4State = _state.value): Float {
        val items = repository.allSubItems
        if (items.isEmpty()) return 0f
        val weighted = items.sumOf { progress(it.subQuestion.id, snapshot).mastery.progressWeight }
        return (weighted / items.size).toFloat().coerceIn(0f, 1f)
    }

    fun setProgress(set: Xiao4Set, snapshot: PersistedXiao4State = _state.value): SubjectProgressInfo {
        val subs = repository.questionsIn(set).flatMap { it.subQuestions }
        val mastered = subs.count { progress(it.id, snapshot).mastery == MasteryLevel.MASTERED }
        val weighted = subs.sumOf { sq -> progress(sq.id, snapshot).mastery.progressWeight }
        val ratio = if (subs.isEmpty()) 0f else (weighted / subs.size).toFloat().coerceIn(0f, 1f)
        return SubjectProgressInfo(mastered = mastered, total = subs.size, ratio = ratio)
    }

    fun subjectProgress(subject: Xiao4Subject, snapshot: PersistedXiao4State = _state.value): SubjectProgressInfo {
        val subs = repository.questionsIn(subject).flatMap { it.subQuestions }
        val mastered = subs.count { progress(it.id, snapshot).mastery == MasteryLevel.MASTERED }
        val weighted = subs.sumOf { sq -> progress(sq.id, snapshot).mastery.progressWeight }
        val ratio = if (subs.isEmpty()) 0f else (weighted / subs.size).toFloat().coerceIn(0f, 1f)
        return SubjectProgressInfo(mastered = mastered, total = subs.size, ratio = ratio)
    }

    private fun persist(debounceMs: Long = 0L) {
        PersistenceIO.scheduleWrite(
            file = stateFile,
            serializer = PersistedXiao4State.serializer(),
            valueProvider = { _state.value },
            debounceMs = debounceMs
        )
    }
}
