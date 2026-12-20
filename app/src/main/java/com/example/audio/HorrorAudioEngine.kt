package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural survival horror synthesizer using AudioTrack.
 * Generates heartbeat proximity thumps, dread drone, key chimes, flare blasts, and jumpscare stings.
 */
class HorrorAudioEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var heartbeatJob: Job? = null
    private var enabled: Boolean = true
    private var intensity: Float = 0f // 0f calm -> 1f chase

    private val sampleRate = 22050

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            heartbeatJob?.cancel()
            heartbeatJob = null
        }
    }

    fun startHeartbeatLoop() {
        if (heartbeatJob?.isActive == true) return
        heartbeatJob = scope.launch {
            while (isActive) {
                if (enabled && intensity > 0.15f) {
                    val bpm = 58f + (intensity * 82f)
                    val intervalMs = (60_000f / bpm).toLong().coerceIn(380L, 1200L)
                    playDoubleThump(volume = (0.18f + intensity * 0.45f).coerceAtMost(0.65f))
                    delay(intervalMs)
                } else {
                    delay(300L)
                }
            }
        }
    }

    fun stopHeartbeatLoop() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    fun updateDangerIntensity(value: Float) {
        intensity = value.coerceIn(0f, 1f)
    }

    fun playPickupChime() {
        if (!enabled) return
        scope.launch {
            val durSec = 0.28f
            val n = (sampleRate * durSec).toInt()
            val pcm = ShortArray(n)
            for (i in 0 until n) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 9f)
                val f1 = 587.33f // D5
                val f2 = if (t > 0.08f) 880f else f1 // A5 step
                val sample = (sin(2.0 * PI * f2 * t) * 0.5 + sin(2.0 * PI * f2 * 2.0 * t) * 0.2) * env
                pcm[i] = (sample * Short.MAX_VALUE * 0.45).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writeOneShot(pcm)
        }
    }

    fun playFlareBlast() {
        if (!enabled) return
        scope.launch {
            val durSec = 0.55f
            val n = (sampleRate * durSec).toInt()
            val pcm = ShortArray(n)
            for (i in 0 until n) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 4.5f)
                val noise = (Random.nextFloat() * 2f - 1f) * 0.65f
                val whistle = sin(2.0 * PI * (1200f - t * 650f) * t).toFloat() * 0.35f
                val sample = (noise + whistle) * env
                pcm[i] = (sample * Short.MAX_VALUE * 0.5).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writeOneShot(pcm)
        }
    }

    fun playJumpscareSting() {
        if (!enabled) return
        scope.launch {
            val durSec = 0.72f
            val n = (sampleRate * durSec).toInt()
            val pcm = ShortArray(n)
            for (i in 0 until n) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 2.9f)
                val dissonant = sin(2.0 * PI * 145.0 * t) +
                    sin(2.0 * PI * 155.0 * t) +
                    sin(2.0 * PI * 622.0 * t) * 0.6 +
                    sin(2.0 * PI * 890.0 * t) * 0.5
                val grit = (Random.nextFloat() * 2f - 1f) * 0.55
                val sample = ((dissonant * 0.25) + grit * 0.45) * env
                pcm[i] = (sample * Short.MAX_VALUE * 0.7).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writeOneShot(pcm)
        }
    }

    fun playExitUnlockedHorn() {
        if (!enabled) return
        scope.launch {
            val durSec = 0.9f
            val n = (sampleRate * durSec).toInt()
            val pcm = ShortArray(n)
            for (i in 0 until n) {
                val t = i.toFloat() / sampleRate
                val env = (t / 0.1f).coerceAtMost(1f) * exp(-t * 2.2f)
                val horn = sin(2.0 * PI * 110.0 * t) * 0.6 + sin(2.0 * PI * 165.0 * t) * 0.4 + sin(2.0 * PI * 220.0 * t) * 0.25
                pcm[i] = (horn * env * Short.MAX_VALUE * 0.5).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writeOneShot(pcm)
        }
    }

    private fun playDoubleThump(volume: Float) {
        val durSec = 0.34f
        val n = (sampleRate * durSec).toInt()
        val pcm = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val lub = if (t < 0.14f) sin(2.0 * PI * (68.0 - t * 180.0) * t) * exp(-t * 26.0) else 0.0
            val dt = t - 0.16f
            val dub = if (dt > 0f) sin(2.0 * PI * (56.0 - dt * 150.0) * dt) * exp(-dt * 28.0) * 0.78 else 0.0
            val s = (lub + dub) * volume
            pcm[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writeOneShot(pcm)
    }

    private fun writeOneShot(pcm: ShortArray) {
        runCatching {
            val byteSize = pcm.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(byteSize)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(((pcm.size.toLong() * 1000L) / sampleRate) + 40L)
            track.stop()
            track.release()
        }
    }
}
