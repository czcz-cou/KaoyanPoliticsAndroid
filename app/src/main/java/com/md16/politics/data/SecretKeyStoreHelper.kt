package com.md16.politics.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SecretKeyStore {
    fun loadApiKey(): String
    fun saveApiKey(value: String)
}

/**
 * Hardware/AndroidKeyStore AES-256-GCM encrypted store for sensitive credentials (TTS API key).
 * Backing SharedPreferences (`kaoyan_secure_secrets_v1`) is explicitly excluded from Android Auto Backup.
 */
class AndroidSecretKeyStore(context: Context) : SecretKeyStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadApiKey(): String {
        val raw = prefs.getString(KEY_CUSTOM_TTS_API_KEY, null)?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        if (raw.startsWith(PREFIX_PLAIN)) {
            return raw.removePrefix(PREFIX_PLAIN)
        }
        return try {
            val parts = raw.split(":")
            if (parts.size != 2) return ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (e: Exception) {
            runCatching { Log.e(TAG, "Failed to decrypt TTS API key", e) }
            ""
        }
    }

    override fun saveApiKey(value: String) {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            prefs.edit().remove(KEY_CUSTOM_TTS_API_KEY).apply()
            return
        }
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val encB64 = Base64.encodeToString(cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            prefs.edit().putString(KEY_CUSTOM_TTS_API_KEY, "$ivB64:$encB64").apply()
        } catch (e: Exception) {
            runCatching { Log.e(TAG, "KeyStore encryption unavailable; storing in backup-excluded private prefs", e) }
            prefs.edit().putString(KEY_CUSTOM_TTS_API_KEY, "$PREFIX_PLAIN$trimmed").apply()
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val TAG = "AndroidSecretKeyStore"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "kaoyan_politics_tts_aes_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFS_NAME = "kaoyan_secure_secrets_v1"
        private const val KEY_CUSTOM_TTS_API_KEY = "custom_tts_api_key_enc"
        private const val PREFIX_PLAIN = "plain:"
    }
}

class InMemorySecretKeyStore(initial: String = "") : SecretKeyStore {
    private var apiKey: String = initial
    override fun loadApiKey(): String = apiKey
    override fun saveApiKey(value: String) {
        apiKey = value.trim()
    }
}
