package com.example.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Secure local-only store for each user's personal Gemini API key.
 * Encrypts the key with an Android Keystore AES-256-GCM key and stores ciphertext
 * in a dedicated SharedPreferences file excluded from Android Auto Backup and JSON export.
 */
class GeminiKeyStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _hasKeyFlow = MutableStateFlow(readStoredKey().isNotBlank())
    val hasKeyFlow: StateFlow<Boolean> = _hasKeyFlow.asStateFlow()

    fun getApiKey(): String = readStoredKey()

    fun hasApiKey(): Boolean = readStoredKey().isNotBlank()

    fun getMaskedHint(): String {
        val key = readStoredKey()
        if (key.isBlank()) return ""
        return if (key.length <= 8) {
            "••••••••"
        } else {
            "••••••${key.takeLast(4)}"
        }
    }

    fun saveApiKey(rawKey: String): Boolean {
        val clean = rawKey.trim()
        if (clean.isEmpty()) {
            clearApiKey()
            return false
        }
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .commit()
        _hasKeyFlow.value = true
        return true
    }

    fun clearApiKey() {
        prefs.edit()
            .remove(KEY_IV)
            .remove(KEY_CIPHERTEXT)
            .commit()
        _hasKeyFlow.value = false
    }

    private fun readStoredKey(): String {
        val ivB64 = prefs.getString(KEY_IV, null) ?: return ""
        val cipherB64 = prefs.getString(KEY_CIPHERTEXT, null) ?: return ""
        return runCatching {
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val ciphertext = Base64.decode(cipherB64, Base64.NO_WRAP)
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8).trim()
        }.getOrElse {
            // Keystore key was invalidated (e.g. restored onto another device); clear stale ciphertext
            prefs.edit().remove(KEY_IV).remove(KEY_CIPHERTEXT).commit()
            ""
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        const val PREFS_NAME = "meeqat_secure_ai_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "meeqat_gemini_api_key_v1"
        private const val KEY_IV = "key_iv"
        private const val KEY_CIPHERTEXT = "key_ct"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        @Volatile
        private var instance: GeminiKeyStore? = null

        fun getInstance(context: Context): GeminiKeyStore {
            return instance ?: synchronized(this) {
                instance ?: GeminiKeyStore(context.applicationContext).also { instance = it }
            }
        }
    }
}
