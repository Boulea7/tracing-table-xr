package dev.spacepro.tracing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

/** Fixed id of the second planar WindowContainer (calibration console). */
internal const val ConsoleWindowId = "trace_calibration_console"

/** Adjustment tabs shared by the stage HUD and the calibration console. */
internal enum class TraceAdjustmentKind(val title: String) {
    OPACITY("透明度"),
    SCALE("大小"),
    ROTATION("旋转"),
}

/**
 * Pure range and mapping rules for the adjustment sliders and the −/＋ buttons.
 * The opacity control is labelled 透明度 and reads as "how transparent the
 * overlay is": 0% keeps the bitmap fully opaque (paint alpha 255), 100% makes
 * it fully transparent (paint alpha 0). The stage default opacity state is
 * 0.62, so the slider initially shows 38%.
 */
internal object TraceAdjustments {
    const val DEFAULT_OPACITY = 0.62f
    const val DEFAULT_SCALE = 1f
    const val DEFAULT_ROTATION = 0

    fun sliderValue(
        kind: TraceAdjustmentKind,
        opacity: Float,
        scale: Float,
        rotation: Int,
    ): Float = when (kind) {
        TraceAdjustmentKind.OPACITY -> (1f - opacity.coerceIn(0f, 1f)) * 100f
        TraceAdjustmentKind.SCALE -> scale.coerceIn(0.25f, 2f) * 100f
        TraceAdjustmentKind.ROTATION -> rotation.coerceIn(-180, 180).toFloat()
    }

    fun displayValue(
        kind: TraceAdjustmentKind,
        opacity: Float,
        scale: Float,
        rotation: Int,
    ): Int = sliderValue(kind, opacity, scale, rotation).roundToInt()

    fun opacityFromTransparencyPercent(percent: Int): Float =
        1f - percent.coerceIn(0, 100) / 100f

    fun scaleFromPercent(percent: Int): Float =
        percent.coerceIn(25, 200) / 100f

    fun rotationFromDegrees(degrees: Int): Int =
        degrees.coerceIn(-180, 180)
}

/** Pure Chinese progress / measurement text for the calibration console. */
internal object TraceCalibrationText {
    private val cornerNames = listOf("左上角", "右上角", "左下角")

    fun cornerName(index: Int): String = cornerNames[index.coerceIn(0, 2)]

    fun cornerStepLabel(cornerCount: Int): String = when {
        cornerCount >= 3 -> "三个角已取齐，纸面坐标系已建立"
        else -> "第 ${cornerCount + 1} 个角：对准${cornerName(cornerCount)}"
    }

    /** Edge lengths are stored in meters and validated to 0.02–3 m; show whole cm. */
    fun centimeters(meters: Float): Int = (meters * 100f).roundToInt()

    fun frameSizeLabel(widthMeters: Float, heightMeters: Float): String? =
        if (widthMeters > 0f && heightMeters > 0f) {
            "标定纸面 ${centimeters(widthMeters)} × ${centimeters(heightMeters)} cm（边限 2–300 cm）"
        } else {
            null
        }
}

/**
 * Process-wide session state shared by the main desk window
 * ([ReferenceDesk]), the MR stage HUD ([TraceHud]) and the second planar
 * [TraceConsoleWindow]. All surfaces run in the same process and observe the
 * same snapshot state: the stage publishes calibration progress, and both
 * adjustment panels write the same opacity / scale / rotation / visibility
 * fields, so a slider move in either window is reflected in the other and in
 * the rendered overlay.
 *
 * Calibration marks themselves stay owned by [TraceTracking] (they are tied
 * to the PICO plane providers and reset with the stage); this holder only
 * mirrors the values the console displays.
 */
internal class TraceSession {
    var opacity by mutableFloatStateOf(TraceAdjustments.DEFAULT_OPACITY)
        private set
    var scale by mutableFloatStateOf(TraceAdjustments.DEFAULT_SCALE)
        private set
    var rotation by mutableIntStateOf(TraceAdjustments.DEFAULT_ROTATION)
        private set
    var visible by mutableStateOf(true)
        private set

    // Live calibration progress published by PaperStage for the console.
    var cornerCount by mutableIntStateOf(0)
        private set
    var status by mutableStateOf("")
        private set
    var countdown by mutableIntStateOf(0)
        private set
    var frameWidthMeters by mutableFloatStateOf(0f)
        private set
    var frameHeightMeters by mutableFloatStateOf(0f)
        private set
    var stageReady by mutableStateOf(false)
        private set

    fun updateOpacity(value: Float) {
        opacity = value.coerceIn(0f, 1f)
    }

    fun updateScale(value: Float) {
        scale = value.coerceIn(0.25f, 2f)
    }

    fun updateRotation(value: Int) {
        rotation = value.coerceIn(-180, 180)
    }

    fun updateVisible(value: Boolean) {
        visible = value
    }

    fun toggleVisible() {
        visible = !visible
    }

    fun publishCalibration(
        cornerCount: Int,
        status: String,
        countdown: Int,
        frameWidthMeters: Float,
        frameHeightMeters: Float,
        ready: Boolean,
    ) {
        this.cornerCount = cornerCount.coerceIn(0, 3)
        this.status = status
        this.countdown = countdown.coerceAtLeast(0)
        this.frameWidthMeters = frameWidthMeters
        this.frameHeightMeters = frameHeightMeters
        this.stageReady = ready
    }
}
