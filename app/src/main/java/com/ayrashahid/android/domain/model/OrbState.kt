package com.ayrashahid.android.domain.model

enum class OrbState(val label: String, val subtitle: String) {
    IDLE("Idle", "Tap the orb or type to talk"),
    LISTENING("Listening", "Streaming microphone input"),
    THINKING("Thinking", "AYRA Brain & context active"),
    PROCESSING("Processing", "Executing skill or tool"),
    SPEAKING("Speaking", "Live audio playback"),
    CONNECTING("Connecting", "Opening Gemini Live session"),
    DISCONNECTED("Disconnected", "Configure API key or reconnect"),
    ERROR("Error", "Check diagnostics or retry")
}
