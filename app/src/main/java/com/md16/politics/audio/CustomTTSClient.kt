package com.md16.politics.audio

import android.content.Context
import com.md16.politics.model.CustomTTSConfig
import com.md16.politics.model.CustomTTSProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class CustomTTSException(message: String) : Exception(message)

/**
 * Official OpenAI-compatible & Azure Speech TTS client with:
 * - SHA-256 disk caching (100 MB LRU)
 * - In-flight request deduplication (prevents duplicate paid calls between active play & prefetch)
 * - Strict Content-Type & audio magic-byte validation (prevents caching HTTP 200 HTML/JSON errors)
 * - Unique temp staging files + mutex-protected LRU trimming
 */
class CustomTTSClient(context: Context) {
    private val cacheDir = File(context.cacheDir, "custom_tts_cache").apply { mkdirs() }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap<String, Deferred<File>>()
    private val trimMutex = Mutex()

    fun cacheKey(text: String, config: CustomTTSConfig): String {
        val raw = "v1|${config.protocolType.name}|${config.trimmedEndpoint}|${config.trimmedModel}|${config.trimmedVoice}|$text"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun synthesizeOrCached(text: String, config: CustomTTSConfig): File {
        val normalized = normalizeForOnlineTTS(text)
        if (normalized.isEmpty()) throw CustomTTSException("文本为空，无法合成")

        val key = cacheKey(normalized, config)
        val cached = withContext(Dispatchers.IO) {
            cacheDir.mkdirs()
            val file = File(cacheDir, "$key.mp3")
            if (file.exists() && file.length() > MIN_VALID_AUDIO_BYTES) {
                file.setLastModified(System.currentTimeMillis())
                file
            } else {
                null
            }
        }
        if (cached != null) return cached

        if (!config.isReady) {
            throw CustomTTSException("请先填写有效的接口地址和音色名称")
        }

        // Deduplicate concurrent requests for the exact same cache key
        val deferred = inFlight.computeIfAbsent(key) {
            val task = ioScope.async {
                downloadAndCache(normalized, config, key)
            }
            task.invokeOnCompletion {
                inFlight.remove(key, task)
            }
            task
        }
        return deferred.await()
    }

    private suspend fun downloadAndCache(normalized: String, config: CustomTTSConfig, key: String): File {
        val file = File(cacheDir, "$key.mp3")
        // Double-check cache in case a just-completed request already populated it
        if (file.exists() && file.length() > MIN_VALID_AUDIO_BYTES) {
            file.setLastModified(System.currentTimeMillis())
            return file
        }

        val conn = (URL(config.trimmedEndpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            doOutput = true
        }

        val bytes: ByteArray = try {
            val payloadBytes: ByteArray = when (config.protocolType) {
                CustomTTSProtocol.OPENAI_COMPATIBLE -> {
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    if (config.trimmedKey.isNotEmpty()) {
                        conn.setRequestProperty("Authorization", "Bearer ${config.trimmedKey}")
                    }
                    val body = JSONObject().apply {
                        if (config.trimmedModel.isNotEmpty()) put("model", config.trimmedModel)
                        put("input", normalized)
                        put("voice", config.trimmedVoice)
                        put("response_format", "mp3")
                    }
                    body.toString().toByteArray(Charsets.UTF_8)
                }

                CustomTTSProtocol.AZURE_SPEECH -> {
                    if (config.trimmedKey.isEmpty()) {
                        throw CustomTTSException("微软 Azure 接口需要填写 Subscription Key")
                    }
                    conn.setRequestProperty("Ocp-Apim-Subscription-Key", config.trimmedKey)
                    conn.setRequestProperty("Content-Type", "application/ssml+xml; charset=utf-8")
                    conn.setRequestProperty("X-Microsoft-OutputFormat", "audio-24khz-48kbitrate-mono-mp3")
                    conn.setRequestProperty("User-Agent", "KaoyanPoliticsAndroid")
                    val ssml = "<speak version='1.0' xml:lang='zh-CN'><voice name='${escapeXml(config.trimmedVoice)}'>${escapeXml(normalized)}</voice></speak>"
                    ssml.toByteArray(Charsets.UTF_8)
                }
            }

            conn.outputStream.use { it.write(payloadBytes) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = runCatching {
                    conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText().take(180).trim() }.orEmpty()
                }.getOrDefault("")
                val msg = if (errBody.isNotEmpty()) "请求失败（HTTP $code）：$errBody" else "请求失败（HTTP $code），请检查接口地址或 API Key"
                throw CustomTTSException(msg)
            }

            val contentType = conn.contentType?.lowercase().orEmpty()
            val rawBytes = conn.inputStream.use { it.readBytes() }
            if (isRejectedErrorContentType(contentType)) {
                val preview = rawBytes.decodeToString().take(140).trim()
                throw CustomTTSException("接口返回非音频内容（$contentType）：$preview")
            }
            if (!isLikelyAudioData(rawBytes)) {
                throw CustomTTSException("接口未返回有效音频数据，请检查模型、音色或代理配置")
            }
            rawBytes
        } finally {
            conn.disconnect()
        }

        val tmp = File(cacheDir, "${file.name}.${UUID.randomUUID()}.tmp")
        try {
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        } catch (e: Exception) {
            runCatching { tmp.delete() }
            throw e
        }

        trimCacheIfNeeded()
        return file
    }

    suspend fun invalidateCache(text: String, config: CustomTTSConfig) = withContext(Dispatchers.IO) {
        val normalized = normalizeForOnlineTTS(text)
        if (normalized.isEmpty()) return@withContext
        val file = File(cacheDir, "${cacheKey(normalized, config)}.mp3")
        runCatching { if (file.exists()) file.delete() }
    }

    fun cacheStats(): Pair<Int, Long> {
        val files = cacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp3") } ?: return 0 to 0L
        return files.size to files.sumOf { it.length() }
    }

    suspend fun cacheStatsAsync(): Pair<Int, Long> = withContext(Dispatchers.IO) {
        cacheStats()
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    suspend fun clearCacheAsync() = withContext(Dispatchers.IO) {
        trimMutex.withLock {
            clearCache()
        }
    }

    private suspend fun trimCacheIfNeeded() {
        trimMutex.withLock {
            val files = cacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp3") } ?: return
            var total = files.sumOf { it.length() }
            if (total <= MAX_CACHE_BYTES) return
            val target = (MAX_CACHE_BYTES * 8L) / 10L
            for (f in files.sortedBy { it.lastModified() }) {
                if (total <= target) break
                val len = f.length()
                if (f.delete()) total -= len
            }
        }
    }

    companion object {
        private const val MAX_CACHE_BYTES = 100L * 1024L * 1024L
        private const val MIN_VALID_AUDIO_BYTES = 200L

        fun isRejectedErrorContentType(contentType: String): Boolean {
            val ct = contentType.lowercase().trim()
            if (ct.isEmpty()) return false
            return ct.startsWith("text/") ||
                ct.contains("application/json") ||
                ct.contains("application/problem+json") ||
                ct.contains("application/xml") ||
                ct.contains("application/xhtml")
        }

        /**
         * Validates common audio container magic headers so HTTP 200 error pages/JSON are never cached as MP3.
         * Supports ID3v2 MP3, raw MPEG ADTS/MP3 frame sync, WAV/RIFF, Ogg, FLAC, and MP4/M4A (`ftyp`).
         */
        fun isLikelyAudioData(bytes: ByteArray): Boolean {
            if (bytes.size <= MIN_VALID_AUDIO_BYTES) return false
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            val b2 = bytes[2].toInt() and 0xFF
            val b3 = bytes[3].toInt() and 0xFF

            // ID3 tag ("ID3")
            if (b0 == 0x49 && b1 == 0x44 && b2 == 0x33) return true
            // Raw MPEG / ADTS sync word (11 leading 1-bits: 0xFF 0xE0..0xFF)
            if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) return true
            // WAV ("RIFF")
            if (b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46) return true
            // Ogg ("OggS")
            if (b0 == 0x4F && b1 == 0x67 && b2 == 0x67 && b3 == 0x53) return true
            // FLAC ("fLaC")
            if (b0 == 0x66 && b1 == 0x4C && b2 == 0x61 && b3 == 0x43) return true
            // MP4 / M4A ("....ftyp")
            if (bytes.size >= 8) {
                val b4 = bytes[4].toInt() and 0xFF
                val b5 = bytes[5].toInt() and 0xFF
                val b6 = bytes[6].toInt() and 0xFF
                val b7 = bytes[7].toInt() and 0xFF
                if (b4 == 0x66 && b5 == 0x74 && b6 == 0x79 && b7 == 0x70) return true
            }
            return false
        }

        fun splitIntoSentences(text: String): List<String> {
            val breakers = setOf('。', '！', '？', '；')
            val out = mutableListOf<String>()
            val buf = StringBuilder()
            for (ch in text) {
                buf.append(ch)
                if (ch in breakers) {
                    val s = buf.toString().trim()
                    if (s.isNotEmpty()) out.add(s)
                    buf.clear()
                }
            }
            val tail = buf.toString().trim()
            if (tail.isNotEmpty()) out.add(tail)
            return if (out.isEmpty()) listOf(text) else out
        }

        fun normalizeForOnlineTTS(text: String): String {
            var s = text.trim()
            val replacements = listOf(
                "（1）" to "第一问，",
                "（2）" to "第二问，",
                "(1)" to "第一问，",
                "(2)" to "第二问，",
                "①" to "第一，",
                "②" to "第二，",
                "③" to "第三，",
                "④" to "第四，",
                "⑤" to "第五，",
                "⑥" to "第六，",
                "人工智能+" to "人工智能加",
                "AI" to "人工智能",
                "APEC" to "亚太经合组织",
                "U-2" to "优二",
                "→" to "，进而",
                "↔" to "与",
                "·" to "，",
                "＋" to "和",
                "＝" to "也就是",
                "＞" to "大于"
            )
            for ((src, dst) in replacements) {
                s = s.replace(src, dst)
            }
            return s.trim()
        }

        private fun escapeXml(text: String): String = text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
