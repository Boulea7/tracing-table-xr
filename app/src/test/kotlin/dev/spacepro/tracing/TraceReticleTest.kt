package dev.spacepro.tracing

import com.pico.spatial.core.math.Vector3
import dev.spacepro.measure.V3
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TraceReticleTest {
    @Test
    fun nothingPaintsTheInnerThreeMillimetersAtAnyBackingSize() {
        for (size in listOf(32f, 64f, 160f, 512f)) {
            var nearestEdge = Float.POSITIVE_INFINITY
            var farthestEdge = 0f
            var rectangles = 0
            val center = size * 0.5f
            forEachTraceReticleRect(size, size) { l, t, r, b, _ ->
                val nearestX = center.coerceIn(l, r)
                val nearestY = center.coerceIn(t, b)
                val dx = nearestX - center
                val dy = nearestY - center
                nearestEdge = min(nearestEdge, sqrt(dx * dx + dy * dy))
                farthestEdge = maxOf(farthestEdge, abs(l - center), abs(r - center), abs(t - center), abs(b - center))
                rectangles++
            }
            val mmPerPixel = ReticleSideMeters * 1000f / size
            assertEquals(8, rectangles)
            assertEquals(3.60f, 2f * nearestEdge * mmPerPixel, 0.0001f)
            assertEquals(7.90f, 2f * farthestEdge * mmPerPixel, 0.0001f)
            // Allow half a filtered pixel at each edge even on a low resolution backing surface.
            assertTrue((2f * nearestEdge - 1f) * mmPerPixel > 3f)
        }
    }

    @Test
    fun allFourTicksHaveLightCoresAndDarkEdgesAndLeaveTheBackgroundUntouched() {
        val width = 160
        val height = 200
        val whitePaper = 0xffffffff.toInt()
        val darkPaper = 0xff101110.toInt()
        for (background in listOf(whitePaper, darkPaper)) {
            val pixels = IntArray(width * height) { background }
            forEachTraceReticleRect(width.toFloat(), height.toFloat()) { l, t, r, b, color ->
                for (y in 0 until height) for (x in 0 until width) {
                    if (x + 0.5f >= l && x + 0.5f < r && y + 0.5f >= t && y + 0.5f < b) pixels[y * width + x] = color
                }
            }
            fun at(x: Int, y: Int) = pixels[(y + height / 2) * width + x + width / 2]
            assertEquals(background, at(0, 0))
            assertEquals(background, at(18, 18))
            for (sign in listOf(-1, 1)) {
                assertEquals(whitePaper, at(sign * 55, 0))
                assertEquals(whitePaper, at(0, sign * 55))
                assertEquals(0xff202320.toInt(), at(sign * 55, 6))
                assertEquals(0xff202320.toInt(), at(6, sign * 55))
            }
        }
    }

    @Test
    fun reticleUsesTheHitPointAndTheHeadsetBasisIncludingHeadRoll() {
        val half = sqrt(0.5f)
        val aim = TraceAim(V3(0.2f, 0.7f, -0.4f), V3(0f, 1f, 0f), V3(-half, 0f, half), V3(half, 0f, half))
        val transform = reticleTransform(aim)
        fun assertVector(expected: V3, actual: Vector3) {
            assertEquals(expected.x, actual.x, 0.00001f)
            assertEquals(expected.y, actual.y, 0.00001f)
            assertEquals(expected.z, actual.z, 0.00001f)
        }
        assertVector(aim.point, transform.position)
        assertVector(aim.right, transform.quaternion.rotateVector(Vector3(1f, 0f, 0f)))
        assertVector(aim.up, transform.quaternion.rotateVector(Vector3(0f, 1f, 0f)))
        assertVector(aim.normal, transform.quaternion.rotateVector(Vector3(0f, 0f, 1f)))
        assertEquals(0.008f, transform.scale.x * ReticlePanelMeters, 0.000001f)
        assertEquals(0.008f, transform.scale.y * ReticlePanelMeters, 0.000001f)
    }
}
