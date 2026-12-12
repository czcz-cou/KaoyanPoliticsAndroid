package com.md16.politics.data

import android.content.Context
import com.md16.politics.model.HandbookSubject
import com.md16.politics.model.HandbookTopic
import com.md16.politics.model.MasteryLevel
import com.md16.politics.model.PersistedHandbookState
import com.md16.politics.model.SubQuestionProgress
import com.md16.politics.model.SubjectProgressInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * Strictly isolated mastery & bookmark store for 《决战考前必背手册》.
 */
class HandbookStore(
    private val stateFile: File,
    val repository: HandbookRepository
) {
    constructor(context: Context, repository: HandbookRepository) : this(
        stateFile = File(context.filesDir, "handbook_study_state_v1.json"),
        repository = repository
    )

    private val _state = MutableStateFlow(
        PersistenceIO.loadWithBackup(stateFile, PersistedHandbookState.serializer()) { PersistedHandbookState() }
    )
    val state: StateFlow<PersistedHandbookState> = _state.asStateFlow()

    val currentState: PersistedHandbookState get() = _state.value

    fun progress(topicId: String, snapshot: PersistedHandbookState = _state.value): SubQuestionProgress =
        snapshot.progressById[topicId] ?: SubQuestionProgress(subQuestionId = topicId)

    /** Pure single-select mastery toggle (no count stacking). */
    fun toggleMastery(topicId: String, level: MasteryLevel): MasteryLevel {
        var resultLevel = MasteryLevel.UNSTARTED
        _state.update { old ->
            val record = old.progressById[topicId] ?: SubQuestionProgress(topicId)
            val next = if (record.mastery == level) MasteryLevel.UNSTARTED else level
            resultLevel = next
            val updatedMap = old.progressById.toMutableMap()
            updatedMap[topicId] = record.copy(mastery = next)
            old.copy(progressById = updatedMap, lastStudiedTopicId = topicId)
        }
        persist()
        return resultLevel
    }

    fun toggleBookmark(topicId: String): Boolean {
        var bookmarked = false
        _state.update { old ->
            val record = old.progressById[topicId] ?: SubQuestionProgress(topicId)
            val next = !record.isBookmarked
            bookmarked = next
            val updatedMap = old.progressById.toMutableMap()
            updatedMap[topicId] = record.copy(isBookmarked = next)
            old.copy(progressById = updatedMap)
        }
        persist()
        return bookmarked
    }

    fun updateNote(topicId: String, note: String) {
        _state.update { old ->
            val record = old.progressById[topicId] ?: SubQuestionProgress(topicId)
            val updatedMap = old.progressById.toMutableMap()
            updatedMap[topicId] = record.copy(personalNote = note)
            old.copy(progressById = updatedMap)
        }
        persist()
    }

    fun markVisited(topicId: String) {
        if (_state.value.lastStudiedTopicId == topicId) return
        _state.update { it.copy(lastStudiedTopicId = topicId) }
        persist(debounceMs = 250L)
    }

    fun hasCustomCloze(key: String, snapshot: PersistedHandbookState = _state.value): Boolean =
        snapshot.customClozeByKey.containsKey(key)

    fun effectiveClozeKeywords(
        key: String,
        defaults: List<String>,
        useOnlyCustom: Boolean,
        snapshot: PersistedHandbookState = _state.value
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
        _state.update { PersistedHandbookState() }
        persist()
    }

    fun applyRestoredState(restored: PersistedHandbookState) {
        _state.value = restored
        persist()
    }

    fun flushPendingSave() {
        PersistenceIO.flush(stateFile)
    }

    companion object {
        fun clozeKey(topicId: String, pointIndex: Int): String = "${topicId}::p$pointIndex"
    }

    fun bookmarkedTopics(snapshot: PersistedHandbookState = _state.value): List<HandbookTopic> =
        repository.topics.filter { progress(it.id, snapshot).isBookmarked }

    fun weakAndBookmarkedTopics(snapshot: PersistedHandbookState = _state.value): List<HandbookTopic> {
        val filtered = repository.topics.filter { topic ->
            val p = progress(topic.id, snapshot)
            p.mastery == MasteryLevel.LEARNING || p.mastery == MasteryLevel.FAMILIAR || p.isBookmarked
        }
        return filtered.ifEmpty { repository.topics }
    }

    fun countByMastery(level: MasteryLevel, snapshot: PersistedHandbookState = _state.value): Int =
        repository.topics.count { progress(it.id, snapshot).mastery == level }

    fun overallProgressRatio(snapshot: PersistedHandbookState = _state.value): Float {
        val topics = repository.topics
        if (topics.isEmpty()) return 0f
        val weighted = topics.sumOf { progress(it.id, snapshot).mastery.progressWeight }
        return (weighted / topics.size).toFloat().coerceIn(0f, 1f)
    }

    fun subjectProgress(category: HandbookSubject, snapshot: PersistedHandbookState = _state.value): SubjectProgressInfo {
        val list = repository.topicsIn(category)
        val mastered = list.count { progress(it.id, snapshot).mastery == MasteryLevel.MASTERED }
        val weighted = list.sumOf { t -> progress(t.id, snapshot).mastery.progressWeight }
        val ratio = if (list.isEmpty()) 0f else (weighted / list.size).toFloat().coerceIn(0f, 1f)
        return SubjectProgressInfo(mastered = mastered, total = list.size, ratio = ratio)
    }

    private fun persist(debounceMs: Long = 0L) {
        PersistenceIO.scheduleWrite(
            file = stateFile,
            serializer = PersistedHandbookState.serializer(),
            valueProvider = { _state.value },
            debounceMs = debounceMs
        )
    }
}
