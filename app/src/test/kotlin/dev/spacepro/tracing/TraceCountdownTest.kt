package dev.spacepro.tracing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TraceCountdownTest {
    @Test
    fun threeSecondCountdownTicksDownAndCapturesOnlyOnTheLastTick() {
        var seconds = 3
        val captures = mutableListOf<Int>()
        repeat(3) {
            val tick = countdownTick(seconds)
            seconds = tick.nextSeconds
            if (tick.captureCorner) captures.add(seconds)
        }
        assertEquals(0, seconds)
        assertEquals(listOf(0), captures)
    }

    @Test
    fun eachIntermediateTickOnlyDecrements() {
        assertEquals(CountdownTick(2, false), countdownTick(3))
        assertEquals(CountdownTick(1, false), countdownTick(2))
        assertEquals(CountdownTick(0, true), countdownTick(1))
    }

    @Test
    fun idleOrNegativeCountdownNeverCaptures() {
        assertEquals(CountdownTick(0, false), countdownTick(0))
        assertEquals(CountdownTick(0, false), countdownTick(-1))
    }

    @Test
    fun repeatedStartCancelCyclesAlwaysReturnToIdleWithoutCapture() {
        repeat(500) {
            var seconds = 3
            repeat(2) { seconds = countdownTick(seconds).nextSeconds }
            // User cancels before the final tick.
            seconds = 0
            val tick = countdownTick(seconds)
            assertEquals(0, tick.nextSeconds)
            assertFalse(tick.captureCorner)
        }
    }

    @Test
    fun fullCountdownCyclesAreIdempotentAcrossManyCalibrations() {
        repeat(1000) {
            var seconds = 3
            var captures = 0
            while (seconds > 0) {
                val tick = countdownTick(seconds)
                seconds = tick.nextSeconds
                if (tick.captureCorner) captures++
            }
            assertEquals(0, seconds)
            assertTrue(captures == 1)
        }
    }
}
