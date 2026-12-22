package com.ayrashahid.android.gemini

import android.content.Context
import com.ayrashahid.android.core.security.KeystoreCryptoManager
import com.ayrashahid.android.data.preferences.AyraPreferences

/**
 * Facade unifying all Gemini Live API subsystems.
 */
class GeminiProvider(
    context: Context,
    preferences: AyraPreferences,
    crypto: KeystoreCryptoManager
) {
    val registry = ModelRegistry()
    val authManager = AuthenticationManager(preferences, crypto)
    val capabilityDetector = ModelCapabilityDetector()
    val bidiAdapter = BidiGenerateContentAdapter()
    val restAdapter = LiveInteractionsAdapter()
    val audioStreamManager = AudioStreamManager(context)
    val connectionManager = ConnectionManager(context)
    val sessionManager = SessionManager(bidiAdapter, restAdapter, authManager, registry, connectionManager)
    val healthChecker = ModelHealthChecker(authManager, capabilityDetector, registry)
}
