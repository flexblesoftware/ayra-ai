package com.ayrashahid.android.gemini

import com.ayrashahid.android.core.security.KeystoreCryptoManager
import com.ayrashahid.android.data.preferences.AyraPreferences
import kotlinx.coroutines.flow.first

/**
 * Manages user-supplied Gemini API key encrypted via Android Keystore (AES-256-GCM).
 * Never logs or exposes plaintext keys. Supports optional ephemeral access tokens for Live API.
 */
class AuthenticationManager(
    private val preferences: AyraPreferences,
    private val crypto: KeystoreCryptoManager
) {
    @Volatile
    private var cachedEphemeralToken: String? = null

    suspend fun saveApiKey(rawKey: String): Result<Unit> = runCatching {
        val trimmed = rawKey.trim()
        require(trimmed.length >= 16) { "API key appears too short. Paste a valid Gemini API key." }
        val encrypted = crypto.encrypt(trimmed)
        require(encrypted.isNotBlank()) { "Keystore encryption returned empty ciphertext." }
        preferences.saveEncryptedApiKey(encrypted)
    }

    suspend fun getApiKey(): String? {
        val settings = preferences.settingsFlow.first()
        if (settings.encryptedApiKey.isBlank()) return null
        return crypto.decrypt(settings.encryptedApiKey)
    }

    suspend fun hasApiKey(): Boolean = !getApiKey().isNullOrBlank()

    suspend fun deleteApiKey() {
        cachedEphemeralToken = null
        preferences.clearApiKey()
        crypto.deleteKey()
    }

    fun setEphemeralToken(token: String?) {
        cachedEphemeralToken = token?.trim()?.takeIf { it.isNotBlank() }
    }

    fun getEphemeralToken(): String? = cachedEphemeralToken

    fun buildMaskedPreview(key: String?): String {
        if (key.isNullOrBlank()) return "Not configured"
        if (key.length <= 10) return "••••••••"
        return "${key.take(6)}••••••••${key.takeLast(4)}"
    }

    companion object {
        fun redact(text: String, secret: String? = null): String {
            var out = text.replace(Regex("AIza[0-9A-Za-z_\\-]{16,}"), "[REDACTED_KEY]")
            out = out.replace(Regex("key=[^&\\s]+"), "key=[REDACTED]")
            out = out.replace(Regex("access_token=[^&\\s]+"), "access_token=[REDACTED]")
            if (!secret.isNullOrBlank()) {
                out = out.replace(secret, "[REDACTED_KEY]")
            }
            return out
        }

        const val SECURITY_DISCLOSURE =
            "Your API key is encrypted on-device with Android Keystore (AES-256-GCM). " +
                "Note: Client-side encrypted storage protects against casual disk inspection, " +
                "but no secret embedded or stored on a user device is completely immune against " +
                "root access or runtime instrumentation."
    }
}
