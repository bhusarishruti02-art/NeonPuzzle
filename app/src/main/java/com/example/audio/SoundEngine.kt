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

object SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = false
        set(value) {
            field = value
            if (value) startAmbientLoop() else stopAmbientLoop()
        }

    fun playTap() {
        if (!sfxEnabled) return
        playTone(freqHz = 660.0, durationMs = 55, volume = 0.22f)
    }

    fun playSlide() {
        if (!sfxEnabled) return
        playSweep(startHz = 360.0, endHz = 560.0, durationMs = 70, volume = 0.22f)
    }

    fun playMatch() {
        if (!sfxEnabled) return
        scope.launch {
            playToneSync(523.25, 80, 0.25f)
            playToneSync(659.25, 110, 0.28f)
        }
    }

    fun playHint() {
        if (!sfxEnabled) return
        scope.launch {
            playToneSync(783.99, 70, 0.24f)
            playToneSync(1046.50, 120, 0.26f)
        }
    }

    fun playError() {
        if (!sfxEnabled) return
        playSweep(startHz = 240.0, endHz = 140.0, durationMs = 150, volume = 0.25f)
    }

    fun playVictory() {
        if (!sfxEnabled) return
        scope.launch {
            val notes = listOf(523.25, 659.25, 783.99, 1046.50)
            notes.forEachIndexed { idx, freq ->
                playToneSync(freq, if (idx == notes.lastIndex) 260 else 95, 0.30f)
            }
        }
    }

    private fun startAmbientLoop() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val arp = listOf(130.81, 164.81, 196.00, 246.94, 196.00, 164.81)
            var idx = 0
            while (isActive && musicEnabled) {
                playToneSync(arp[idx % arp.size], 280, 0.08f)
                idx++
                delay(140)
            }
        }
    }

    private fun stopAmbientLoop() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun playTone(freqHz: Double, durationMs: Int, volume: Float) {
        scope.launch { playToneSync(freqHz, durationMs, volume) }
    }

    private fun playSweep(startHz: Double, endHz: Double, durationMs: Int, volume: Float) {
        scope.launch {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val buffer = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = startHz + (endHz - startHz) * t
                val env = exp(-3.0 * t)
                phase += 2.0 * PI * freq / sampleRate
                buffer[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().toShort()
            }
            writeAudio(buffer, sampleRate)
        }
    }

    private fun playToneSync(freqHz: Double, durationMs: Int, volume: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return
        val buffer = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val attack = if (t < 0.08) t / 0.08 else 1.0
            val decay = exp(-3.5 * t)
            val sample = sin(2.0 * PI * freqHz * i / sampleRate) * attack * decay * volume
            buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        writeAudio(buffer, sampleRate)
    }

    private fun writeAudio(buffer: ShortArray, sampleRate: Int) {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufBytes = maxOf(minBuf, buffer.size * 2)
            track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(bufBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep((buffer.size * 1000L / sampleRate) + 15L)
        } catch (_: Throwable) {
            // AudioTrack may be unavailable in Robolectric / headless environments
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }
}
