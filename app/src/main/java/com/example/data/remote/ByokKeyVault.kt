package com.example.data.remote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.model.ByokProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * On-device encrypted storage for user-supplied BYOK LLM API keys using Android Keystore AES/GCM.
 * Keys never leave the device except when sent over HTTPS to the chosen LLM provider endpoint.
 * They are never synced to Firestore, exported in JSON/CSV backups, or written to logs.
 */
class ByokKeyVault(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val memoryFallback = LinkedHashMap<String, String>()

    private val _configuredProviders = MutableStateFlow(readConfiguredProviders())
    val configuredProviders: StateFlow<Set<ByokProvider>> = _configuredProviders.asStateFlow()

    fun saveKey(provider: ByokProvider, rawKey: String): Result<Unit> {
        if (!provider.requiresKey) return Result.success(Unit)
        val trimmed = rawKey.trim()
        if (trimmed.isBlank()) {
            deleteKey(provider)
            return Result.success(Unit)
        }
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(trimmed.toByteArray(StandardCharsets.UTF_8))
            prefs.edit()
                .putString(cipherKey(provider), Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .putString(ivKey(provider), Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply()
            memoryFallback.remove(provider.name)
            _configuredProviders.value = readConfiguredProviders()
        }.recoverCatching {
            // In JVM unit tests / environments where AndroidKeyStore is unavailable,
            // keep only in volatile process memory (never persist plaintext to disk).
            memoryFallback[provider.name] = trimmed
            _configuredProviders.value = readConfiguredProviders()
        }
    }

    fun getKey(provider: ByokProvider): String? {
        if (!provider.requiresKey) return null
        memoryFallback[provider.name]?.let { return it }
        val encB64 = prefs.getString(cipherKey(provider), null) ?: return null
        val ivB64 = prefs.getString(ivKey(provider), null) ?: return null
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val decrypted = cipher.doFinal(Base64.decode(encB64, Base64.NO_WRAP))
            String(decrypted, StandardCharsets.UTF_8).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun hasKey(provider: ByokProvider): Boolean {
        if (!provider.requiresKey) return false
        return memoryFallback.containsKey(provider.name) ||
            (!prefs.getString(cipherKey(provider), null).isNullOrBlank() &&
                !prefs.getString(ivKey(provider), null).isNullOrBlank())
    }

    fun deleteKey(provider: ByokProvider) {
        memoryFallback.remove(provider.name)
        prefs.edit()
            .remove(cipherKey(provider))
            .remove(ivKey(provider))
            .apply()
        _configuredProviders.value = readConfiguredProviders()
    }

    private fun readConfiguredProviders(): Set<ByokProvider> =
        ByokProvider.entries
            .filter { it.requiresKey && hasKey(it) }
            .toSet()

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun cipherKey(provider: ByokProvider) = "enc_${provider.name}"
    private fun ivKey(provider: ByokProvider) = "iv_${provider.name}"

    companion object {
        private const val PREFS_NAME = "monolog_byok_vault"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "monolog_byok_aes_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}
