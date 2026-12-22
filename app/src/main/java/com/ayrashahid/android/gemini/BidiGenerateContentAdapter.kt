package com.ayrashahid.android.gemini

import android.util.Base64
import com.ayrashahid.android.domain.model.GeminiSessionEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.util.concurrent.TimeUnit
import kotlin.math.sqrt

/**
 * Genuine OkHttp WebSocket client implementing Gemini Live API BidiGenerateContent protocol.
 * Input audio: 16 kHz PCM16 mono (`audio/pcm;rate=16000`).
 * Output audio: 24 kHz PCM16 mono.
 */
class BidiGenerateContentAdapter(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var webSocket: WebSocket? = null
    private var activeSecret: String? = null

    private val _events = MutableSharedFlow<GeminiSessionEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<GeminiSessionEvent> = _events.asSharedFlow()

    @Volatile
    var isConnected: Boolean = false
        private set

    fun connect(
        apiKey: String?,
        ephemeralToken: String?,
        modelId: String,
        voiceName: String,
        systemInstruction: String,
        functionDeclarationsJson: JsonArray?,
        resumptionHandle: String?
    ) {
        disconnect("Restarting session")
        val endpoint = if (!ephemeralToken.isNullOrBlank()) {
            activeSecret = ephemeralToken
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1alpha.GenerativeService.BidiGenerateContentConstrained?access_token=$ephemeralToken"
        } else {
            val key = apiKey.orEmpty()
            activeSecret = key
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$key"
        }

        _events.tryEmit(GeminiSessionEvent.Connecting)
        val req = Request.Builder().url(endpoint).build()
        webSocket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                isConnected = true
                _events.tryEmit(GeminiSessionEvent.Connected)
                val setupPayload = buildSetupPayload(
                    modelId = modelId,
                    voiceName = voiceName,
                    systemInstruction = systemInstruction,
                    functionDeclarations = functionDeclarationsJson,
                    resumptionHandle = resumptionHandle
                )
                ws.send(setupPayload.toString())
            }

            override fun onMessage(ws: WebSocket, text: String) {
                handleServerJson(text)
            }

            override fun onMessage(ws: WebSocket, bytes: ByteString) {
                handleServerJson(bytes.utf8())
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                isConnected = false
                val msg = AuthenticationManager.redact(
                    "Live WebSocket error (${response?.code ?: "net"}): ${t.message ?: "connection failed"}",
                    activeSecret
                )
                _events.tryEmit(GeminiSessionEvent.Error(msg, recoverable = response?.code !in listOf(401, 403)))
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                isConnected = false
                _events.tryEmit(
                    GeminiSessionEvent.Closed(
                        AuthenticationManager.redact("Closed ($code): $reason", activeSecret)
                    )
                )
            }
        })
    }

    fun sendPcm16Audio(pcmBytes: ByteArray) {
        if (!isConnected || pcmBytes.isEmpty()) return
        val b64 = Base64.encodeToString(pcmBytes, Base64.NO_WRAP)
        val msg = buildJsonObject {
            put("realtimeInput", buildJsonObject {
                put("mediaChunks", buildJsonArray {
                    add(buildJsonObject {
                        put("mimeType", "audio/pcm;rate=16000")
                        put("data", b64)
                    })
                })
            })
        }
        webSocket?.send(msg.toString())
    }

    fun sendClientText(text: String) {
        if (!isConnected || text.isBlank()) return
        val msg = buildJsonObject {
            put("clientContent", buildJsonObject {
                put("turns", buildJsonArray {
                    add(buildJsonObject {
                        put("role", "user")
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", text) })
                        })
                    })
                })
                put("turnComplete", true)
            })
        }
        webSocket?.send(msg.toString())
    }

    fun sendToolResponse(callId: String, name: String, responseObj: JsonObject) {
        if (!isConnected) return
        val msg = buildJsonObject {
            put("toolResponse", buildJsonObject {
                put("functionResponses", buildJsonArray {
                    add(buildJsonObject {
                        put("id", callId)
                        put("name", name)
                        put("response", responseObj)
                    })
                })
            })
        }
        webSocket?.send(msg.toString())
    }

    fun disconnect(reason: String = "User disconnected") {
        isConnected = false
        webSocket?.close(1000, reason.take(60))
        webSocket = null
    }

    internal fun buildSetupPayload(
        modelId: String,
        voiceName: String,
        systemInstruction: String,
        functionDeclarations: JsonArray?,
        resumptionHandle: String?
    ): JsonObject = buildJsonObject {
        put("setup", buildJsonObject {
            put("model", if (modelId.startsWith("models/")) modelId else "models/$modelId")
            put("generationConfig", buildJsonObject {
                put("responseModalities", buildJsonArray { add(JsonPrimitive("AUDIO")) })
                put("speechConfig", buildJsonObject {
                    put("voiceConfig", buildJsonObject {
                        put("prebuiltVoiceConfig", buildJsonObject {
                            put("voiceName", voiceName)
                        })
                    })
                })
            })
            if (systemInstruction.isNotBlank()) {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", systemInstruction) })
                    })
                })
            }
            if (functionDeclarations != null && functionDeclarations.isNotEmpty()) {
                put("tools", buildJsonArray {
                    add(buildJsonObject {
                        put("functionDeclarations", functionDeclarations)
                    })
                })
            }
            put("inputAudioTranscription", JsonObject(emptyMap()))
            put("outputAudioTranscription", JsonObject(emptyMap()))
            if (!resumptionHandle.isNullOrBlank()) {
                put("sessionResumption", buildJsonObject {
                    put("handle", resumptionHandle)
                })
            } else {
                put("sessionResumption", JsonObject(emptyMap()))
            }
        })
    }

    private fun handleServerJson(raw: String) {
        runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            root["error"]?.let { err ->
                val msg = AuthenticationManager.redact(err.toString().take(300), activeSecret)
                _events.tryEmit(GeminiSessionEvent.Error(msg, recoverable = false))
                return
            }

            if (root.containsKey("setupComplete")) {
                _events.tryEmit(GeminiSessionEvent.SetupComplete)
            }

            root["sessionResumptionUpdate"]?.jsonObject?.let { upd ->
                val handle = upd["newHandle"]?.jsonPrimitive?.content
                val resumable = upd["resumable"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: true
                if (!handle.isNullOrBlank() && resumable) {
                    _events.tryEmit(GeminiSessionEvent.ResumptionToken(handle))
                }
            }

            root["goAway"]?.jsonObject?.let { ga ->
                _events.tryEmit(GeminiSessionEvent.GoAway(ga["timeLeft"]?.jsonPrimitive?.content.orEmpty()))
            }

            root["toolCallCancellation"]?.jsonObject?.let { cancelObj ->
                val ids = cancelObj["ids"]?.jsonArray?.mapNotNull { it.jsonPrimitive.content }.orEmpty()
                _events.tryEmit(GeminiSessionEvent.ToolCallCancelled(ids))
            }

            root["toolCall"]?.jsonObject?.let { tc ->
                val calls = tc["functionCalls"]?.jsonArray.orEmpty()
                for (c in calls) {
                    val obj = c.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.content.orEmpty()
                    val name = obj["name"]?.jsonPrimitive?.content.orEmpty()
                    val args = obj["args"]?.toString() ?: "{}"
                    if (name.isNotBlank()) {
                        _events.tryEmit(GeminiSessionEvent.ToolCallRequested(id, name, args))
                    }
                }
            }

            root["serverContent"]?.jsonObject?.let { sc ->
                if (sc["interrupted"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() == true) {
                    _events.tryEmit(GeminiSessionEvent.Interrupted)
                }

                sc["inputTranscription"]?.jsonObject?.get("text")?.jsonPrimitive?.content?.let { txt ->
                    if (txt.isNotBlank()) _events.tryEmit(GeminiSessionEvent.TextDelta(txt, isUserTranscript = true))
                }

                sc["outputTranscription"]?.jsonObject?.get("text")?.jsonPrimitive?.content?.let { txt ->
                    if (txt.isNotBlank()) _events.tryEmit(GeminiSessionEvent.TextDelta(txt, isUserTranscript = false))
                }

                val parts = sc["modelTurn"]?.jsonObject?.get("parts")?.jsonArray.orEmpty()
                for (p in parts) {
                    val partObj = p.jsonObject
                    partObj["text"]?.jsonPrimitive?.content?.let { txt ->
                        if (txt.isNotBlank()) _events.tryEmit(GeminiSessionEvent.TextDelta(txt, isUserTranscript = false))
                    }
                    partObj["inlineData"]?.jsonObject?.let { inline ->
                        val mime = inline["mimeType"]?.jsonPrimitive?.content.orEmpty()
                        val data = inline["data"]?.jsonPrimitive?.content.orEmpty()
                        if (mime.startsWith("audio/pcm") && data.isNotBlank()) {
                            val bytes = Base64.decode(data, Base64.DEFAULT)
                            _events.tryEmit(GeminiSessionEvent.AudioChunk(bytes, computeRmsPcm16(bytes)))
                        }
                    }
                }

                if (sc["turnComplete"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() == true) {
                    _events.tryEmit(GeminiSessionEvent.TurnComplete)
                }
            }
        }.onFailure { exc ->
            _events.tryEmit(
                GeminiSessionEvent.Error(
                    "Failed parsing Live server event: ${exc.message}",
                    recoverable = true
                )
            )
        }
    }

    companion object {
        fun computeRmsPcm16(bytes: ByteArray): Float {
            if (bytes.size < 2) return 0f
            val sampleCount = bytes.size / 2
            var sumSq = 0.0
            var i = 0
            while (i + 1 < bytes.size) {
                val lo = bytes[i].toInt() and 0xFF
                val hi = bytes[i + 1].toInt()
                val sample = ((hi shl 8) or lo).toShort().toDouble()
                sumSq += sample * sample
                i += 2
            }
            val rms = sqrt(sumSq / sampleCount) / 32768.0
            return (rms * 3.8).toFloat().coerceIn(0f, 1f)
        }
    }
}
