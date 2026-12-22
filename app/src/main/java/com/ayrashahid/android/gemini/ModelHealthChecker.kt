package com.ayrashahid.android.gemini

import com.ayrashahid.android.domain.model.GeminiModelInfo
import com.ayrashahid.android.domain.model.ModelVerificationStatus

data class HealthCheckReport(
    val ok: Boolean,
    val summary: String,
    val latencyMs: Long,
    val verifiedCount: Int,
    val bidiCount: Int
)

class ModelHealthChecker(
    private val authManager: AuthenticationManager,
    private val detector: ModelCapabilityDetector,
    private val registry: ModelRegistry
) {
    private val requestedIds = listOf(
        "gemini-3.8-live",
        "gemini-4-live",
        "gemini-live-1",
        "gemini-live-duplex-1"
    )

    suspend fun verifyKeyAndModels(): HealthCheckReport {
        val key = authManager.getApiKey()
        if (key.isNullOrBlank()) {
            return HealthCheckReport(false, "No API key saved. Enter and save your key first.", 0L, 0, 0)
        }
        val res = detector.discoverAndVerify(key, requestedIds)
        if (!res.ok) {
            val status = if (res.httpCode in listOf(401, 403)) {
                ModelVerificationStatus.AUTH_ERROR.name
            } else {
                ModelVerificationStatus.ERROR.name
            }
            registry.updateModels(
                registry.models.value.map {
                    if (it.isRequestedIdentifier) {
                        it.copy(status = status, diagnosticMessage = res.diagnosticMessage, latencyMs = res.latencyMs)
                    } else it
                }
            )
            return HealthCheckReport(false, res.diagnosticMessage, res.latencyMs, 0, 0)
        }

        registry.updateModels(res.discoveredModels)
        val verified = res.discoveredModels.count {
            it.status == ModelVerificationStatus.VERIFIED_BIDI.name ||
                it.status == ModelVerificationStatus.VERIFIED_REST.name
        }
        val bidi = res.discoveredModels.count { it.status == ModelVerificationStatus.VERIFIED_BIDI.name }
        return HealthCheckReport(true, res.diagnosticMessage, res.latencyMs, verified, bidi)
    }

    suspend fun testSingleModel(modelId: String): GeminiModelInfo? {
        verifyKeyAndModels()
        return registry.getModel(modelId)
    }
}
