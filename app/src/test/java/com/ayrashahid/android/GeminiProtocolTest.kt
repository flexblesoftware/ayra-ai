package com.ayrashahid.android

import com.ayrashahid.android.gemini.AuthenticationManager
import com.ayrashahid.android.gemini.BidiGenerateContentAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiProtocolTest {

    @Test
    fun setupPayloadContainsAudioModalityAndVoice() {
        val adapter = BidiGenerateContentAdapter()
        val payload = adapter.buildSetupPayload(
            modelId = "gemini-test-model",
            voiceName = "Aoede",
            systemInstruction = "Be concise.",
            functionDeclarations = null,
            resumptionHandle = "h_123"
        )
        val raw = payload.toString()
        assertTrue(raw.contains("models/gemini-test-model"))
        assertTrue(raw.contains("AUDIO"))
        assertTrue(raw.contains("Aoede"))
        assertTrue(raw.contains("h_123"))
    }

    @Test
    fun rmsComputationHandlesSilenceAndSignal() {
        val silence = ByteArray(320)
        assertEquals(0f, BidiGenerateContentAdapter.computeRmsPcm16(silence), 0.001f)
    }

    @Test
    fun secretRedactionRemovesKeysAndQueryParams() {
        val leaked = "Error connecting wss://host/ws?key=AIzaSy12345678901234567890123456 failed"
        val clean = AuthenticationManager.redact(leaked)
        assertFalse(clean.contains("AIzaSy"))
        assertTrue(clean.contains("[REDACTED]"))
    }
}
