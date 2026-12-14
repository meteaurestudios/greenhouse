package org.androidaudioplugin.greenhouse.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import org.androidaudioplugin.greenhouse.ui.theme.*
import kotlinx.coroutines.flow.first
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max

const val MIN_METER_DB = -60.0f
const val LOW_METER_DB = -36.0f
const val MID_METER_DB = -18.0f
const val NOMINAL_METER_DB = -6.0f
const val MAX_METER_DB = 0.0f

const val NORM_MIN = 0.0f
const val NORM_LOW = 0.15f
const val NORM_MID = 0.40f
const val NORM_NOMINAL = 0.70f
const val NORM_MAX = 1.0f

const val CLIP_AMPLITUDE_THRESHOLD = 0.98f
const val SILENCE_AMPLITUDE_THRESHOLD = 0.0001f
const val DB_SCALE_FACTOR = 20.0f

// Vertical Gradient Stops (0.0f = Top of meter bar, 1.0f = Bottom of meter bar)
const val VERTICAL_STOP_CLIP_TOP = 0.00f
const val VERTICAL_STOP_CLIP_BOTTOM = 0.04f
const val VERTICAL_STOP_WARNING_TOP = 0.10f
const val VERTICAL_STOP_WARNING_BOTTOM = 0.25f
const val VERTICAL_STOP_NORMAL_TOP = 0.30f
const val VERTICAL_STOP_NORMAL_BOTTOM = 1.00f
// The low end of the normal colour is a little faded
private const val METER_NORMAL_FADED_ALPHA = 0.85f
private val STEREO_BAR_HEIGHT = 3.dp
private val STEREO_BAR_SPACING = 2.dp

// Floating Peak-Hold Needle Constants
const val PEAK_HOLD_DURATION_MS = 2000L
const val PEAK_DECAY_TIME_CONSTANT_SEC = 0.18f
const val PEAK_MIN_DECAY_PER_SECOND = 1.20f
const val SILENCE_PEAK_THRESHOLD = 0.005f
const val MAX_FRAME_DELTA_MS = 100L
const val MILLIS_PER_SECOND = 1000.0f
const val NEEDLE_CORNER_RADIUS_PX = 1.0f
const val NEEDLE_CENTER_OFFSET_MULTIPLIER = 0.5f
const val PEAK_NEEDLE_WARNING_THRESHOLD = 0.70f
const val PEAK_NEEDLE_CLIP_THRESHOLD = 0.90f
val PEAK_NEEDLE_SIZE_DP = 1.5.dp

// Main Bar Smoothing Constants (60/120 Hz VSYNC Fluid Follower)
const val MAIN_BAR_DECAY_TIME_CONSTANT_SEC = 0.08f
const val MAIN_BAR_MIN_DECAY_PER_SEC = 2.0f
const val HORIZONTAL_METER_TRACK_ALPHA = 0.5f

fun amplitudeToNormalizedLevel(amplitude: Float): Float {
    if (amplitude <= SILENCE_AMPLITUDE_THRESHOLD) {
        return NORM_MIN
    }

    val db = (DB_SCALE_FACTOR * log10(max(amplitude, SILENCE_AMPLITUDE_THRESHOLD))).coerceIn(MIN_METER_DB, MAX_METER_DB)

    if (db <= MIN_METER_DB) {
        return NORM_MIN
    }

    if (db < LOW_METER_DB) {
        val fraction = (db - MIN_METER_DB) / (LOW_METER_DB - MIN_METER_DB)
        return fraction * NORM_LOW
    }

    if (db < MID_METER_DB) {
        val fraction = (db - LOW_METER_DB) / (MID_METER_DB - LOW_METER_DB)
        return NORM_LOW + fraction * (NORM_MID - NORM_LOW)
    }

    if (db < NOMINAL_METER_DB) {
        val fraction = (db - MID_METER_DB) / (NOMINAL_METER_DB - MID_METER_DB)
        return NORM_MID + fraction * (NORM_NOMINAL - NORM_MID)
    }

    val fraction = (db - NOMINAL_METER_DB) / (MAX_METER_DB - NOMINAL_METER_DB)
    return NORM_NOMINAL + fraction * (NORM_MAX - NORM_NOMINAL)
}

@Composable
fun SlotStereoLevelMeter(
    levelLeft: Float,
    levelRight: Float,
    isBypassed: Boolean,
    isProcessing: Boolean,
    modifier: Modifier = Modifier,
    meterWidth: Dp = 13.dp,
    meterHeight: Dp = 86.dp
) {
    val isMeterActive = isProcessing && !isBypassed

    val normL = if (isMeterActive) {
        amplitudeToNormalizedLevel(levelLeft)
    } else {
        0.0f
    }

    val normR = if (isMeterActive) {
        amplitudeToNormalizedLevel(levelRight)
    } else {
        0.0f
    }

    val isClippingL = isMeterActive && levelLeft >= CLIP_AMPLITUDE_THRESHOLD
    val isClippingR = isMeterActive && levelRight >= CLIP_AMPLITUDE_THRESHOLD

    Box(
        modifier = modifier
            .width(meterWidth)
            .height(meterHeight)
            .clip(RoundedCornerShape(6.dp))
            .background(MeterTrackBackground)
            .border(1.dp, StudioPanelBorder.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
            .padding(horizontal = 2.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Channel Bar
            ChannelMeterBar(
                normalizedLevel = normL,
                isClipping = isClippingL,
                isActive = isMeterActive,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            // Right Channel Bar
            ChannelMeterBar(
                normalizedLevel = normR,
                isClipping = isClippingR,
                isActive = isMeterActive,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

/**
 * The level of a meter's peak-hold needle: it follows the peaks up at once, stays there for
 * [PEAK_HOLD_DURATION_MS], then falls back smoothly. It is zero while the meter is not [isActive].
 * Read the state where it is drawn, so only the drawing is redone on each frame.
 */
@Composable
fun rememberPeakHold(normalizedLevel: Float, isActive: Boolean): State<Float> {
    val peak = remember { mutableFloatStateOf(0.0f) }
    val currentLevel by rememberUpdatedState(normalizedLevel)

    // Keyed on [isActive] alone: the peak is not read while composing, so the caller does not recompose with it
    LaunchedEffect(isActive) {
        peak.floatValue = 0.0f

        if (!isActive) {
            return@LaunchedEffect
        }

        while (true) {
            // Asleep until a signal comes, then a frame loop until the peak has fallen back to silence
            snapshotFlow { currentLevel > 0.0f }.first { it }
            followPeak(peak) { currentLevel }
            peak.floatValue = 0.0f
        }
    }

    return peak
}

/** Runs the peak-hold on each frame until the peak and the level are both silent. */
private suspend fun followPeak(peak: MutableFloatState, levelProvider: () -> Float) {
    var holdUntilMs = System.currentTimeMillis() + PEAK_HOLD_DURATION_MS
    var lastFrameTimeMs = System.currentTimeMillis()

    while (peak.floatValue > 0.0f || levelProvider() > 0.0f) {
        withFrameNanos { _ ->
            val nowMs = System.currentTimeMillis()
            val frameDeltaMs = (nowMs - lastFrameTimeMs).coerceIn(0L, MAX_FRAME_DELTA_MS)
            val dtSec = frameDeltaMs.toFloat() / MILLIS_PER_SECOND
            lastFrameTimeMs = nowMs
            val target = levelProvider()
            var level = peak.floatValue

            if (target >= level) {
                level = target
                holdUntilMs = nowMs + PEAK_HOLD_DURATION_MS
            } else if (nowMs > holdUntilMs) {
                val alpha = 1.0f - exp(-dtSec / PEAK_DECAY_TIME_CONSTANT_SEC)
                val expDecay = (level - target) * alpha
                val linearDecay = dtSec * PEAK_MIN_DECAY_PER_SECOND
                level = max(target, level - max(expDecay, linearDecay))
            }

            if (level <= SILENCE_PEAK_THRESHOLD && target <= SILENCE_PEAK_THRESHOLD) {
                level = 0.0f
            }

            peak.floatValue = level
        }
    }
}

/** The colour of a peak needle at this level: green, then amber and red towards the top of the scale. */
fun peakNeedleColor(peakLevel: Float): Color {
    return when {
        peakLevel >= PEAK_NEEDLE_CLIP_THRESHOLD -> MeterClipColor
        peakLevel >= PEAK_NEEDLE_WARNING_THRESHOLD -> MeterWarningColor
        else -> SproutGreenBright
    }
}

@Composable
private fun ChannelMeterBar(
    normalizedLevel: Float,
    isClipping: Boolean,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    /** Fills from the left instead of from the bottom. */
    isHorizontal: Boolean = false
) {
    var displayedLevel by remember { mutableFloatStateOf(0.0f) }
    val peakLevel by rememberPeakHold(normalizedLevel, isActive)
    val currentLevel by rememberUpdatedState(normalizedLevel)
    val activeState by rememberUpdatedState(isActive)

    val shouldAnimate = activeState && (currentLevel > 0.0f || displayedLevel > 0.0f)

    LaunchedEffect(shouldAnimate) {
        if (shouldAnimate) {
            var lastFrameTimeMs = System.currentTimeMillis()

            while (activeState && (displayedLevel > 0.0f || currentLevel > 0.0f)) {
                withFrameNanos { _ ->
                    val nowMs = System.currentTimeMillis()
                    val frameDeltaMs = (nowMs - lastFrameTimeMs).coerceIn(0L, MAX_FRAME_DELTA_MS)
                    val dtSec = frameDeltaMs.toFloat() / MILLIS_PER_SECOND
                    lastFrameTimeMs = nowMs
                    val target = currentLevel

                    // Smooth follower for the main bar (instant attack, fluid 60/120Hz decay)
                    if (target >= displayedLevel) {
                        displayedLevel = target
                    } else {
                        val barAlpha = 1.0f - exp(-dtSec / MAIN_BAR_DECAY_TIME_CONSTANT_SEC)
                        val barDelta = max((displayedLevel - target) * barAlpha, dtSec * MAIN_BAR_MIN_DECAY_PER_SEC)
                        displayedLevel = max(target, displayedLevel - barDelta)
                    }

                    if (displayedLevel <= SILENCE_PEAK_THRESHOLD && target <= SILENCE_PEAK_THRESHOLD) {
                        displayedLevel = 0.0f
                    }
                }
            }
        } else {
            displayedLevel = 0.0f
        }
    }

    Canvas(modifier = modifier) {
        if (isHorizontal) {
            drawHorizontalMeter(displayedLevel, peakLevel, isClipping)

            return@Canvas
        }

        val totalHeight = size.height
        val barWidth = size.width
        val fillHeight = totalHeight * displayedLevel.coerceIn(0.0f, 1.0f)
        val fillTop = totalHeight - fillHeight

        // Background Track
        drawRoundRect(
            color = MeterTrackBackground,
            size = size,
            cornerRadius = CornerRadius(2f, 2f)
        )

        // Active Level with Studio 3-tier Color Gradient
        if (fillHeight > 0f) {
            val gradientBrush = Brush.verticalGradient(
                VERTICAL_STOP_CLIP_TOP to MeterClipColor,
                VERTICAL_STOP_CLIP_BOTTOM to MeterClipColor,
                VERTICAL_STOP_WARNING_TOP to MeterWarningColor,
                VERTICAL_STOP_WARNING_BOTTOM to MeterWarningColor,
                VERTICAL_STOP_NORMAL_TOP to MeterNormalColor,
                VERTICAL_STOP_NORMAL_BOTTOM to MeterNormalColor.copy(alpha = METER_NORMAL_FADED_ALPHA),
                startY = 0f,
                endY = totalHeight
            )

            drawRoundRect(
                brush = gradientBrush,
                topLeft = Offset(0f, fillTop),
                size = Size(barWidth, fillHeight),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }

        // Floating Peak-Hold Needle
        if (peakLevel > SILENCE_PEAK_THRESHOLD) {
            val needleY = totalHeight - (totalHeight * peakLevel.coerceIn(NORM_MIN, NORM_MAX))
            val needleHeightPx = PEAK_NEEDLE_SIZE_DP.toPx()
            val needleTop = (needleY - (needleHeightPx * NEEDLE_CENTER_OFFSET_MULTIPLIER))
                .coerceIn(0.0f, totalHeight - needleHeightPx)

            val needleColor = peakNeedleColor(peakLevel)

            drawRoundRect(
                color = needleColor,
                topLeft = Offset(0.0f, needleTop),
                size = Size(barWidth, needleHeightPx),
                cornerRadius = CornerRadius(NEEDLE_CORNER_RADIUS_PX, NEEDLE_CORNER_RADIUS_PX)
            )
        }

        // Top Clip Indicator LED dot
        if (isClipping) {
            drawRoundRect(
                color = MeterClipColor,
                topLeft = Offset(0f, 0f),
                size = Size(barWidth, 3.dp.toPx()),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
        }
    }
}


/** A meter filling from the left: the same colour zones and peak needle as the vertical one. */
private fun DrawScope.drawHorizontalMeter(displayedLevel: Float, peakLevel: Float, isClipping: Boolean) {
    val totalWidth = size.width
    val barHeight = size.height
    val fillWidth = totalWidth * displayedLevel.coerceIn(0.0f, 1.0f)
    val corner = CornerRadius(barHeight / 2, barHeight / 2)

    // A faint track, not a black one: an idle meter stays quiet
    drawRoundRect(
        color = StudioPanelBorder.copy(alpha = HORIZONTAL_METER_TRACK_ALPHA),
        size = size,
        cornerRadius = corner
    )

    if (fillWidth > 0f) {
        val gradientBrush = Brush.horizontalGradient(
            0.0f to MeterNormalColor.copy(alpha = METER_NORMAL_FADED_ALPHA),
            (1.0f - VERTICAL_STOP_NORMAL_TOP) to MeterNormalColor,
            (1.0f - VERTICAL_STOP_WARNING_BOTTOM) to MeterWarningColor,
            (1.0f - VERTICAL_STOP_WARNING_TOP) to MeterWarningColor,
            (1.0f - VERTICAL_STOP_CLIP_BOTTOM) to MeterClipColor,
            1.0f to MeterClipColor,
            startX = 0f,
            endX = totalWidth
        )

        drawRoundRect(
            brush = gradientBrush,
            size = Size(fillWidth, barHeight),
            cornerRadius = corner
        )
    }

    if (peakLevel > SILENCE_PEAK_THRESHOLD) {
        val needleWidthPx = PEAK_NEEDLE_SIZE_DP.toPx()
        val needleX = (totalWidth * peakLevel.coerceIn(NORM_MIN, NORM_MAX) - needleWidthPx * NEEDLE_CENTER_OFFSET_MULTIPLIER)
            .coerceIn(0.0f, totalWidth - needleWidthPx)

        drawRoundRect(
            color = peakNeedleColor(peakLevel),
            topLeft = Offset(needleX, 0.0f),
            size = Size(needleWidthPx, barHeight),
            cornerRadius = CornerRadius(NEEDLE_CORNER_RADIUS_PX, NEEDLE_CORNER_RADIUS_PX)
        )
    }

    if (isClipping) {
        drawRoundRect(
            color = MeterClipColor,
            topLeft = Offset(totalWidth - barHeight, 0f),
            size = Size(barHeight, barHeight),
            cornerRadius = corner
        )
    }
}

/**
 * Both channels of a slot's output as two thin bars, one above the other. Drawn empty (just the
 * tracks) while nothing plays through the slot.
 */
@Composable
fun SlotStereoLevelBar(
    levelLeft: Float,
    levelRight: Float,
    isBypassed: Boolean,
    isProcessing: Boolean,
    modifier: Modifier = Modifier,
    barHeight: Dp = STEREO_BAR_HEIGHT,
    barSpacing: Dp = STEREO_BAR_SPACING
) {
    val isMeterActive = isProcessing && !isBypassed

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(barSpacing)
    ) {
        listOf(levelLeft, levelRight).forEach { level ->
            ChannelMeterBar(
                normalizedLevel = if (isMeterActive) {
                    amplitudeToNormalizedLevel(level)
                } else {
                    0.0f
                },
                isClipping = isMeterActive && level >= CLIP_AMPLITUDE_THRESHOLD,
                isActive = isMeterActive,
                isHorizontal = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
            )
        }
    }
}
