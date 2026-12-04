package dev.spacepro.tracing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class TraceConsoleLogicTest {
    @Test
    fun opacitySliderShowsTransparencyPercentAndRoundTrips() {
        // Default session opacity 0.62 -> slider shows 38% transparency.
        assertEquals(38, TraceAdjustments.displayValue(
            TraceAdjustmentKind.OPACITY, 0.62f, 1f, 0))
        assertEquals(0.62f, TraceAdjustments.opacityFromTransparencyPercent(38), 1e-6f)
        // 0% transparency = fully opaque (alpha 255); 100% = fully transparent.
        assertEquals(1f, TraceAdjustments.opacityFromTransparencyPercent(0), 0f)
        assertEquals(0f, TraceAdjustments.opacityFromTransparencyPercent(100), 0f)
        assertEquals(0, TraceAdjustments.displayValue(TraceAdjustmentKind.OPACITY, 1f, 1f, 0))
        assertEquals(100, TraceAdjustments.displayValue(TraceAdjustmentKind.OPACITY, 0f, 1f, 0))
    }

    @Test
    fun adjustmentMappingsClampToTheirDocumentedRanges() {
        assertEquals(0f, TraceAdjustments.opacityFromTransparencyPercent(250), 0f)
        assertEquals(1f, TraceAdjustments.opacityFromTransparencyPercent(-10), 0f)

        assertEquals(1f, TraceAdjustments.scaleFromPercent(100), 0f)
        assertEquals(0.25f, TraceAdjustments.scaleFromPercent(25), 0f)
        assertEquals(2f, TraceAdjustments.scaleFromPercent(200), 0f)
        assertEquals(0.25f, TraceAdjustments.scaleFromPercent(10), 0f)
        assertEquals(2f, TraceAdjustments.scaleFromPercent(250), 0f)
        assertEquals(100, TraceAdjustments.displayValue(TraceAdjustmentKind.SCALE, 1f, 1f, 0))
        assertEquals(25, TraceAdjustments.displayValue(TraceAdjustmentKind.SCALE, 1f, 0.25f, 0))
        assertEquals(200, TraceAdjustments.displayValue(TraceAdjustmentKind.SCALE, 1f, 2f, 0))

        assertEquals(-180, TraceAdjustments.rotationFromDegrees(-200))
        assertEquals(180, TraceAdjustments.rotationFromDegrees(200))
        assertEquals(0, TraceAdjustments.rotationFromDegrees(0))
        assertEquals(-180, TraceAdjustments.displayValue(TraceAdjustmentKind.ROTATION, 0.62f, 1f, -180))
        assertEquals(180, TraceAdjustments.displayValue(TraceAdjustmentKind.ROTATION, 0.62f, 1f, 180))
    }

    @Test
    fun stepButtonsMoveOneUnitAndStayInsideBounds() {
        // Faithful simulation of TraceAdjustmentPanel.change for the −/＋ buttons:
        // the slider position is a Float, the click adds/subtracts 1, then the
        // incoming value is rounded to Int and clamped before mapping back.
        var rotation = 0
        fun rotateStep(delta: Int) {
            val raw = TraceAdjustments.sliderValue(TraceAdjustmentKind.ROTATION, 0.62f, 1f, rotation) + delta
            val next = raw.roundToInt().coerceIn(-180, 180)
            rotation = TraceAdjustments.rotationFromDegrees(next)
        }
        repeat(200) { rotateStep(+1) }
        assertEquals(180, rotation)
        repeat(400) { rotateStep(-1) }
        assertEquals(-180, rotation)

        var scale = 1f
        fun scaleStep(delta: Int) {
            val raw = TraceAdjustments.sliderValue(TraceAdjustmentKind.SCALE, 0.62f, scale, 0) + delta
            val next = raw.roundToInt().coerceIn(25, 200)
            scale = TraceAdjustments.scaleFromPercent(next)
        }
        repeat(150) { scaleStep(+1) }
        assertEquals(2f, scale, 0f)
        repeat(200) { scaleStep(-1) }
        assertEquals(0.25f, scale, 0f)

        var opacity = TraceAdjustments.DEFAULT_OPACITY
        fun opacityStep(delta: Int) {
            val raw = TraceAdjustments.sliderValue(TraceAdjustmentKind.OPACITY, opacity, 1f, 0) + delta
            val next = raw.roundToInt().coerceIn(0, 100)
            opacity = TraceAdjustments.opacityFromTransparencyPercent(next)
        }
        repeat(100) { opacityStep(+1) }
        assertEquals(0f, opacity, 0f)
        repeat(100) { opacityStep(-1) }
        assertEquals(1f, opacity, 0f)
    }

    @Test
    fun calibrationTextNamesCornersAndFormatsCentimeters() {
        assertEquals("左上角", TraceCalibrationText.cornerName(0))
        assertEquals("右上角", TraceCalibrationText.cornerName(1))
        assertEquals("左下角", TraceCalibrationText.cornerName(2))
        assertEquals("左下角", TraceCalibrationText.cornerName(9))
        assertEquals("第 1 个角：对准左上角", TraceCalibrationText.cornerStepLabel(0))
        assertEquals("第 2 个角：对准右上角", TraceCalibrationText.cornerStepLabel(1))
        assertEquals("第 3 个角：对准左下角", TraceCalibrationText.cornerStepLabel(2))
        assertEquals("三个角已取齐，纸面坐标系已建立", TraceCalibrationText.cornerStepLabel(3))

        assertEquals(10, TraceCalibrationText.centimeters(0.1f))
        assertEquals(2, TraceCalibrationText.centimeters(0.02f))
        assertEquals(300, TraceCalibrationText.centimeters(3f))
        assertEquals("标定纸面 10 × 10 cm（边限 2–300 cm）",
            TraceCalibrationText.frameSizeLabel(0.1f, 0.1f))
        assertNull(TraceCalibrationText.frameSizeLabel(0f, 0.1f))
        assertNull(TraceCalibrationText.frameSizeLabel(0.1f, 0f))
    }

    @Test
    fun sessionPublishClampsProgressAndSettersClampAdjustments() {
        val session = TraceSession()
        assertEquals(0, session.cornerCount)
        session.publishCalibration(cornerCount = 9, status = "对准左上角并取点",
            countdown = 3, frameWidthMeters = 0.1f, frameHeightMeters = 0.1f, ready = true)
        assertEquals(3, session.cornerCount)
        assertEquals(3, session.countdown)
        assertEquals("对准左上角并取点", session.status)
        assertEquals(10, TraceCalibrationText.centimeters(session.frameWidthMeters))
        assertTrue(session.stageReady)

        session.updateOpacity(1.5f)
        assertEquals(1f, session.opacity, 0f)
        session.updateOpacity(-0.2f)
        assertEquals(0f, session.opacity, 0f)
        session.updateScale(5f)
        assertEquals(2f, session.scale, 0f)
        session.updateScale(0.1f)
        assertEquals(0.25f, session.scale, 0f)
        session.updateRotation(999)
        assertEquals(180, session.rotation)
        session.toggleVisible()
        assertEquals(false, session.visible)
        session.toggleVisible()
        assertEquals(true, session.visible)
    }
}
