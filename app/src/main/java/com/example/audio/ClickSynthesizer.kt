package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Five distinct pitch-graded metronome click sounds.
 * Every beat within a selected tone uses the exact same waveform and pitch.
 */
enum class SoundTimbre(
    val labelUk: String,
    val pitchLabelUk: String,
    val frequencyHz: Double
) {
    TONE_1("Низький", "587 Гц", 587.33),
    TONE_2("Теплий", "784 Гц", 783.99),
    TONE_3("Середній", "1047 Гц", 1046.50),
    TONE_4("Дзвінкий", "1397 Гц", 1396.91),
    TONE_5("Високий", "1865 Гц", 1864.66)
}

class ClickSynthesizer {
    companion object {
        const val SAMPLE_RATE = 44100
        private const val TAG = "ClickSynthesizer"
    }

    private val waveformMap: Map<SoundTimbre, ShortArray> = SoundTimbre.entries.associateWith { timbre ->
        synthUniformClick(
            baseFreq = timbre.frequencyHz,
            durationMs = 66,
            gain = 0.95
        )
    }

    fun getWaveform(timbre: SoundTimbre): ShortArray =
        waveformMap[timbre] ?: waveformMap.getValue(SoundTimbre.TONE_3)

    fun playTestClick(timbre: SoundTimbre) {
        val sample = getWaveform(timbre)
        thread(start = true, name = "MetronomeTestClick") {
            var track: AudioTrack? = null
            try {
                // Pad with short silence so hardware buffer drains cleanly without truncation
                val paddedSize = sample.size + (SAMPLE_RATE * 50) / 1000
                val buffer = ShortArray(paddedSize)
                sample.copyInto(buffer, 0, 0, sample.size)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.setVolume(AudioTrack.getMaxVolume())
                val written = track.write(buffer, 0, buffer.size)
                if (written > 0) {
                    track.play()
                    Thread.sleep(160)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to play test click", e)
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun synthUniformClick(baseFreq: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(count)
        val attackSamples = (SAMPLE_RATE * 0.0012).toInt().coerceAtLeast(1)
        var seed = 0x5A17_93E1L

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val attack = min(1.0, i.toDouble() / attackSamples)
            val bodyEnv = exp(-7.8 * progress)
            val transientEnv = exp(-60.0 * progress)

            // Subtle crisp woodblock attack transient
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val noise = ((seed ushr 33).toDouble() / Int.MAX_VALUE.toDouble()) * 2.0 - 1.0

            // Pure tonal core with clean musical overtone for crisp pitch clarity
            val f0 = sin(2.0 * PI * baseFreq * t)
            val f1 = sin(2.0 * PI * (baseFreq * 2.0) * t)
            val f2 = sin(2.0 * PI * (baseFreq * 3.0) * t)
            val tonal = (0.72 * f0 + 0.20 * f1 + 0.08 * f2) * bodyEnv
            val knock = noise * 0.18 * transientEnv

            raw[i] = (tonal + knock) * attack
        }
        return normalizeToPcm16(raw, gain)
    }

    private fun normalizeToPcm16(samples: DoubleArray, gain: Double): ShortArray {
        var peak = 0.0
        for (v in samples) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        val scale = if (peak > 1e-6) (Short.MAX_VALUE * gain) / peak else 0.0
        return ShortArray(samples.size) { idx ->
            (samples[idx] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
