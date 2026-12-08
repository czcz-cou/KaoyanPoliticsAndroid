package com.md16.politics.data

import com.md16.politics.model.StudyBackupPayload
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class BackupRestoreSummary(
    val md16Count: Int,
    val xiao4Count: Int,
    val handbookCount: Int,
    val xiFocusCount: Int
)

/**
 * Full-app backup & restore manager across all 4 isolated books.
 * Strictly strips TTS API keys on export and preserves the device's local KeyStore API key on restore.
 */
object BackupManager {

    fun suggestedFileName(): String {
        val dateStr = runCatching {
            LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
        }.getOrDefault("backup")
        return "考研政治背诵备份_$dateStr.json"
    }

    fun createPayload(
        studyStore: StudyStore,
        xiao4Store: Xiao4Store,
        handbookStore: HandbookStore,
        xiFocusStore: XiFocusStore,
        appVersion: String = "2.6.0"
    ): StudyBackupPayload {
        val rawMd16 = studyStore.currentState
        val sanitizedMd16 = rawMd16.copy(
            settings = rawMd16.settings.copy(
                customTTS = rawMd16.settings.customTTS.copy(apiKey = "")
            )
        )
        return StudyBackupPayload(
            schemaVersion = 1,
            exportedAtEpochMs = System.currentTimeMillis(),
            appVersion = appVersion,
            md16 = sanitizedMd16,
            xiao4 = xiao4Store.currentState,
            handbook = handbookStore.currentState,
            xiFocus = xiFocusStore.currentState
        )
    }

    fun exportJson(
        studyStore: StudyStore,
        xiao4Store: Xiao4Store,
        handbookStore: HandbookStore,
        xiFocusStore: XiFocusStore,
        appVersion: String = "2.6.0"
    ): String {
        val payload = createPayload(studyStore, xiao4Store, handbookStore, xiFocusStore, appVersion)
        return PersistenceIO.json.encodeToString(StudyBackupPayload.serializer(), payload)
    }

    fun decodeJson(rawJson: String): StudyBackupPayload {
        val payload = PersistenceIO.json.decodeFromString(StudyBackupPayload.serializer(), rawJson)
        require(payload.schemaVersion in 1..2) {
            "不支持的备份版本（schemaVersion=${payload.schemaVersion}），请升级应用后重试"
        }
        return payload
    }

    fun restoreFromJson(
        rawJson: String,
        studyStore: StudyStore,
        xiao4Store: Xiao4Store,
        handbookStore: HandbookStore,
        xiFocusStore: XiFocusStore
    ): BackupRestoreSummary {
        val payload = decodeJson(rawJson)
        // Preserve local KeyStore API key when restoring backup
        val localApiKey = studyStore.currentState.settings.customTTS.apiKey
        val restoredMd16 = payload.md16.copy(
            settings = payload.md16.settings.copy(
                customTTS = payload.md16.settings.customTTS.copy(apiKey = localApiKey)
            )
        )
        studyStore.applyRestoredState(restoredMd16)
        xiao4Store.applyRestoredState(payload.xiao4)
        handbookStore.applyRestoredState(payload.handbook)
        xiFocusStore.applyRestoredState(payload.xiFocus)
        return BackupRestoreSummary(
            md16Count = payload.md16.progressById.size,
            xiao4Count = payload.xiao4.progressById.size,
            handbookCount = payload.handbook.progressById.size,
            xiFocusCount = payload.xiFocus.progressById.size
        )
    }
}
