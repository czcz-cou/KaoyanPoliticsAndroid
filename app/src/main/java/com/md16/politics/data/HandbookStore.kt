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
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Strictly isolated mastery & bookmark store for 《决战考前必背手册》.
 */
class HandbookStore(
    context: Context,
    val repository: HandbookRepository
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }
    private val stateFile = File(context.filesDir, "handbook_study_state_v1.json")

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<PersistedHandbookState> = _state.asStateFlow()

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
        persist()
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

    companion object {
        fun clozeKey(topicId: String, pointIndex: Int): String = "${topicId}::p$pointIndex"
    }

    fun bookmarkedTopics(snapshot: PersistedHandbookState = _state.value): List<HandbookTopic> =
        repository.topics.filter { progress(it.id, snapshot).isBookmarked }

    fun countByMastery(level: MasteryLevel, snapshot: PersistedHandbookState = _state.value): Int =
        repository.topics.count { progress(it.id, snapshot).mastery == level }

    fun overallProgressRatio(snapshot: PersistedHandbookState = _state.value): Float {
        val total = maxOf(1, repository.topics.size)
        val mastered = countByMastery(MasteryLevel.MASTERED, snapshot)
        val familiar = countByMastery(MasteryLevel.FAMILIAR, snapshot)
        val learning = countByMastery(MasteryLevel.LEARNING, snapshot)
        val weighted = mastered + familiar * 0.6 + learning * 0.25
        return (weighted / total).toFloat().coerceIn(0f, 1f)
    }

    fun subjectProgress(category: HandbookSubject, snapshot: PersistedHandbookState = _state.value): SubjectProgressInfo {
        val list = repository.topicsIn(category)
        val mastered = list.count { progress(it.id, snapshot).mastery == MasteryLevel.MASTERED }
        val weighted = list.sumOf { t ->
            when (progress(t.id, snapshot).mastery) {
                MasteryLevel.UNSTARTED -> 0.0
                MasteryLevel.LEARNING -> 0.3
                MasteryLevel.FAMILIAR -> 0.65
                MasteryLevel.MASTERED -> 1.0
            }
        }
        val ratio = if (list.isEmpty()) 0f else (weighted / list.size).toFloat()
        return SubjectProgressInfo(mastered = mastered, total = list.size, ratio = ratio)
    }

    private fun loadState(): PersistedHandbookState {
        if (!stateFile.exists()) return PersistedHandbookState()
        return try {
            json.decodeFromString(PersistedHandbookState.serializer(), stateFile.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            PersistedHandbookState()
        }
    }

    private fun persist() {
        try {
            val encoded = json.encodeToString(PersistedHandbookState.serializer(), _state.value)
            val tmp = File(stateFile.parentFile, "${stateFile.name}.tmp")
            tmp.writeText(encoded, Charsets.UTF_8)
            tmp.renameTo(stateFile)
        } catch (_: Exception) {
            // Best-effort persistence
        }
    }
}
