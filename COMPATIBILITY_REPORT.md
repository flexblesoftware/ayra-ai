# AYRA AI — Technical Compatibility Report

## 1. Embedded Python Runtime (Chaquopy)
| Component | Configured Version | Status & Rationale |
|---|---|---|
| Chaquopy Gradle Plugin | `16.0.0` | Selected for AGP 8.x support and Python 3.11 bundling |
| Android Gradle Plugin | `8.7.2` | Paired with Gradle `8.9` and JDK `17` |
| Kotlin / KSP / Compose | `2.0.21` / `2.0.21-1.0.28` / BOM `2024.10.01` | Standard Compose compiler plugin with KSP1 |
| Embedded Python | `3.11` | Pure Python stdlib only (zero compiled pip wheels) |
| Target ABIs | `arm64-v8a`, `armeabi-v7a`, `x86_64` | Covers modern/older phones and CI/emulator images |
| Min / Compile / Target SDK | `26` / `35` / `35` | Compatible with foreground mic service + AudioFocusRequest |

> **Verification note:** Live web verification was not executed when generating this archive. Confirm the latest Chaquopy/AGP release notes in the first GitHub Actions build log (`gradle assembleDebug`) and bump versions only if upstream Maven artifacts change.

## 2. Requested Gemini Live Model IDs
Per strict honesty requirements, **none** of the four requested identifiers are pre-marked as verified:

| Requested Model ID | Initial Registry Status | Verification Path |
|---|---|---|
| `gemini-3.8-live` | `UNVERIFIED` | Live query via `GET /v1beta/models` using user API key |
| `gemini-4-live` | `UNVERIFIED` | Live query via `GET /v1beta/models` using user API key |
| `gemini-live-1` | `UNVERIFIED` | Live query via `GET /v1beta/models` using user API key |
| `gemini-live-duplex-1` | `UNVERIFIED` | Live query via `GET /v1beta/models` using user API key |

When the user saves a Gemini API key and taps **Verify Models Live** (in *Model & Voice Manager*) or **Test Real API Connection**, `ModelCapabilityDetector`:
1. Calls `https://generativelanguage.googleapis.com/v1beta/models?pageSize=100` with `x-goog-api-key`.
2. Checks `supportedGenerationMethods` for `bidiGenerateContent` (routes to `BidiGenerateContentAdapter` WebSocket) vs `generateContent` (routes to `LiveInteractionsAdapter` REST).
3. Marks any missing requested identifier clearly as `UNSUPPORTED` without silently swapping it behind the scenes.

## 3. Gemini Live API Protocols Implemented
- **WebSocket (`BidiGenerateContentAdapter`)**: `wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent` (and `v1alpha` `BidiGenerateContentConstrained?access_token=` when an ephemeral token is provided).
  - Input PCM: 16 kHz mono 16-bit (`audio/pcm;rate=16000`).
  - Output PCM: 24 kHz mono 16-bit.
  - Handles `setup`, `setupComplete`, `realtimeInput.mediaChunks`, `clientContent`, `inputAudioTranscription`, `outputAudioTranscription`, `toolCall`, `toolCallCancellation`, `toolResponse`, `sessionResumptionUpdate`, `interrupted`, `goAway`.
- **REST (`LiveInteractionsAdapter`)**: `POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` for models that do not advertise `bidiGenerateContent`.

## 4. Voices
Gemini prebuilt voice names (`Aoede`, `Kore`, `Leda`, `Zephyr`, `Callirrhoe`, `Autonoe`, `Despina`, `Erinome`) are exposed with `genderVerified = false`. AYRA does not claim a voice is female based solely on its name; users should preview audio directly and consult official Gemini Live voice docs.
