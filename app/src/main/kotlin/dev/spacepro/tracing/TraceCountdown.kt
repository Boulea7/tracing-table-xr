package dev.spacepro.tracing

/**
 * Pure transition of the three-second corner-capture countdown.
 *
 * The Compose side owns the one-second [kotlinx.coroutines.delay] tick and the
 * observable `seconds` state; this function is the only place that decides the
 * next displayed value and whether the final tick must capture the corner.
 * Keeping it pure lets the 30-minute soak regression cover the timer semantics
 * without a headset or a Compose runtime.
 */
internal data class CountdownTick(val nextSeconds: Int, val captureCorner: Boolean)

internal fun countdownTick(seconds: Int): CountdownTick = when {
    seconds <= 0 -> CountdownTick(0, false)
    seconds == 1 -> CountdownTick(0, true)
    else -> CountdownTick(seconds - 1, false)
}
