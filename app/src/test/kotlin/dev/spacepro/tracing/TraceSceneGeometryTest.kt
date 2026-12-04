package dev.spacepro.tracing

import com.pico.spatial.core.math.Vector3
import dev.spacepro.measure.V3
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Test

class TraceSceneGeometryTest {
    private val tolerance = 0.00001f

    @Test
    fun fullSizeArtworkKeepsItsAspectWhenTurnedOnNarrowPaper() {
        assertEquals(0.001f, fittedPixelMeters(200, 100, 0.2f, 0.3f, 0f), tolerance)
        assertEquals(0.0015f, fittedPixelMeters(200, 100, 0.2f, 0.3f, 90f), tolerance)
        assertEquals(0.0015f, fittedPixelMeters(200, 100, 0.2f, 0.3f, -90f), tolerance)
        assertEquals(0.001f, fittedPixelMeters(200, 100, 0.2f, 0.3f, 180f), tolerance)
        val diagonal = 0.2f / (300f / sqrt(2f))
        assertEquals(diagonal, fittedPixelMeters(200, 100, 0.2f, 0.3f, 45f), tolerance)
    }

    @Test
    fun uprightAndHorizontalSheetsMapTheImageTopToTheMarkedTopEdge() {
        val right = V3(1f, 0f, 0f)
        val up = V3(0f, 1f, 0f)
        val front = V3(0f, 0f, 1f)
        val center = V3(0.1f, 0.75f, -0.4f)
        val sheets = listOf(
            PaperFrame(center, right, up, front, 0.21f, 0.297f),
            PaperFrame(center, right, V3(0f, 0f, -1f), up, 0.21f, 0.297f),
            PaperFrame(center, V3(-1f, 0f, 0f), up, V3(0f, 0f, -1f), 0.21f, 0.297f),
        )
        for (sheet in sheets) {
            val transform = paperTransform(sheet)
            val rotation = transform.quaternion
            assertVector(sheet.right, rotation.rotateVector(Vector3(1f, 0f, 0f)))
            assertVector(sheet.up, rotation.rotateVector(Vector3(0f, 1f, 0f)))
            assertVector(sheet.normal, rotation.rotateVector(Vector3(0f, 0f, 1f)))
            val n = sheet.normal
            assertVector(V3(center.x + n.x * 0.001f, center.y + n.y * 0.001f, center.z + n.z * 0.001f), transform.position)
            assertEquals(sheet.width, transform.scale.x * 0.5f, tolerance)
            assertEquals(sheet.height, transform.scale.y * 0.5f, tolerance)
        }
    }

    private fun assertVector(expected: V3, actual: Vector3) {
        assertEquals(expected.x, actual.x, tolerance)
        assertEquals(expected.y, actual.y, tolerance)
        assertEquals(expected.z, actual.z, tolerance)
    }
}
