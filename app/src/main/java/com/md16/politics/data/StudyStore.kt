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
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class StudyStore(
    private val stateFile: File,
    val repository: QuestionRepository,
    private val secretStore: SecretKeyStore
) {
    constructor(context: Context, repository: QuestionRepository) : this(
        stateFile = File(context.filesDir, "md16_study_state_v1.json"),
        repository = repository,
        secretStore = AndroidSecretKeyStore(context)
    )

    private val _state = MutableStateFlow(loadStateWithSecretMigration())
    val state: StateFlow<PersistedStudyState> = _state.asStateFlow()

    val currentState: PersistedStudyState get() = _state.value

    fun progress(subQuestionId: String, snapshot: PersistedStudyState = _state.value): SubQuestionProgress =
        snapshot.progressById[subQuestionId] ?: SubQuestionProgress(subQuestionId = subQuestionId)

    fun topicMasteryRatio(topic: QuestionTopic, snapshot: PersistedStudyState = _state.value): Float {
        if (topic.subQuestions.isEmpty()) return 0f
        val totalScore = topic.subQuestions.sumOf { sq -> progress(sq.id, snapshot).mastery.progressWeight }
        return (totalScore / topic.subQuestions.size).toFloat().coerceIn(0f, 1f)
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
        persist(debounceMs = 250L)
    }

    fun updateSettings(debounceMs: Long = 0L, transform: (AppSettings) -> AppSettings) {
        val oldKey = _state.value.settings.customTTS.apiKey
        var newKey = oldKey
        _state.update { old ->
            val nextSettings = transform(old.settings)
            newKey = nextSettings.customTTS.apiKey
            old.copy(settings = nextSettings)
        }
        if (newKey != oldKey) {
            secretStore.saveApiKey(newKey)
        }
        persist(debounceMs = debounceMs)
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

    fun applyRestoredState(restored: PersistedStudyState) {
        _state.value = restored
        secretStore.saveApiKey(restored.settings.customTTS.apiKey)
        persist()
    }

    fun flushPendingSave() {
        PersistenceIO.flush(stateFile)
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
        val subs = repository.allSubQuestions
        if (subs.isEmpty()) return 0f
        val weighted = subs.sumOf { progress(it.id, snapshot).mastery.progressWeight }
        return (weighted / subs.size).toFloat().coerceIn(0f, 1f)
    }

    fun subjectProgress(category: SubjectCategory, snapshot: PersistedStudyState = _state.value): SubjectProgressInfo {
        val subs = repository.topics.filter { it.subjectCategory == category }.flatMap { it.subQuestions }
        val mastered = subs.count { progress(it.id, snapshot).mastery == MasteryLevel.MASTERED }
        val weighted = subs.sumOf { sq -> progress(sq.id, snapshot).mastery.progressWeight }
        val ratio = if (subs.isEmpty()) 0f else (weighted / subs.size).toFloat().coerceIn(0f, 1f)
        return SubjectProgressInfo(mastered = mastered, total = subs.size, ratio = ratio)
    }

    private fun loadStateWithSecretMigration(): PersistedStudyState {
        val loaded = PersistenceIO.loadWithBackup(stateFile, PersistedStudyState.serializer()) {
            PersistedStudyState()
        }
        val legacyPlainKey = loaded.settings.customTTS.trimmedKey
        return if (legacyPlainKey.isNotEmpty()) {
            // One-time transparent migration from legacy plaintext JSON into encrypted AndroidKeyStore
            secretStore.saveApiKey(legacyPlainKey)
            val scrubbed = sanitizeForDisk(loaded)
            PersistenceIO.scheduleWrite(stateFile, PersistedStudyState.serializer(), { scrubbed }, debounceMs = 0L)
            loaded
        } else {
            val secureKey = secretStore.loadApiKey()
            if (secureKey.isNotEmpty()) {
                loaded.copy(
                    settings = loaded.settings.copy(
                        customTTS = loaded.settings.customTTS.copy(apiKey = secureKey)
                    )
                )
            } else {
                loaded
            }
        }
    }

    private fun sanitizeForDisk(state: PersistedStudyState): PersistedStudyState =
        if (state.settings.customTTS.apiKey.isEmpty()) {
            state
        } else {
            state.copy(
                settings = state.settings.copy(
                    customTTS = state.settings.customTTS.copy(apiKey = "")
                )
            )
        }

    private fun persist(debounceMs: Long = 0L) {
        PersistenceIO.scheduleWrite(
            file = stateFile,
            serializer = PersistedStudyState.serializer(),
            valueProvider = { sanitizeForDisk(_state.value) },
            debounceMs = debounceMs
        )
    }
}
