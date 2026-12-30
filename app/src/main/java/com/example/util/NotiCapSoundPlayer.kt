package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class UiSound {
    TAP,
    TOGGLE_ON,
    TOGGLE_OFF,
    SUCCESS,
}

/**
 * Lightweight, non-blocking synthesized UI sound engine (soft calm tones).
 * Zero external audio assets and zero extra permissions required.
 * Hardened for API 24+ stability on low-end devices.
 */
object NotiCapSoundPlayer {
    private const val SAMPLE_RATE = 24_000
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "noticap-sfx").apply { isDaemon = true }
    }

    @Volatile
    var enabled: Boolean = true

    fun play(sound: UiSound) {
        if (!enabled) return
        runCatching {
            executor.execute {
                var track: AudioTrack? = null
                runCatching {
                    val pcm = when (sound) {
                        UiSound.TAP -> synthTone(freqStart = 580.0, freqEnd = 740.0, durationMs = 36, gain = 0.16)
                        UiSound.TOGGLE_ON -> synthChord(doubleArrayOf(523.25, 783.99), durationMs = 95, staggerMs = 28, gain = 0.18)
                        UiSound.TOGGLE_OFF -> synthChord(doubleArrayOf(659.25, 440.0), durationMs = 90, staggerMs = 25, gain = 0.15)
                        UiSound.SUCCESS -> synthChord(doubleArrayOf(523.25, 659.25, 1046.5), durationMs = 150, staggerMs = 36, gain = 0.18)
                    }
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val format = AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                    val created = AudioTrack.Builder()
                        .setAudioAttributes(attrs)
                        .setAudioFormat(format)
                        .setBufferSizeInBytes(pcm.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track = created
                    if (created.state == AudioTrack.STATE_INITIALIZED) {
                        created.write(pcm, 0, pcm.size)
                        created.play()
                        Thread.sleep((pcm.size * 1000L / SAMPLE_RATE) + 30L)
                    }
                }
                track?.let { t ->
                    runCatching {
                        if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
                    }
                    runCatching { t.release() }
                }
            }
        }
    }

    private fun synthTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        gain: Double,
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.004)).coerceAtMost(1.0)
            val decay = exp(-t * 5.2)
            val sample = sin(phase) * attack * decay * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthChord(
        freqs: DoubleArray,
        durationMs: Int,
        staggerMs: Int,
        gain: Double,
    ): ShortArray {
        val totalMs = durationMs + (freqs.size - 1) * staggerMs
        val count = (SAMPLE_RATE * totalMs) / 1000
        val mix = DoubleArray(count)
        val noteLen = (SAMPLE_RATE * durationMs) / 1000
        val perNoteGain = gain / freqs.size.coerceAtLeast(1)
        freqs.forEachIndexed { idx, freq ->
            val start = (SAMPLE_RATE * idx * staggerMs) / 1000
            for (j in 0 until noteLen) {
                val outIdx = start + j
                if (outIdx >= count) break
                val t = j.toDouble() / noteLen
                val attack = (j / (SAMPLE_RATE * 0.006)).coerceAtMost(1.0)
                val decay = exp(-t * 4.0)
                val env = attack * decay * perNoteGain
                mix[outIdx] += (sin(2.0 * PI * freq * j / SAMPLE_RATE) + 0.18 * sin(4.0 * PI * freq * j / SAMPLE_RATE)) * env
            }
        }
        return ShortArray(count) { i ->
            (mix[i] * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
