package com.md16.politics.audio

import android.content.Context
import com.md16.politics.model.CustomTTSConfig
import com.md16.politics.model.CustomTTSProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class CustomTTSException(message: String) : Exception(message)

/**
 * Official OpenAI-compatible & Azure Speech TTS client with SHA-256 disk caching (100 MB LRU).
 */
class CustomTTSClient(context: Context) {
    private val cacheDir = File(context.cacheDir, "custom_tts_cache").apply { mkdirs() }

    fun cacheKey(text: String, config: CustomTTSConfig): String {
        val raw = "v1|${config.protocolType.name}|${config.trimmedEndpoint}|${config.trimmedModel}|${config.trimmedVoice}|$text"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun synthesizeOrCached(text: String, config: CustomTTSConfig): File = withContext(Dispatchers.IO) {
        val normalized = normalizeForOnlineTTS(text)
        if (normalized.isEmpty()) throw CustomTTSException("文本为空，无法合成")

        cacheDir.mkdirs()
        val file = File(cacheDir, "${cacheKey(normalized, config)}.mp3")
        if (file.exists() && file.length() > 200L) {
            file.setLastModified(System.currentTimeMillis())
            return@withContext file
        }

        if (!config.isReady) {
            throw CustomTTSException("请先填写有效的接口地址和音色名称")
        }

        val conn = (URL(config.trimmedEndpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            doOutput = true
        }

        try {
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

            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.size <= 200) {
                throw CustomTTSException("接口未返回有效音频数据，请检查模型或音色名称")
            }

            val tmp = File(cacheDir, "${file.name}.tmp")
            tmp.writeBytes(bytes)
            tmp.renameTo(file)
            trimCacheIfNeeded()
            file
        } finally {
            conn.disconnect()
        }
    }

    fun cacheStats(): Pair<Int, Long> {
        val files = cacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp3") } ?: return 0 to 0L
        return files.size to files.sumOf { it.length() }
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun trimCacheIfNeeded() {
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

    companion object {
        private const val MAX_CACHE_BYTES = 100L * 1024L * 1024L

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
