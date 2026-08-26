package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class ArcadeAudioEngine {
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    var isMuted: Boolean = false

    private val sampleRate = 22050
    private var chompToggle = false

    fun playChomp() {
        if (isMuted) return
        chompToggle = !chompToggle
        val freq = if (chompToggle) 380.0 else 240.0
        playTone(freq, 40)
    }

    fun playPowerPellet() {
        if (isMuted) return
        playArpeggio(listOf(440.0, 554.0, 659.0, 880.0), 50)
    }

    fun playGhostEaten() {
        if (isMuted) return
        playArpeggio(listOf(523.0, 659.0, 784.0, 1046.0, 1318.0), 45)
    }

    fun playFruitEaten() {
        if (isMuted) return
        playArpeggio(listOf(600.0, 800.0, 1000.0, 1200.0, 1500.0), 50)
    }

    fun playPowerUp() {
        if (isMuted) return
        playArpeggio(listOf(350.0, 500.0, 700.0, 950.0, 1200.0), 60)
    }

    fun playBomb() {
        if (isMuted) return
        playNoise(250)
    }

    fun playDeath() {
        if (isMuted) return
        val tones = mutableListOf<Double>()
        for (f in 800 downTo 120 step 25) {
            tones.add(f.toDouble())
        }
        playArpeggio(tones, 20)
    }

    fun playLevelClear() {
        if (isMuted) return
        val melody = listOf(523.0, 659.0, 784.0, 1046.0, 784.0, 1046.0)
        playArpeggio(melody, 90)
    }

    private fun playTone(frequency: Double, durationMs: Int) {
        scope.launch {
            try {
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                val samples = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val angle = 2.0 * PI * i / (sampleRate / frequency)
                    // Square wave / sine blend for retro 8-bit arcade feel
                    val sine = sin(angle)
                    val square = if (sine >= 0) 0.6 else -0.6
                    val sample = (0.5 * sine + 0.5 * square) * 0.4
                    val decay = 1.0 - (i.toDouble() / numSamples)
                    samples[i] = (sample * decay * Short.MAX_VALUE).toInt().toShort()
                }
                writeAndPlay(samples)
            } catch (_: Exception) { }
        }
    }

    private fun playArpeggio(frequencies: List<Double>, noteDurationMs: Int) {
        scope.launch {
            try {
                val totalSamples = (sampleRate * (noteDurationMs * frequencies.size / 1000.0)).toInt()
                val samples = ShortArray(totalSamples)
                val samplesPerNote = (sampleRate * (noteDurationMs / 1000.0)).toInt()

                var offset = 0
                for (freq in frequencies) {
                    for (i in 0 until samplesPerNote) {
                        if (offset + i >= totalSamples) break
                        val angle = 2.0 * PI * i / (sampleRate / freq)
                        val sine = sin(angle)
                        val square = if (sine >= 0) 0.5 else -0.5
                        val sample = (0.4 * sine + 0.6 * square) * 0.4
                        val noteDecay = 1.0 - (i.toDouble() / samplesPerNote * 0.3)
                        samples[offset + i] = (sample * noteDecay * Short.MAX_VALUE).toInt().toShort()
                    }
                    offset += samplesPerNote
                }
                writeAndPlay(samples)
            } catch (_: Exception) { }
        }
    }

    private fun playNoise(durationMs: Int) {
        scope.launch {
            try {
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                val samples = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val decay = 1.0 - (i.toDouble() / numSamples)
                    val noise = (Math.random() * 2.0 - 1.0) * 0.5 * decay
                    samples[i] = (noise * Short.MAX_VALUE).toInt().toShort()
                }
                writeAndPlay(samples)
            } catch (_: Exception) { }
        }
    }

    private fun writeAndPlay(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            val minBufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufSize = maxOf(minBufSize, samples.size * 2)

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
                .setBufferSizeInBytes(bufSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()

            // Release after playing
            val playTimeMs = (samples.size.toDouble() / sampleRate * 1000).toLong() + 50L
            Thread.sleep(playTimeMs)
            track.stop()
            track.release()
        } catch (_: Exception) {
            try { track?.release() } catch (_: Exception) {}
        }
    }
}
