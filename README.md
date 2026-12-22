# AYRA AI — Female AI Personal Assistant for Android

**Package:** `com.ayrashahid.android`  
**License:** MIT  
**Stack:** Kotlin · Jetpack Compose · Material 3 · Chaquopy (Embedded Python 3.11) · Room · DataStore · Android Keystore · OkHttp (Gemini Live API)

AYRA AI is a local-first Android personal assistant pairing a native Kotlin Jetpack Compose interface with a **mandatory embedded Python AI Brain** running directly on the device, connected to Google's **Gemini Live API** (`BidiGenerateContent` WebSocket + REST fallback).

## Key Features
- **Embedded Python AI Brain (`ayra/`):** Intent detection (English, Hindi, Hinglish), multi-step task planning, skill discovery & routing, safety gating, execution retry/recovery, honest result validation, hybrid offline memory retrieval (TF cosine + Jaccard + recency + importance), and persona instruction compilation.
- **Native Kotlin + Jetpack Compose UI:** Splash screen, 4-page Onboarding, Home Dashboard with an audio-reactive Canvas **AI Orb** bound directly to live microphone/speaker RMS amplitude, streaming Chat screen, Settings, API Key Config, Model & Voice Manager, Female Persona Studio, Memory Centre, Skills Centre, and Privacy screen.
- **Gemini Live API Integration:**
  - Real `BidiGenerateContent` WebSocket client (`16 kHz` PCM16 mic input / `24 kHz` PCM16 speaker output, `AcousticEchoCanceler`, `AudioFocus`, interruption/barge-in, `sessionResumptionUpdate`, `toolCall` routing).
  - Separate `LiveInteractionsAdapter` REST adapter for models supporting `generateContent` rather than `bidiGenerateContent`.
  - Dynamic `/v1beta/models` verification — all four requested model IDs (`gemini-3.8-live`, `gemini-4-live`, `gemini-live-1`, `gemini-live-duplex-1`) start as **UNVERIFIED** until tested live with your API key.
- **Female-Only Persona Studio:** 8 built-in female personas (including Professional, Friendly, Caring, Girlfriend, Funny & Playful, Strict & Confident, Sophisticated, Custom) plus create/edit/duplicate/delete custom personas. Feminine Hindi/Hinglish phrasing is enforced in Python's `ContextManager`.
- **100% Offline Long-Term Memory:** Stored locally in Room (`ayra_local_memory.db`) with `allowBackup=false`, automatic extraction with secret filtering, manual CRUD, category filtering, and search.
- **Skills & Android Automation:** Open installed apps, set alarms, create calendar reminders, open system settings, inspect battery/RAM/OS diagnostics, read notifications (permission-gated), launch URL/dial/email intents, safe AST calculator, and clock/date utility. Medium/high-risk actions require explicit user confirmation.
- **Security:** User-provided Gemini API keys are encrypted via Android Keystore (`AES/GCM/NoPadding`), redacted from error strings, and never hardcoded or committed. See [PRIVACY.md](PRIVACY.md) for the client-side storage caveat.

## Building via GitHub Actions (No PC Required)
1. Push this repository to a **public GitHub repo** (e.g., `ayra-ai`).
2. `.github/workflows/build.yml` runs automatically on push to `main`, PRs, tags (`v*`), or manual dispatch:
   - Installs Python `3.11` and runs `python3 -m unittest tests/python/test_ayra_brain.py -v`
   - Installs JDK `17`, Android SDK Platform `35`, and Gradle `8.9`
   - Runs `gradle testDebugUnitTest`
   - Builds `gradle assembleDebug` (bundling the embedded Python runtime via Chaquopy)
   - Verifies `app/build/outputs/apk/debug/app-debug.apk` exists and uploads it as artifact **`AYRA-debug-apk`**
   - Optionally builds a signed release APK when `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` secrets are configured.

## Testing Status
- **Python AI Brain (`tests/python/test_ayra_brain.py`):** 12 unit tests executed and passing (imports, health check, female-only invariant, time/date, safe AST calculator, alarm confirmation gate, multi-step planning, injection safety gate, memory extraction & secret redaction, retrieval ranking, skill toggle, native honesty validator, Hinglish feminine prompt rule).
- **Android Unit Tests (`app/src/test/...`):** `ModelRegistryTest`, `PersonaConstraintTest`, `BridgeContractsTest`, `GeminiProtocolTest` (executed inside GitHub Actions `testDebugUnitTest`).
- **Android Instrumented Test (`app/src/androidTest/...`):** `AyraNavigationTest` included for emulator/device runs.

## Documentation
- [ARCHITECTURE.md](ARCHITECTURE.md)
- [COMPATIBILITY_REPORT.md](COMPATIBILITY_REPORT.md)
- [PRIVACY.md](PRIVACY.md)
- [LICENSE](LICENSE) (MIT)
