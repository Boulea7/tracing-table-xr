package dev.spacepro.tracing

import dev.spacepro.measure.PlanePatch
import dev.spacepro.measure.SurfaceHit
import dev.spacepro.measure.V3
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TraceGeometryTest {
    private val origin = V3(0f, 0f, 0f)
    private val x = V3(1f, 0f, 0f)
    private val y = V3(0f, 1f, 0f)
    private val z = V3(0f, 0f, 1f)

    private fun hit(point: V3, id: String = "paper") = SurfaceHit(id, point, 1f)

    private fun square(topLeft: V3, right: V3, up: V3): PaperRegistration = PaperRegistration()
        .add(hit(topLeft)).add(hit(topLeft + right * 0.1f)).add(hit(topLeft - up * 0.1f))

    private fun assertVector(expected: V3, actual: V3) {
        assertEquals(expected.x, actual.x, 1e-5f)
        assertEquals(expected.y, actual.y, 1e-5f)
        assertEquals(expected.z, actual.z, 1e-5f)
    }

    @Test fun tenCentimeterSquareOnATableFacesUpward() {
        val topLeft = V3(0f, 0.7f, -0.8f)
        val frame = square(topLeft, x, z * -1f).frame!!
        assertEquals(0.1f, frame.width, 1e-6f)
        assertEquals(0.1f, frame.height, 1e-6f)
        assertVector(V3(0.05f, 0.7f, -0.75f), frame.center)
        assertVector(x, frame.right)
        assertVector(z * -1f, frame.up)
        assertVector(y, frame.normal)
    }

    @Test fun tenCentimeterSquareOnAWallFacesTheViewer() {
        val frame = square(V3(0f, 1f, -1f), x, y).frame!!
        assertEquals(0.1f, frame.width, 1e-6f)
        assertEquals(0.1f, frame.height, 1e-6f)
        assertVector(V3(0.05f, 0.95f, -1f), frame.center)
        assertVector(z, frame.normal)
    }

    @Test fun tiltedPaperKeepsItsOrientationAndProjectsSmallAimingErrors() {
        val topLeft = V3(1f, 2f, -3f)
        val right = V3(1f, 0f, 1f) * (1f / sqrt(2f))
        val up = V3(-1f, 2f, 1f) * (1f / sqrt(6f))
        val frame = PaperRegistration().add(hit(topLeft)).add(hit(topLeft + right * 0.2f))
            .add(hit(topLeft - up * 0.1f + right * 0.005f)).frame!!
        assertVector(right, frame.right)
        assertVector(up, frame.up)
        assertVector(right.cross(up), frame.normal)
        assertVector(topLeft + right * 0.1f - up * 0.05f, frame.center)
    }

    @Test fun rejectsDuplicateCollinearOrCrossSurfacePicksAndCanRetry() {
        val first = PaperRegistration().add(hit(origin))
        assertNotNull(first.add(hit(origin)).error)
        val otherPlane = first.add(hit(x * 0.1f, "wall"))
        assertEquals(listOf(origin), otherPlane.marks)
        val two = otherPlane.add(hit(x * 0.1f))
        assertNull(two.error)
        var retry = two.add(hit(V3(0.2f, 0.001f, 0f)))
        assertEquals(two.marks, retry.marks)
        assertNull(retry.frame)
        retry = retry.add(hit(y * -0.1f, "wall"))
        assertNotNull(retry.error)
        retry = retry.add(hit(y * -0.1f))
        assertNotNull(retry.frame)
        assertNull(retry.error)
        assertEquals(3, retry.add(hit(z)).marks.size)
    }

    @Test fun edgesEnforceTheirPhysicalSizeRangeWithoutDiscardingEarlierCorners() {
        val first = PaperRegistration().add(hit(origin))
        for (length in listOf(0f, 0.019f, 3.001f)) {
            assertEquals(first.marks, first.add(hit(x * length)).marks)
        }
        val two = first.add(hit(x * 3f))
        assertEquals(two.marks, two.add(hit(y * -3.001f)).marks)
        val frame = two.add(hit(y * -3f)).frame!!
        assertEquals(3f, frame.width, 1e-6f)
        assertEquals(3f, frame.height, 1e-6f)
        assertNotNull(first.add(hit(x * 0.02f)).add(hit(y * -0.02f)).frame)
    }

    @Test fun rejectsMalformedHits() {
        val empty = PaperRegistration()
        for (input in listOf(hit(V3(Float.NaN, 0f, 0f)), hit(origin, ""), SurfaceHit("paper", origin, Float.POSITIVE_INFINITY))) {
            assertEquals(emptyList<V3>(), empty.add(input).marks)
        }
    }

    @Test fun removalClearsOnlyTheRegisteredPaperAndRelocationUsesAFixedBaseline() {
        val drawn = square(origin, x, y)
        assertEquals(drawn, drawn.withoutAnchor("unrelated"))
        assertEquals(PaperRegistration(), drawn.withoutAnchor("paper"))
        val basis = listOf(origin, x, y, z)
        assertFalse(surfaceMoved(basis, basis.map { it + x * 0.0006f }))
        assertTrue(surfaceMoved(basis, basis.map { it + x * 0.0012f }))
        assertTrue(surfaceMoved(basis, listOf(origin, z, y, x)))
    }

    @Test fun revisedBoundariesMustStillContainTheMarkedPosition() {
        val triangle = listOf(PlanePatch("paper", listOf(origin, x, y)))
        assertTrue(coversPoint(V3(0.2f, 0.2f, 0f), triangle))
        assertFalse(coversPoint(V3(0.8f, 0.8f, 0f), triangle))
        assertFalse(coversPoint(V3(0.2f, 0.2f, 0.003f), triangle))
        assertFalse(coversPoint(origin, emptyList()))
    }

    @Test fun aMissingStaleOrFutureHeadSampleBlocksMarking() {
        assertFalse(isFreshPose(null, 500L))
        assertTrue(isFreshPose(200L, 500L))
        assertFalse(isFreshPose(200L, 501L))
        assertFalse(isFreshPose(501L, 500L))
    }
}
