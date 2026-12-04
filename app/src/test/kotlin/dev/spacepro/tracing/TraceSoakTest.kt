package dev.spacepro.tracing

import dev.spacepro.measure.SurfaceHit
import dev.spacepro.measure.V3
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic code-side soak for the 30-minute headset protocol in
 * docs/SOAK_CHECKLIST.md. It drives the real [PaperRegistration] state machine
 * through thousands of calibration / reset cycles with fixed-seed random
 * paper orientations and injected bad picks, plus the 300 ms pose-age window
 * over a simulated 30-minute timeline. It cannot prove frame timing or PICO
 * provider lifetime; those remain the headset protocol.
 */
class TraceSoakTest {
    private class Rng(seed: Long) {
        private var state = seed
        fun nextFloat(): Float {
            state = state * 6364136223846793005L + 1442695040888963407L
            return ((state ushr 33) and 0xFFFFFFL).toFloat() / 16_777_216f
        }
        fun range(min: Float, max: Float): Float = min + nextFloat() * (max - min)
    }

    private fun randomBasis(rng: Rng): Triple<V3, V3, V3> {
        val theta = rng.range(0f, (2.0 * Math.PI).toFloat())
        val z = rng.range(-1f, 1f)
        val ring = sqrt((1f - z * z).coerceAtLeast(0f))
        val right = V3(ring * cos(theta), z, ring * sin(theta))
        val candidate = V3(rng.range(-1f, 1f), rng.range(-1f, 1f), rng.range(-1f, 1f))
        var up = candidate - right * candidate.dot(right)
        var upLength = sqrt(up.dot(up))
        if (upLength < 1e-3f) {
            up = V3(0f, 1f, 0f) - right * right.y
            upLength = sqrt(up.dot(up))
        }
        up = up * (1f / upLength)
        return Triple(right, up, right.cross(up))
    }

    private fun assertFiniteVector(v: V3) {
        assertTrue(v.x.isFinite() && v.y.isFinite() && v.z.isFinite())
    }

    @Test
    fun twoThousandCalibrationCyclesStayBoundedAndProduceValidFrames() {
        val rng = Rng(20261204L)
        var completedFrames = 0
        var rejectedPicks = 0

        repeat(2000) { cycle ->
            val (right, up, normal) = randomBasis(rng)
            val topLeft = V3(
                rng.range(-2f, 2f),
                rng.range(0.2f, 2.5f),
                rng.range(-3f, 0.5f),
            )
            val width = rng.range(0.02f, 3f)
            val height = rng.range(0.02f, 3f)
            // A small pool of anchor ids mimics a room whose planes are reused.
            val anchorId = "plane-${cycle % 17}"
            fun hit(point: V3, id: String = anchorId, distance: Float = rng.range(0.3f, 5f)) =
                SurfaceHit(id, point, distance)

            var registration = PaperRegistration()
            registration = registration.add(hit(topLeft))
            assertEquals(1, registration.marks.size)
            assertNull(registration.error)

            // Chaos: a malformed / wrong-plane / out-of-range pick must not move marks.
            val chaos = rng.nextFloat()
            if (chaos < 0.25f) {
                val before = registration.marks
                val bad = when ((rng.nextFloat() * 3).toInt()) {
                    0 -> registration.add(hit(V3(Float.NaN, 0f, 0f)))
                    1 -> registration.add(hit(topLeft + right * 0.5f, "other-plane"))
                    else -> registration.add(hit(topLeft + right * 9f))
                }
                assertEquals(before, bad.marks)
                assertNotNull(bad.error)
                rejectedPicks++
            }

            registration = registration.add(hit(topLeft + right * width))
            assertEquals(2, registration.marks.size)
            assertNull(registration.error)

            // A small aiming skew is tolerated exactly as in the manual flow.
            val skew = right * rng.range(-0.002f, 0.002f)
            registration = registration.add(hit(topLeft - up * height + skew))
            assertEquals(3, registration.marks.size)
            val frame = registration.frame
            assertNotNull("cycle $cycle must produce a frame", frame)
            frame!!
            assertEquals(width, frame.width, 1e-3f)
            assertEquals(height, frame.height, 1e-3f)
            assertFiniteVector(frame.center)
            assertFiniteVector(frame.right)
            assertFiniteVector(frame.up)
            assertFiniteVector(frame.normal)
            assertEquals(1f, sqrt(frame.normal.dot(frame.normal)), 1e-4f)
            assertEquals(0f, frame.right.dot(frame.up), 1e-4f)
            assertTrue(frame.width in 0.02f..3f)
            assertTrue(frame.height in 0.02f..3f)
            completedFrames++

            // Once registered, further picks are rejected without appending marks.
            val extra = registration.add(hit(topLeft))
            assertEquals(3, extra.marks.size)
            assertNotNull(extra.error)

            // Anchor removal / explicit reset returns a fresh registration.
            assertEquals(PaperRegistration(), registration.withoutAnchor(anchorId))
            assertEquals(PaperRegistration(), PaperRegistration())
        }

        assertEquals(2000, completedFrames)
        assertTrue(rejectedPicks > 100)
    }

    @Test
    fun simulatedThirtyMinutePoseTimelineNeverAcceptsStaleOrFutureSamples() {
        // 30 minutes at the 50 ms tracking loop cadence = 36,000 iterations.
        var observedAt = 0L
        var accepted = 0
        var rejected = 0
        for (tick in 0 until 36_000) {
            val now = tick * 50L
            // Head samples arrive every ~16 ms; occasionally a gap of 400 ms.
            observedAt = if (tick % 900 == 0) now - 400L else now - 16L
            if (isFreshPose(observedAt, now)) accepted++ else rejected++
        }
        assertTrue(accepted > 30_000)
        assertTrue(rejected > 0)
        // Boundary semantics stay fixed at the documented 300 ms window.
        assertTrue(isFreshPose(200L, 500L))
        assertFalse(isFreshPose(200L, 501L))
        assertFalse(isFreshPose(501L, 500L))
        assertFalse(isFreshPose(null, 500L))
    }

    @Test
    fun repeatedFeedbackAndResetCyclesDoNotGrowTheMarkList() {
        val hit = SurfaceHit("paper", V3(0f, 0.7f, -1f), 1f)
        repeat(5000) {
            var registration = PaperRegistration()
            registration = registration.add(hit)
            registration = registration.add(hit.copy(point = V3(0.1f, 0.7f, -1f)))
            registration = registration.add(hit.copy(point = V3(0f, 0.6f, -1f)))
            assertEquals(3, registration.marks.size)
            assertNotNull(registration.frame)
            registration = PaperRegistration()
            assertEquals(0, registration.marks.size)
            assertNull(registration.frame)
        }
    }
}
