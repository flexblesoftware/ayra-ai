package com.ayrashahid.android.gemini

import com.ayrashahid.android.domain.model.GeminiModelInfo
import com.ayrashahid.android.domain.model.GeminiProtocol
import com.ayrashahid.android.domain.model.ModelVerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class DiscoveryResult(
    val ok: Boolean,
    val httpCode: Int,
    val latencyMs: Long,
    val discoveredModels: List<GeminiModelInfo>,
    val diagnosticMessage: String
)

/**
 * Queries the real Google Gemini REST endpoint (/v1beta/models) to verify which models
 * exist for the user's API key and which generation methods each supports.
 */
class ModelCapabilityDetector(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun discoverAndVerify(
        apiKey: String,
        requestedIds: List<String>
    ): DiscoveryResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val url = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100"
        val req = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .get()
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val safeMsg = AuthenticationManager.redact(
                        "HTTP ${resp.code}: ${body.take(260)}",
                        apiKey
                    )
                    return@withContext DiscoveryResult(
                        ok = false,
                        httpCode = resp.code,
                        latencyMs = elapsed,
                        discoveredModels = emptyList(),
                        diagnosticMessage = safeMsg
                    )
                }

                val root = json.parseToJsonElement(body).jsonObject
                val arr = root["models"]?.jsonArray.orEmpty()
                val liveMap = mutableMapOf<String, GeminiModelInfo>()

                for (elem in arr) {
                    val obj = elem.jsonObject
                    val rawName = obj["name"]?.jsonPrimitive?.content.orEmpty()
                    val cleanId = rawName.removePrefix("models/")
                    if (cleanId.isBlank()) continue
                    val displayName = obj["displayName"]?.jsonPrimitive?.content ?: cleanId
                    val description = obj["description"]?.jsonPrimitive?.content ?: ""
                    val methods = obj["supportedGenerationMethods"]?.jsonArray
                        ?.mapNotNull { it.jsonPrimitive.content }
                        .orEmpty()

                    val supportsBidi = methods.any { it.equals("bidiGenerateContent", ignoreCase = true) }
                    val supportsRest = methods.any { it.equals("generateContent", ignoreCase = true) }
                    if (!supportsBidi && !supportsRest) continue

                    val protocol = when {
                        supportsBidi -> GeminiProtocol.BIDI_GENERATE_CONTENT
                        supportsRest -> GeminiProtocol.LIVE_INTERACTIONS_REST
                        else -> GeminiProtocol.UNKNOWN
                    }
                    val status = when {
                        supportsBidi -> ModelVerificationStatus.VERIFIED_BIDI
                        supportsRest -> ModelVerificationStatus.VERIFIED_REST
                        else -> ModelVerificationStatus.UNSUPPORTED
                    }
                    val endpoint = if (supportsBidi) {
                        "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
                    } else {
                        "https://generativelanguage.googleapis.com/v1beta/models/$cleanId:generateContent"
                    }

                    liveMap[cleanId] = GeminiModelInfo(
                        id = cleanId,
                        displayName = displayName,
                        description = description.ifBlank { "Verified via /v1beta/models discovery." },
                        isRequestedIdentifier = cleanId in requestedIds,
                        protocol = protocol.name,
                        status = status.name,
                        supportsAudioInput = supportsBidi,
                        supportsAudioOutput = supportsBidi,
                        supportedMethods = methods,
                        diagnosticMessage = "Verified live (${elapsed}ms). Methods: ${methods.joinToString(", ")}",
                        latencyMs = elapsed,
                        endpoint = endpoint
                    )
                }

                // Explicitly report requested identifiers that were NOT returned by the API
                val finalList = mutableListOf<GeminiModelInfo>()
                for (reqId in requestedIds) {
                    val found = liveMap.remove(reqId)
                    if (found != null) {
                        finalList.add(found)
                    } else {
                        finalList.add(
                            GeminiModelInfo(
                                id = reqId,
                                displayName = "$reqId (Not Found)",
                                description = "Requested identifier was not returned by /v1beta/models for this API key/region.",
                                isRequestedIdentifier = true,
                                protocol = GeminiProtocol.UNKNOWN.name,
                                status = ModelVerificationStatus.UNSUPPORTED.name,
                                diagnosticMessage = "Not available under current API key/endpoint (${elapsed}ms). Check official Gemini docs or pick a verified model below.",
                                latencyMs = elapsed
                            )
                        )
                    }
                }

                // Add discovered BidiGenerateContent models first, then REST models
                finalList.addAll(
                    liveMap.values.sortedWith(
                        compareByDescending<GeminiModelInfo> { it.protocol == GeminiProtocol.BIDI_GENERATE_CONTENT.name }
                            .thenBy { it.id }
                    )
                )

                DiscoveryResult(
                    ok = true,
                    httpCode = resp.code,
                    latencyMs = elapsed,
                    discoveredModels = finalList,
                    diagnosticMessage = "Discovered ${finalList.count { it.status.startsWith("VERIFIED") }} verified model(s) in ${elapsed}ms."
                )
            }
        }.getOrElse { exc ->
            val elapsed = System.currentTimeMillis() - start
            DiscoveryResult(
                ok = false,
                httpCode = 0,
                latencyMs = elapsed,
                discoveredModels = emptyList(),
                diagnosticMessage = AuthenticationManager.redact(exc.message ?: "Network error contacting Gemini API.", apiKey)
            )
        }
    }
}
