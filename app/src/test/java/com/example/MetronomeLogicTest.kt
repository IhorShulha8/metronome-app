package com.example

import com.example.audio.ClickSynthesizer
import com.example.audio.SoundTimbre
import com.example.audio.TimelineCompiler
import com.example.data.ChainSegment
import com.example.data.parseSegmentsString
import com.example.data.serializeSegments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MetronomeLogicTest {

    @Test
    fun compileTimeline_producesPlateausAndLinearTransitions() {
        val segments = listOf(
            ChainSegment(tempo = 80, durationSeconds = 10, transitionSeconds = 5),
            ChainSegment(tempo = 140, durationSeconds = 12, transitionSeconds = 4),
            ChainSegment(tempo = 100, durationSeconds = 8, transitionSeconds = 0)
        )

        val epochs = TimelineCompiler.compile(segments)
        assertEquals(5, epochs.size)
        assertEquals(39f, TimelineCompiler.totalDurationSeconds(segments), 0.001f)

        // Plateau 1: 0..10s at 80 BPM
        val p1 = TimelineCompiler.evaluateAt(5.0, epochs, 80)
        assertEquals(80.0, p1.bpm, 0.01)
        assertEquals(0, p1.segmentIndex)
        assertFalse(p1.isTransition)

        // Linear acceleration ramp: 10..15s (80 -> 140 BPM), midpoint at 12.5s = 110 BPM
        val rampUpMid = TimelineCompiler.evaluateAt(12.5, epochs, 80)
        assertEquals(110.0, rampUpMid.bpm, 0.01)
        assertEquals(0, rampUpMid.segmentIndex)
        assertTrue(rampUpMid.isTransition)

        // Plateau 2: 15..27s at 140 BPM
        val p2 = TimelineCompiler.evaluateAt(20.0, epochs, 80)
        assertEquals(140.0, p2.bpm, 0.01)
        assertEquals(1, p2.segmentIndex)
        assertFalse(p2.isTransition)

        // Linear deceleration ramp: 27..31s (140 -> 100 BPM), quarter-way at 28s = 130 BPM
        val rampDown = TimelineCompiler.evaluateAt(28.0, epochs, 80)
        assertEquals(130.0, rampDown.bpm, 0.01)
        assertEquals(1, rampDown.segmentIndex)
        assertTrue(rampDown.isTransition)

        // Final plateau: 31..39s at 100 BPM
        val p3 = TimelineCompiler.evaluateAt(35.0, epochs, 80)
        assertEquals(100.0, p3.bpm, 0.01)
        assertEquals(2, p3.segmentIndex)
        assertFalse(p3.isTransition)
    }

    @Test
    fun clickSynthesizer_generatesFiveDistinctUniformPitchWaveforms() {
        val synth = ClickSynthesizer()
        assertEquals(5, SoundTimbre.entries.size)

        val waveforms = SoundTimbre.entries.map { timbre ->
            val wave = synth.getWaveform(timbre)
            assertTrue("Waveform too short for $timbre", wave.size >= 2000)
            val peak = wave.maxOf { abs(it.toInt()) }
            assertTrue("Waveform too quiet for $timbre: $peak", peak > 25_000)
            wave
        }

        // Verify all 5 tonalities produce distinct waveforms
        for (i in waveforms.indices) {
            for (j in i + 1 until waveforms.size) {
                assertFalse(
                    "Timbres $i and $j should differ in pitch",
                    waveforms[i].contentEquals(waveforms[j])
                )
            }
        }
    }

    @Test
    fun chainSerialization_roundTripsCleanly() {
        val original = listOf(
            ChainSegment(tempo = 75, durationSeconds = 15, transitionSeconds = 10),
            ChainSegment(tempo = 135, durationSeconds = 20, transitionSeconds = 0)
        )
        val encoded = serializeSegments(original)
        val decoded = parseSegmentsString(encoded)
        assertEquals(original, decoded)
    }
}
