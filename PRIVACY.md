# Privacy Policy — AYRA AI

**Effective Date:** December 22, 2026

AYRA AI (`com.ayrashahid.android`) is designed with a **local-first, zero-backend** privacy architecture.

1. **Local Storage Only:** Long-term memories, persona configurations, conversation history, and skill execution logs are stored exclusively on your Android device in local Room SQLite and DataStore files. Android cloud Auto Backup is disabled (`android:allowBackup="false"`).
2. **Embedded Python Execution:** The AYRA AI Brain (`ayra/*`) executes locally inside your APK via Chaquopy. No prompts or memories are routed to an AYRA-owned Python server.
3. **Google Gemini API Calls:** When you supply your own Gemini API key and start a Live voice session or send a cloud chat message, audio/text and relevant local context are transmitted directly from your device to Google's Gemini API (`generativelanguage.googleapis.com`). Google's API terms and privacy policy govern that processing.
4. **API Key Security Notice:** Your Gemini API key is encrypted at rest using Android Keystore (`AES/GCM/NoPadding`). However, client-side encrypted storage on a user device cannot guarantee absolute secrecy against root access, device compromise, or runtime instrumentation.
5. **Sensitive Data Guard:** AYRA's Python `MemoryIntelligence` skips storing messages that look like API keys, passwords, tokens, or long numeric identifiers.
6. **Optional Permissions:**
   - `RECORD_AUDIO`: Requested only when launching a Live voice session.
   - `POST_NOTIFICATIONS`: Used solely for the foreground microphone service status indicator.
   - Notification Access (`NotificationListenerService`): Optional and disabled until manually enabled in Android Settings.
7. **Data Deletion:** You can delete individual memories, clear all memories, delete conversation history, or wipe your saved Gemini API key directly from the app at any time.
