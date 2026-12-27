package com.example.data.atlas

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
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
 * Hardware-backed Android Keystore (AES-256-GCM) store for the user's Gemini API key
 * and non-secret ATLAS AI preferences.
 *
 * The backing preferences file is explicitly excluded from Android cloud backup
 * and device-to-device transfers in backup_rules.xml / data_extraction_rules.xml.
 */
class AtlasKeyStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _configFlow = MutableStateFlow(readConfigSnapshot())
    val configFlow: StateFlow<AtlasConfigSnapshot> = _configFlow.asStateFlow()

    @Synchronized
    fun getApiKey(): String? {
        val encodedCipher = prefs.getString(KEY_API_KEY_CIPHER, null) ?: return null
        val encodedIv = prefs.getString(KEY_API_KEY_IV, null) ?: return null
        return runCatching {
            val cipherBytes = Base64.decode(encodedCipher, Base64.NO_WRAP)
            val ivBytes = Base64.decode(encodedIv, Base64.NO_WRAP)
            val secretKey = getOrCreateSecretKey() ?: return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, ivBytes))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
                .trim()
                .takeIf { it.isNotEmpty() }
        }.onFailure {
            // If keystore entry was invalidated (e.g., lockscreen reset), wipe unreadable ciphertext cleanly.
            clearEncryptedKeyFields()
            _configFlow.value = readConfigSnapshot()
        }.getOrNull()
    }

    @Synchronized
    fun saveApiKey(rawKey: String): Boolean {
        val cleaned = rawKey.trim()
        if (!isValidKeyFormat(cleaned)) return false
        val saved = runCatching {
            val secretKey = getOrCreateSecretKey() ?: return false
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val encrypted = cipher.doFinal(cleaned.toByteArray(StandardCharsets.UTF_8))
            val iv = cipher.iv
            val preview = buildMaskedPreview(cleaned)
            prefs.edit()
                .putString(KEY_API_KEY_CIPHER, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_API_KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_MASKED_PREVIEW, preview)
                .putString(KEY_CONNECTION_STATE, AtlasConnectionState.CONFIGURED.name)
                .apply()
            true
        }.getOrDefault(false)

        if (saved) {
            _configFlow.value = readConfigSnapshot()
        }
        return saved
    }

    @Synchronized
    fun clearApiKey() {
        clearEncryptedKeyFields()
        _configFlow.value = readConfigSnapshot()
    }

    @Synchronized
    fun setConnectionState(state: AtlasConnectionState) {
        val effective = if (!prefs.contains(KEY_API_KEY_CIPHER)) {
            AtlasConnectionState.UNCONFIGURED
        } else {
            state
        }
        prefs.edit()
            .putString(KEY_CONNECTION_STATE, effective.name)
            .apply()
        _configFlow.value = readConfigSnapshot()
    }

    @Synchronized
    fun setSelectedModel(model: AtlasModelOption) {
        prefs.edit()
            .putString(KEY_SELECTED_MODEL, model.name)
            .apply()
        _configFlow.value = readConfigSnapshot()
    }

    @Synchronized
    fun setIncludeDeviceContext(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_INCLUDE_DEVICE_CONTEXT, enabled)
            .apply()
        _configFlow.value = readConfigSnapshot()
    }

    @Synchronized
    fun setIncludeAccessStatus(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_INCLUDE_ACCESS_STATUS, enabled)
            .apply()
        _configFlow.value = readConfigSnapshot()
    }

    private fun clearEncryptedKeyFields() {
        prefs.edit()
            .remove(KEY_API_KEY_CIPHER)
            .remove(KEY_API_KEY_IV)
            .remove(KEY_MASKED_PREVIEW)
            .putString(KEY_CONNECTION_STATE, AtlasConnectionState.UNCONFIGURED.name)
            .apply()
    }

    private fun readConfigSnapshot(): AtlasConfigSnapshot {
        val hasKey = !prefs.getString(KEY_API_KEY_CIPHER, null).isNullOrBlank() &&
            !prefs.getString(KEY_API_KEY_IV, null).isNullOrBlank()
        val preview = if (hasKey) {
            prefs.getString(KEY_MASKED_PREVIEW, "••••••").orEmpty()
        } else {
            ""
        }
        val rawStoredModel = prefs.getString(KEY_SELECTED_MODEL, null)
        val model = AtlasModelOption.fromStorage(rawStoredModel)
        if (rawStoredModel != null && (rawStoredModel.contains("2_5") || rawStoredModel.contains("2.5"))) {
            prefs.edit().putString(KEY_SELECTED_MODEL, model.name).apply()
        }
        val rawState = prefs.getString(KEY_CONNECTION_STATE, null)
        val connectionState = if (!hasKey) {
            AtlasConnectionState.UNCONFIGURED
        } else {
            runCatching { AtlasConnectionState.valueOf(rawState ?: "") }
                .getOrDefault(AtlasConnectionState.CONFIGURED)
        }
        return AtlasConfigSnapshot(
            hasApiKey = hasKey,
            maskedKeyPreview = preview,
            selectedModel = model,
            includeDeviceContext = prefs.getBoolean(KEY_INCLUDE_DEVICE_CONTEXT, true),
            includeAccessStatus = prefs.getBoolean(KEY_INCLUDE_ACCESS_STATUS, true),
            connectionState = connectionState
        )
    }

    private fun getOrCreateSecretKey(): SecretKey? = runCatching {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEYSTORE_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            return existing.secretKey
        }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        keyGenerator.generateKey()
    }.getOrNull()

    companion object {
        const val PREFS_NAME = "atlas_secure_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "bonnet_atlas_api_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128

        private const val KEY_API_KEY_CIPHER = "gemini_key_cipher"
        private const val KEY_API_KEY_IV = "gemini_key_iv"
        private const val KEY_MASKED_PREVIEW = "gemini_key_preview"
        private const val KEY_SELECTED_MODEL = "atlas_model"
        private const val KEY_INCLUDE_DEVICE_CONTEXT = "atlas_include_device_context"
        private const val KEY_INCLUDE_ACCESS_STATUS = "atlas_include_access_status"
        private const val KEY_CONNECTION_STATE = "atlas_connection_state"

        fun isValidKeyFormat(rawKey: String): Boolean {
            val trimmed = rawKey.trim()
            if (trimmed.length !in 16..256) return false
            if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return false
            return true
        }

        fun buildMaskedPreview(rawKey: String): String {
            val trimmed = rawKey.trim()
            return if (trimmed.length <= 8) {
                "••••"
            } else {
                "${trimmed.take(4)}••••${trimmed.takeLast(4)}"
            }
        }
    }
}
