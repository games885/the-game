package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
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
import kotlin.math.sqrt

/**
 * Monitors real microphone RMS amplitude via AudioRecord when RECORD_AUDIO is granted.
 * Powers the Push-to-Talk voice chat VU meter and proximity monster voice aggro!
 */
class MicVoiceMonitor(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var captureJob: Job? = null

    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (captureJob?.isActive == true) return
        if (!hasPermission()) {
            _errorMessage.value = "Microphone permission required for voice chat"
            _isListening.value = false
            return
        }
        _errorMessage.value = null
        captureJob = scope.launch {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                _errorMessage.value = "Audio input unavailable on this device"
                _isListening.value = false
                return@launch
            }
            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf.coerceAtLeast(2048)
                )
            }.getOrNull()

            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder?.release()
                _errorMessage.value = "Could not initialize microphone"
                _isListening.value = false
                return@launch
            }

            val buffer = ShortArray(512)
            try {
                recorder.startRecording()
                _isListening.value = true
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sum = 0.0
                        for (i in 0 until read) {
                            val norm = buffer[i] / 32768.0
                            sum += norm * norm
                        }
                        val rms = sqrt(sum / read).toFloat()
                        val scaled = (rms * 5.2f).coerceIn(0f, 1f)
                        _level.value = (_level.value * 0.55f) + (scaled * 0.45f)
                        _isSpeaking.value = _level.value > 0.14f
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = "Mic interrupted: ${e.localizedMessage ?: "unknown"}"
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                _isListening.value = false
                _isSpeaking.value = false
                _level.value = 0f
            }
        }
    }

    fun stop() {
        captureJob?.cancel()
        captureJob = null
        _isListening.value = false
        _isSpeaking.value = false
        _level.value = 0f
    }
}
