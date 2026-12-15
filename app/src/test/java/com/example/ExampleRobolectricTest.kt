package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.TimelineCompiler
import com.example.data.ChainSegment
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Метроном", appName)
    }

    @Test
    fun `test metronome timeline compiler`() {
        val segments = listOf(
            ChainSegment(tempo = 100, durationSeconds = 10, transitionSeconds = 5),
            ChainSegment(tempo = 150, durationSeconds = 15, transitionSeconds = 0)
        )

        val epochs = TimelineCompiler.compile(segments)

        // 1. Constant playing of Seg 1 from t=0..10 at 100 BPM
        // 2. Linear transition from Seg 1 to Seg 2 from t=10..15 ramping 100 -> 150 BPM
        // 3. Constant playing of Seg 2 from t=15..30 at 150 BPM
        assertEquals(3, epochs.size)

        assertEquals(0f, epochs[0].startTime)
        assertEquals(10f, epochs[0].endTime)
        assertEquals(100f, epochs[0].startBpm)
        assertEquals(false, epochs[0].isTransition)

        assertEquals(10f, epochs[1].startTime)
        assertEquals(15f, epochs[1].endTime)
        assertEquals(100f, epochs[1].startBpm)
        assertEquals(150f, epochs[1].endBpm)
        assertEquals(true, epochs[1].isTransition)

        assertEquals(15f, epochs[2].startTime)
        assertEquals(30f, epochs[2].endTime)
        assertEquals(150f, epochs[2].startBpm)
        assertEquals(false, epochs[2].isTransition)
    }
}
