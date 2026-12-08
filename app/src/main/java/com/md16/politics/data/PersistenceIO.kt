package com.md16.politics.data

import android.util.Log
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Shared single-threaded background persistence helper with:
 * - Non-blocking serialized disk writes (prevents UI jank on sliders/taps)
 * - Debounced writes with immediate flush support on Activity.onStop()
 * - Atomic `.tmp` staging + `.bak` backup & automatic recovery on corrupted JSON
 */
object PersistenceIO {
    private const val TAG = "PersistenceIO"

    val json: Json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val scheduler = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "KaoyanPolitics-PersistenceIO").apply { isDaemon = true }
    }

    private data class PendingTask(
        val future: ScheduledFuture<*>,
        val payloadProvider: () -> String
    )

    private val pendingTasks = ConcurrentHashMap<String, PendingTask>()

    fun <T> loadWithBackup(
        file: File,
        serializer: KSerializer<T>,
        defaultValue: () -> T
    ): T {
        val primary = tryDecode(file, serializer)
        if (primary != null) return primary

        val backup = backupFileFor(file)
        val recovered = tryDecode(backup, serializer)
        if (recovered != null) {
            logWarn("Recovered ${file.name} from backup ${backup.name}")
            return recovered
        }
        return defaultValue()
    }

    private fun <T> tryDecode(file: File, serializer: KSerializer<T>): T? {
        if (!file.exists() || file.length() <= 0L) return null
        return try {
            json.decodeFromString(serializer, file.readText(Charsets.UTF_8))
        } catch (e: Exception) {
            logError("Failed to decode ${file.name}", e)
            null
        }
    }

    fun <T> scheduleWrite(
        file: File,
        serializer: KSerializer<T>,
        valueProvider: () -> T,
        debounceMs: Long = 0L
    ) {
        val key = file.absolutePath
        val encodeProvider = { json.encodeToString(serializer, valueProvider()) }

        pendingTasks.remove(key)?.future?.cancel(false)

        val task = Runnable {
            pendingTasks.remove(key)
            val content = try {
                encodeProvider()
            } catch (e: Exception) {
                logError("Failed to encode ${file.name}", e)
                return@Runnable
            }
            writeAtomically(file, content)
        }

        val future = scheduler.schedule(task, debounceMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
        pendingTasks[key] = PendingTask(future, encodeProvider)
    }

    /**
     * Synchronously drains any debounced or queued writes to disk (safe for Activity.onStop() & unit tests).
     */
    fun flush(file: File) {
        val key = file.absolutePath
        val pending = pendingTasks.remove(key)
        if (pending != null) {
            pending.future.cancel(false)
            try {
                val content = pending.payloadProvider()
                scheduler.submit { writeAtomically(file, content) }.get(2_000L, TimeUnit.MILLISECONDS)
            } catch (e: Exception) {
                logError("Flush failed for ${file.name}", e)
            }
        } else {
            // Drain any already-running task on the single writer thread
            runCatching {
                scheduler.submit { }.get(2_000L, TimeUnit.MILLISECONDS)
            }
        }
    }

    fun flushAll() {
        val snapshot = pendingTasks.keys.toList()
        for (key in snapshot) {
            val pending = pendingTasks.remove(key) ?: continue
            pending.future.cancel(false)
            val target = File(key)
            val content = runCatching { pending.payloadProvider() }.getOrNull() ?: continue
            scheduler.submit { writeAtomically(target, content) }
        }
        runCatching {
            scheduler.submit { }.get(2_500L, TimeUnit.MILLISECONDS)
        }
    }

    fun writeAtomically(file: File, content: String): Boolean {
        return try {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            val bak = backupFileFor(file)

            tmp.writeText(content, Charsets.UTF_8)

            if (file.exists() && file.length() > 0L) {
                runCatching {
                    if (bak.exists()) bak.delete()
                    file.copyTo(bak, overwrite = true)
                }
            }

            if (tmp.renameTo(file)) {
                true
            } else {
                // Fallback when filesystem prevents overwrite via renameTo
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
                true
            }
        } catch (e: Exception) {
            logError("Atomic write failed for ${file.name}", e)
            false
        }
    }

    private fun backupFileFor(file: File): File = File(file.parentFile, "${file.name}.bak")

    private fun logWarn(msg: String) {
        runCatching { Log.w(TAG, msg) }
    }

    private fun logError(msg: String, tr: Throwable) {
        runCatching { Log.e(TAG, msg, tr) }
    }
}
