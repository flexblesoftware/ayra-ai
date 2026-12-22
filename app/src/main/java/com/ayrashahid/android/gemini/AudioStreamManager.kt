package com.ayrashahid.android.gemini

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Native Kotlin audio engine:
 * - Captures 16 kHz PCM16 mono mic audio with optional AcousticEchoCanceler
 * - Plays 24 kHz PCM16 mono streaming response audio
 * - Computes live RMS amplitude for the AYRA AI Orb
 * - Prevents duplicate mic sessions and cleans up AudioFocus on stop/interrupt
 */
class AudioStreamManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val isRecordingFlag = AtomicBoolean(false)
    private var captureJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var audioTrack: AudioTrack? = null
    private var focusRequest: AudioFocusRequest? = null

    private val _inputAmplitude = MutableStateFlow(0f)
    val inputAmplitude: StateFlow<Float> = _inputAmplitude.asStateFlow()

    private val _outputAmplitude = MutableStateFlow(0f)
    val outputAmplitude: StateFlow<Float> = _outputAmplitude.asStateFlow()

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun startCapture(onChunk: (ByteArray) -> Unit): Result<Unit> {
        if (!hasMicPermission()) {
            return Result.failure(SecurityException("Microphone permission is required for Live voice."))
        }
        if (!isRecordingFlag.compareAndSet(false, true)) {
            return Result.success(Unit) // Prevent duplicate mic sessions
        }

        requestAudioFocus()
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 5)

        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        }.getOrElse {
            isRecordingFlag.set(false)
            return Result.failure(it)
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            isRecordingFlag.set(false)
            return Result.failure(IllegalStateException("AudioRecord failed to initialize on this device."))
        }

        if (AcousticEchoCanceler.isAvailable()) {
            echoCanceler = runCatching {
                AcousticEchoCanceler.create(record.audioSessionId)?.apply { enabled = true }
            }.getOrNull()
        }

        audioRecord = record
        runCatching { record.startRecording() }.onFailure {
            stopCapture()
            return Result.failure(it)
        }
        _isCapturing.value = true

        captureJob = scope.launch {
            val buffer = ByteArray(1280) // ~40 ms chunks at 16 kHz mono PCM16
            while (isActive && isRecordingFlag.get()) {
                val read = record.read(buffer, 0, buffer.size)
                if (read > 0) {
                    val copy = buffer.copyOf(read)
                    _inputAmplitude.value = BidiGenerateContentAdapter.computeRmsPcm16(copy)
                    onChunk(copy)
                }
            }
        }
        return Result.success(Unit)
    }

    fun playPcm24kHz(pcmBytes: ByteArray, amplitude: Float) {
        if (pcmBytes.isEmpty()) return
        val track = ensureAudioTrack() ?: return
        _isPlaying.value = true
        _outputAmplitude.value = amplitude
        runCatching {
            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                track.play()
            }
            track.write(pcmBytes, 0, pcmBytes.size, AudioTrack.WRITE_NON_BLOCKING)
        }
    }

    fun interruptPlayback() {
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
        }
        _outputAmplitude.value = 0f
        _isPlaying.value = false
    }

    fun markTurnPlaybackComplete() {
        _outputAmplitude.value = 0f
        _isPlaying.value = false
    }

    fun stopCapture() {
        isRecordingFlag.set(false)
        captureJob?.cancel()
        captureJob = null
        runCatching { echoCanceler?.release() }
        echoCanceler = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        _inputAmplitude.value = 0f
        _isCapturing.value = false
        abandonAudioFocus()
    }

    fun releaseAll() {
        stopCapture()
        interruptPlayback()
        runCatching { audioTrack?.release() }
        audioTrack = null
    }

    private fun ensureAudioTrack(): AudioTrack? {
        audioTrack?.let { if (it.state == AudioTrack.STATE_INITIALIZED) return it }
        val sampleRate = 24000
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 4)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = if (track.state == AudioTrack.STATE_INITIALIZED) track else null
        return audioTrack
    }

    private fun requestAudioFocus() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS) {
                    stopCapture()
                    interruptPlayback()
                }
            }
            .build()
        focusRequest = req
        audioManager.requestAudioFocus(req)
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }
}
