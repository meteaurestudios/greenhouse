package org.androidaudioplugin.greenhouse.ui.screens.rack

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.StrokeCap
import org.androidaudioplugin.greenhouse.ui.components.PianoKeysIcon
import org.androidaudioplugin.greenhouse.ui.components.SILENCE_PEAK_THRESHOLD
import org.androidaudioplugin.greenhouse.ui.components.amplitudeToNormalizedLevel
import org.androidaudioplugin.greenhouse.ui.components.onTapOutside
import org.androidaudioplugin.greenhouse.ui.components.peakNeedleColor
import org.androidaudioplugin.greenhouse.ui.components.rememberPeakHold
import org.androidaudioplugin.greenhouse.ui.theme.MeterClipColor
import org.androidaudioplugin.greenhouse.ui.theme.MeterNormalColor
import org.androidaudioplugin.greenhouse.ui.theme.MeterWarningColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.androidaudioplugin.greenhouse.ui.RackSlotData
import org.androidaudioplugin.greenhouse.ui.SlotLevel
import org.androidaudioplugin.greenhouse.ui.StudioRackViewMode
import org.androidaudioplugin.greenhouse.ui.theme.DangerRed
import org.androidaudioplugin.greenhouse.ui.theme.SignalGreen
import org.androidaudioplugin.greenhouse.ui.theme.StudioPanelBorder
import org.androidaudioplugin.greenhouse.ui.theme.StudioSurface
import org.androidaudioplugin.greenhouse.ui.theme.StudioSurfaceElevated
import org.androidaudioplugin.greenhouse.ui.theme.StudioSurfaceVariant
import org.androidaudioplugin.greenhouse.ui.theme.StudioTile
import org.androidaudioplugin.greenhouse.ui.theme.StudioTileSelected
import org.androidaudioplugin.greenhouse.ui.theme.TextMuted
import org.androidaudioplugin.greenhouse.ui.theme.TextPrimary
import org.androidaudioplugin.greenhouse.ui.theme.TextSecondary
import org.androidaudioplugin.greenhouse.ui.theme.WarningOrange
import org.androidaudioplugin.greenhouse.ui.theme.slotAccentColor
import kotlin.math.cos
import kotlin.math.sin

// The rack: a header band holding the app bar and the signal path, and under it the selected slot's body
private val BORDER_WIDTH = 1.dp
// The header's content is inset like the bar's own (BANNER_PADDING_HORIZONTAL), so it all lines up
private val DECK_HORIZONTAL_PADDING = 6.dp
private val DECK_PATH_INSET = 10.dp
private val DECK_BAR_TO_PATH_SPACING = 10.dp
// Up to this many slots share the header's width; more scroll sideways, with connectors of a fixed width
private const val FITTING_SLOT_COUNT = 3
private val PANEL_PADDING = 12.dp
// Less above than around: the buttons' own touch areas already give the header air
private val PANEL_TOP_PADDING = 6.dp
private val PANEL_SPACING = 8.dp

// The signal path: a lighter chip per slot, joined by connectors
private val CHIP_HEIGHT = 50.dp
private val EMPTY_CHIP_DASH = 4.dp
private val EMPTY_CHIP_SELECTED_BORDER_WIDTH = 1.5.dp
private val CHIP_SCROLLING_WIDTH = 112.dp
private val CHIP_CORNER_RADIUS = 14.dp
private val CHIP_HORIZONTAL_PADDING = 8.dp
private val CHIP_CONTENT_SPACING = 7.dp
private val CHIP_NAME_FONT_SIZE = 11.sp
private val CHIP_NAME_LINE_HEIGHT = 13.sp
private const val CHIP_NAME_MAX_LINES = 2
private const val CHIP_BYPASSED_ALPHA = 0.5f
// The line in the slot's colour along the bottom of the selected chip
private val SELECTION_LINE_HEIGHT = 3.dp
private val SELECTION_LINE_INSET = 20.dp

// The icon with its level: the icon in a circle, and around it a round gauge that sweeps with the signal
private val GAUGE_SIZE = 38.dp
private val GAUGE_STROKE = 2.5.dp
private val GAUGE_ICON_CIRCLE_SIZE = 28.dp
private val GAUGE_ICON_SIZE = 15.dp
private val GAUGE_KEYS_SIZE = 16.dp
private const val GAUGE_START_ANGLE = 135f
private const val FULL_CIRCLE_DEGREES = 360f
// Where the colours sit on the scale: green up to here, fully amber here, red at the top
private const val GAUGE_GREEN_UNTIL = 0.45f
private const val GAUGE_AMBER_AT = 0.75f
private const val GAUGE_SWEEP_ANGLE = 270f
private const val GAUGE_TRACK_ALPHA = 0.5f
// The peak marker: a bead riding the ring, no wider than it
private val GAUGE_PEAK_DOT_RADIUS = 1.25.dp
private const val GAUGE_ATTACK_MS = 50

// The connector between two chips: a dot, a chevron and a dot, lit while signal flows
private val CONNECTOR_WIDTH = 18.dp
private val CONNECTOR_DOT_SIZE = 3.dp
private val CONNECTOR_CHEVRON_SIZE = 12.dp
private val CONNECTOR_SPACING = 2.dp
private val HEADER_BOTTOM_PADDING = 10.dp

// The view switch: a quiet track of buttons, the shown view raised and named in it
private val SWITCH_CORNER_RADIUS = 12.dp
private val SWITCH_PADDING = 3.dp
private const val UNAVAILABLE_VIEW_ALPHA = 0.35f
private val DEVICE_BAR_HEIGHT = 36.dp
private val BAR_DIVIDER_HEIGHT = 16.dp
private const val BAR_DIVIDER_ALPHA = 0.7f
private val HEADER_TO_VIEWS_GAP = 4.dp
private val DEVICE_BAR_PADDING = 12.dp
private val DEVICE_BAR_GAP = 6.dp
private const val HEADER_SIDE_WEIGHT = 1f
private const val HEADER_NAME_WEIGHT = 1.4f
private val SWITCH_SEGMENT_SIZE = 33.dp
private val SWITCH_SEGMENT_CORNER_RADIUS = 9.dp
private val SWITCH_SEGMENT_SPACING = 2.dp
private val SWITCH_SEGMENT_PADDING = 12.dp
// What is left of it on a narrow screen, so the views can still keep Plugin UI centred
private val SWITCH_SEGMENT_MIN_PADDING = 4.dp
private val SWITCH_ICON_SPACING = 6.dp
private val SWITCH_ICON_SIZE = 15.dp
private val SWITCH_FONT_SIZE = 12.sp

// Touch targets: close to the 48dp Android recommends, within what the vertical space allows
private val ACTION_SIZE = 44.dp
private val BYPASS_CORNER_RADIUS = 8.dp
private val BYPASS_ICON_SIZE = 16.dp
private val BYPASS_NAME_SPACING = 5.dp
private val REMOVE_BUTTON_HEIGHT = 32.dp
private val REMOVE_BUTTON_PADDING = 12.dp
private val REMOVE_TOUCH_PADDING = 4.dp
private val REMOVE_TOUCH_CORNER_RADIUS = 16.dp
private val REMOVE_ICON_SPACING = 4.dp
private val REMOVE_ICON_SIZE = 14.dp
private val REMOVE_FONT_SIZE = 11.sp
private val ACTION_ICON_SIZE = 22.dp

private val LOADING_STROKE_WIDTH = 2.dp

private val STATUS_FONT_SIZE = 10.sp
private val NAME_FONT_SIZE = 12.sp
private val STATUS_TEXT_SIZE = 11.sp
private const val STATUS_WIDEST_TEXT = "DSP 100%"
private const val TABULAR_DIGITS = "tnum"
private val STATUS_DOT_SIZE = 6.dp
private val STATUS_DOT_SPACING = 6.dp
private const val STATUS_DOT_IDLE_ALPHA = 0.6f
private val HEADER_LINE_SPACING = 0.dp
private val HEADER_CONTENT_SPACING = 8.dp
private val CRASHED_CORNER_RADIUS = 4.dp
private val CRASHED_ICON_SIZE = 10.dp
private val CRASHED_HORIZONTAL_PADDING = 4.dp
private val CRASHED_VERTICAL_PADDING = 1.dp
private val CRASHED_CONTENT_SPACING = 3.dp
private val CRASHED_LETTER_SPACING = 0.5.sp
private const val CRASHED_FILL_ALPHA = 0.15f

/** A short label of a slot's role, for its chip while it is empty. */
private fun slotShortLabel(slotIndex: Int): String {
    return if (slotIndex == 0) {
        "Inst"
    } else {
        "FX $slotIndex"
    }
}

/** The label of a slot's role. */
private fun slotLabel(slotIndex: Int): String {
    return if (slotIndex == 0) {
        "Instrument"
    } else {
        "Effect $slotIndex"
    }
}

private fun slotIcon(slotIndex: Int): ImageVector {
    return if (slotIndex == 0) {
        Icons.Default.Piano
    } else {
        Icons.Default.GraphicEq
    }
}

private fun modeIcon(mode: StudioRackViewMode): ImageVector {
    return when (mode) {
        StudioRackViewMode.PARAMETERS -> {
            Icons.Default.Tune
        }

        StudioRackViewMode.NATIVE_SURFACE -> {
            Icons.Default.WebAsset
        }

        StudioRackViewMode.PRESETS -> {
            Icons.Default.Bookmark
        }
    }
}

/**
 * The signal chain as a rack: a header band with the app bar and, under it, the signal path (a node per
 * slot, in signal order, joined by connectors that carry each stage's level on to the next, and to the
 * output), then the selected slot's body, across the full width.
 */
@Composable
fun SlotRack(
    slots: List<RackSlotData>,
    activeSlotIndex: Int,
    isProcessing: Boolean,
    slotCpuLoadsProvider: () -> List<Float>,
    slotInvalidOutputProvider: () -> List<Boolean>,
    slotLevelsProvider: () -> List<SlotLevel>,
    currentMode: StudioRackViewMode,
    onModeSelected: (StudioRackViewMode) -> Unit,
    onSelectSlot: (Int) -> Unit,
    onToggleBypass: (Int) -> Unit,
    onUnloadSlot: (Int) -> Unit,
    onReloadSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** The status bar's height: the header band runs up under it, in its own colour. */
    topInset: Dp = 0.dp,
    /** The app bar, at the top of the header band above the signal path. */
    header: @Composable () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val slotCpuLoads = slotCpuLoadsProvider()
    val slotInvalidOutput = slotInvalidOutputProvider()
    val slotLevels = slotLevelsProvider()
    val activeSlot = slots.firstOrNull { it.index == activeSlotIndex } ?: slots.first()
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val isScrolling = slots.size > FITTING_SLOT_COUNT

    // More slots than fit: the path scrolls sideways, the selected node kept in view
    LaunchedEffect(activeSlot.index, isScrolling) {
        if (isScrolling) {
            val position = slots.indexOfFirst { it.index == activeSlot.index }.coerceAtLeast(0)
            val step = with(density) { (CHIP_SCROLLING_WIDTH + CONNECTOR_WIDTH).roundToPx() }

            scrollState.animateScrollTo(position * step)
        }
    }

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { drawHeaderBand() }
                .padding(start = DECK_HORIZONTAL_PADDING, end = DECK_HORIZONTAL_PADDING, top = topInset)
        ) {
            header()

            Spacer(modifier = Modifier.height(DECK_BAR_TO_PATH_SPACING))

            SignalPath(
                slots = slots,
                activeSlotIndex = activeSlot.index,
                isProcessing = isProcessing,
                slotLevels = slotLevels,
                isScrolling = isScrolling,
                scrollState = scrollState,
                onSelectSlot = onSelectSlot
            )

            Spacer(modifier = Modifier.height(HEADER_BOTTOM_PADDING))
        }

        SlotPanel(
            slot = activeSlot,
            isProcessing = isProcessing,
            cpuLoad = slotCpuLoads.getOrNull(activeSlot.index) ?: 0f,
            hasInvalidOutput = slotInvalidOutput.getOrNull(activeSlot.index) == true,
            currentMode = currentMode,
            onModeSelected = onModeSelected,
            onToggleBypass = { onToggleBypass(activeSlot.index) },
            onUnload = { onUnloadSlot(activeSlot.index) },
            onReload = { onReloadSlot(activeSlot.index) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            content = content
        )
    }
}

/**
 * The slots as a signal path: a small node for each, in order, joined by connectors that light up while
 * the signal flows.
 */
@Composable
private fun SignalPath(
    slots: List<RackSlotData>,
    activeSlotIndex: Int,
    isProcessing: Boolean,
    slotLevels: List<SlotLevel>,
    isScrolling: Boolean,
    scrollState: ScrollState,
    onSelectSlot: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isScrolling) {
                    Modifier.horizontalScroll(scrollState)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = DECK_PATH_INSET),
        verticalAlignment = Alignment.CenterVertically
    ) {
        slots.forEachIndexed { index, slot ->
            SlotNode(
                slot = slot,
                isSelected = slot.index == activeSlotIndex,
                isProcessing = isProcessing,
                level = slotLevels.getOrNull(slot.index) ?: SlotLevel(),
                onSelect = { onSelectSlot(slot.index) },
                modifier = if (isScrolling) {
                    Modifier.width(CHIP_SCROLLING_WIDTH)
                } else {
                    Modifier.weight(1f)
                }
            )

            if (index < slots.lastIndex) {
                // The signal goes on from the last active stage, through any empty slot
                val source = slots.take(index + 1).lastOrNull { it.device != null && !it.isBypassed }

                SignalConnector(
                    isActive = isProcessing && source != null,
                    color = slotAccentColor(source?.index ?: slot.index)
                )
            }
        }
    }
}

/**
 * A slot's chip: its icon with a round level gauge around it, and the device's name (or the slot's role
 * while it is empty). The selected one is lighter, with a line in the slot's colour along its bottom.
 */
@Composable
private fun SlotNode(
    slot: RackSlotData,
    isSelected: Boolean,
    isProcessing: Boolean,
    level: SlotLevel,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = slotAccentColor(slot.index)
    val isLoaded = slot.device != null
    val isEmpty = !isLoaded && !slot.isLoading

    Row(
        modifier = modifier
            .height(CHIP_HEIGHT)
            .clip(RoundedCornerShape(CHIP_CORNER_RADIUS))
            .background(
                when {
                    isSelected -> StudioTileSelected
                    // An empty slot is only an outline, so it reads as a place to fill, not a plugin
                    isEmpty -> Color.Transparent
                    else -> StudioTile
                }
            )
            .drawBehind {
                if (isEmpty) {
                    // Thicker and brighter while selected
                    val stroke = if (isSelected) {
                        EMPTY_CHIP_SELECTED_BORDER_WIDTH.toPx()
                    } else {
                        BORDER_WIDTH.toPx()
                    }
                    val dash = EMPTY_CHIP_DASH.toPx()

                    drawRoundRect(
                        // Brighter while selected
                        color = if (isSelected) {
                            TextMuted
                        } else {
                            StudioPanelBorder
                        },
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(CHIP_CORNER_RADIUS.toPx()),
                        style = Stroke(
                            width = stroke,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))
                        )
                    )
                }

                if (isSelected) {
                    val lineHeight = SELECTION_LINE_HEIGHT.toPx()
                    val inset = SELECTION_LINE_INSET.toPx()

                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(inset, size.height - lineHeight),
                        size = Size(size.width - 2 * inset, lineHeight),
                        cornerRadius = CornerRadius(lineHeight / 2, lineHeight / 2)
                    )
                }
            }
            .clickable(onClick = onSelect)
            .padding(horizontal = CHIP_HORIZONTAL_PADDING),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CHIP_CONTENT_SPACING)
    ) {
        LevelIcon(
            slot = slot,
            accent = accent,
            isActive = isProcessing && isLoaded && !slot.isBypassed,
            level = level
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = when {
                    slot.isLoading -> slot.loadingPluginName ?: "Loading…"
                    isLoaded -> slot.deviceInfo?.displayName ?: ""
                    else -> slotShortLabel(slot.index)
                },
                fontSize = CHIP_NAME_FONT_SIZE,
                fontWeight = if (isLoaded) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Normal
                },
                color = when {
                    slot.isCrashed -> DangerRed
                    isLoaded && isSelected -> TextPrimary
                    isLoaded -> TextSecondary
                    isSelected -> TextSecondary
                    else -> TextMuted
                },
                // A long name wraps onto a second line before it is cut
                maxLines = CHIP_NAME_MAX_LINES,
                lineHeight = CHIP_NAME_LINE_HEIGHT,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * The slot's icon in a circle, with a round gauge around it: an arc that sweeps with the signal's level,
 * green, then amber and red towards the top of the scale. Just its faint track while nothing plays.
 */
@Composable
private fun LevelIcon(
    slot: RackSlotData,
    accent: Color,
    isActive: Boolean,
    level: SlotLevel
) {
    val isLoaded = slot.device != null
    val target = if (isActive) {
        amplitudeToNormalizedLevel(maxOf(level.left, level.right))
    } else {
        0f
    }
    // Quick to rise, a little slower to fall
    val normalized by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = GAUGE_ATTACK_MS),
        label = "gaugeLevel"
    )
    // The peak marker on the arc: where the signal peaked last, held a moment before it falls back
    val peak by rememberPeakHold(target, isActive)

    Box(
        modifier = Modifier
            .size(GAUGE_SIZE)
            .drawBehind {
                // A bypassed slot's ring fades; the power symbol in its disc stays at full strength
                val ringAlpha = if (slot.isBypassed) {
                    CHIP_BYPASSED_ALPHA
                } else {
                    1f
                }
                val stroke = GAUGE_STROKE.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(inset, inset)
                val level = normalized.coerceIn(0f, 1f)
                // The scale's colours fade into each other along the arc, so a higher level reaches
                // further into amber and red; as fractions of the full circle the arc spans this much
                val arcFraction = GAUGE_SWEEP_ANGLE / FULL_CIRCLE_DEGREES
                val levelBrush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0f to MeterNormalColor,
                        GAUGE_GREEN_UNTIL * arcFraction to MeterNormalColor,
                        GAUGE_AMBER_AT * arcFraction to MeterWarningColor,
                        arcFraction to MeterClipColor,
                        // The gradient wraps: the start's round cap reads its end, which is green, not red
                        1f to MeterNormalColor
                    ),
                    center = center
                )

                // Drawn from the start of the scale, turned to where the gauge begins
                rotate(degrees = GAUGE_START_ANGLE, pivot = center) {
                    drawArc(
                        color = StudioPanelBorder,
                        alpha = GAUGE_TRACK_ALPHA * ringAlpha,
                        startAngle = 0f,
                        sweepAngle = GAUGE_SWEEP_ANGLE,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    if (level > 0f) {
                        drawArc(
                            brush = levelBrush,
                            alpha = ringAlpha,
                            startAngle = 0f,
                            sweepAngle = GAUGE_SWEEP_ANGLE * level,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }

                    if (peak > SILENCE_PEAK_THRESHOLD) {
                        // A dot on the ring at the peak, in the rotated frame where the scale starts at 0 degrees
                        val peakAngle = Math.toRadians((GAUGE_SWEEP_ANGLE * peak.coerceIn(0f, 1f)).toDouble())
                        val ringRadius = arcSize.width / 2

                        drawCircle(
                            color = peakNeedleColor(peak),
                            radius = GAUGE_PEAK_DOT_RADIUS.toPx(),
                            center = center + Offset(cos(peakAngle).toFloat(), sin(peakAngle).toFloat()) * ringRadius,
                            alpha = ringAlpha
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(GAUGE_ICON_CIRCLE_SIZE)
                .clip(CircleShape)
                // A disc behind the icon, on every chip, selected or not
                .background(StudioSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (slot.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(GAUGE_ICON_SIZE),
                    color = accent,
                    strokeWidth = LOADING_STROKE_WIDTH
                )
            } else if (isLoaded && slot.isBypassed) {
                // A bypassed slot shows the power-off symbol in place of its icon
                Icon(
                    imageVector = Icons.Default.PowerSettingsNew,
                    contentDescription = "Bypassed",
                    tint = DangerRed,
                    modifier = Modifier.size(GAUGE_ICON_SIZE)
                )
            } else if (slot.index == 0) {
                // The instrument's keyboard: filled white keys
                PianoKeysIcon(modifier = Modifier.size(GAUGE_KEYS_SIZE))
            } else {
                Icon(
                    imageVector = slotIcon(slot.index),
                    contentDescription = slotLabel(slot.index),
                    tint = if (isLoaded) {
                        accent
                    } else {
                        TextMuted
                    },
                    modifier = Modifier.size(GAUGE_ICON_SIZE)
                )
            }
        }
    }
}

/** The connector between two chips: a dot, a chevron and a dot, in the stage's colour while signal flows. */
@Composable
private fun SignalConnector(
    isActive: Boolean,
    color: Color
) {
    val tint = if (isActive) {
        color
    } else {
        StudioPanelBorder
    }

    Column(
        modifier = Modifier.width(CONNECTOR_WIDTH),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CONNECTOR_SPACING, Alignment.CenterVertically)
    ) {
        Box(
            modifier = Modifier
                .size(CONNECTOR_DOT_SIZE)
                .clip(CircleShape)
                .background(tint)
        )

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Signal flow",
            tint = tint,
            modifier = Modifier.size(CONNECTOR_CHEVRON_SIZE)
        )

        Box(
            modifier = Modifier
                .size(CONNECTOR_DOT_SIZE)
                .clip(CircleShape)
                .background(tint)
        )
    }
}

/** The header band behind the app bar and the signal path: the full width, with a hairline under it. */
private fun DrawScope.drawHeaderBand() {
    val stroke = BORDER_WIDTH.toPx()

    drawRect(StudioSurfaceVariant)
    drawRect(
        color = StudioPanelBorder,
        topLeft = Offset(0f, size.height - stroke),
        size = Size(size.width, stroke)
    )
}

/**
 * The selected slot's body: a line with the device's name (which is also its bypass switch), its status
 * and its remove button, a line with the switch between its views, and under them the view's content.
 */
@Composable
private fun SlotPanel(
    slot: RackSlotData,
    isProcessing: Boolean,
    cpuLoad: Float,
    hasInvalidOutput: Boolean,
    currentMode: StudioRackViewMode,
    onModeSelected: (StudioRackViewMode) -> Unit,
    onToggleBypass: () -> Unit,
    onUnload: () -> Unit,
    onReload: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val accent = slotAccentColor(slot.index)
    val isLoaded = slot.device != null
    // Like the sequencer's Clear: a first tap arms Remove, a second one removes the device. Another slot or
    // device, or a tap anywhere else, puts it back
    var isRemoveArmed by remember(slot.index, slot.device) { mutableStateOf(false) }

    // Across the full width: the controls get all of it
    Column(
        modifier = modifier
            .background(StudioSurface)
            // Nothing under the content: what scrolls runs down to the band's bottom edge, and the
            // scrolling lists keep their own end padding
            .padding(start = PANEL_PADDING, end = PANEL_PADDING, top = PANEL_TOP_PADDING),
        verticalArrangement = Arrangement.spacedBy(PANEL_SPACING)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(HEADER_LINE_SPACING)) {
            // The device's header line, then the switch between its views: the two are the same width and
            // close together, so the views read as belonging to the header
            if (isLoaded) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        // As wide as its widest part: the three views are of equal width, so the middle one
                        // (Plugin UI) stays centred whatever the labels are
                        modifier = Modifier.width(IntrinsicSize.Max),
                        verticalArrangement = Arrangement.spacedBy(HEADER_TO_VIEWS_GAP)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(DEVICE_BAR_HEIGHT),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // The name is centred; Remove and the reading sit either side of it, in halves of equal width
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            // An icon and a word, so it says what it does
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    // A tap anywhere else puts it back to Remove
                                    .onTapOutside(isEnabled = isRemoveArmed) { isRemoveArmed = false }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            if (isRemoveArmed) {
                                                onUnload()
                                            }

                                            isRemoveArmed = !isRemoveArmed
                                        }
                                    )
                                    .padding(horizontal = DEVICE_BAR_PADDING),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(REMOVE_ICON_SPACING)
                            ) {
                                val removeColor = if (isRemoveArmed) {
                                    DangerRed
                                } else {
                                    TextMuted
                                }

                                Icon(
                                    imageVector = Icons.Default.RemoveCircleOutline,
                                    contentDescription = null,
                                    tint = removeColor,
                                    modifier = Modifier.size(REMOVE_ICON_SIZE)
                                )

                                Text(
                                    text = if (isRemoveArmed) {
                                        "Confirm"
                                    } else {
                                        "Remove"
                                    },
                                    fontSize = REMOVE_FONT_SIZE,
                                    fontWeight = FontWeight.Medium,
                                    color = removeColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            BarDivider()
                            }

                            // The bypass switch and the name are one button: tap either to bypass the plugin
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onToggleBypass
                                    )
                                    .padding(horizontal = DEVICE_BAR_PADDING),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BYPASS_NAME_SPACING)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PowerSettingsNew,
                                    contentDescription = "Bypass",
                                    tint = if (slot.isBypassed) {
                                        DangerRed
                                    } else {
                                        SignalGreen
                                    },
                                    modifier = Modifier.size(BYPASS_ICON_SIZE)
                                )

                                Text(
                                    text = slot.deviceInfo?.displayName ?: "",
                                    fontSize = NAME_FONT_SIZE,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        slot.isCrashed -> DangerRed
                                        slot.isBypassed -> TextMuted
                                        else -> TextPrimary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            BarDivider()

                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    // While bypassed, the reading says so and a tap on it ends the bypass
                                    .clickable(
                                        enabled = slot.isBypassed,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onToggleBypass
                                    )
                                    .padding(horizontal = DEVICE_BAR_PADDING),
                                contentAlignment = Alignment.Center
                            ) {
                                SlotStatus(
                                    slot = slot,
                                    isProcessing = isProcessing,
                                    cpuLoad = cpuLoad,
                                    hasInvalidOutput = hasInvalidOutput,
                                    onReload = onReload
                                )
                            }
                            }
                        }

                        ModeSwitch(
                            modifier = Modifier.fillMaxWidth(),
                            slot = slot,
                            accent = accent,
                            currentMode = currentMode,
                            onModeSelected = onModeSelected
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            content = content
        )
    }
}

/** A fine vertical line between the parts of the device bar. */
@Composable
private fun BarDivider() {
    Box(
        modifier = Modifier
            .width(BORDER_WIDTH)
            .height(BAR_DIVIDER_HEIGHT)
            .background(StudioPanelBorder.copy(alpha = BAR_DIVIDER_ALPHA))
    )
}

/** What the slot's device is doing: its load, or why it is not processing. */
@Composable
private fun SlotStatus(
    slot: RackSlotData,
    isProcessing: Boolean,
    cpuLoad: Float,
    hasInvalidOutput: Boolean,
    onReload: () -> Unit
) {
    if (slot.isCrashed) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(CRASHED_CORNER_RADIUS))
                .background(DangerRed.copy(alpha = CRASHED_FILL_ALPHA))
                .clickable(onClick = onReload)
                .padding(horizontal = CRASHED_HORIZONTAL_PADDING, vertical = CRASHED_VERTICAL_PADDING),
            horizontalArrangement = Arrangement.spacedBy(CRASHED_CONTENT_SPACING),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Reload plugin",
                tint = DangerRed,
                modifier = Modifier.size(CRASHED_ICON_SIZE)
            )

            Text(
                text = "CRASHED",
                fontSize = STATUS_FONT_SIZE,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = CRASHED_LETTER_SPACING,
                color = DangerRed
            )
        }

        return
    }

    val statusText = when {
        slot.isBypassed -> "Bypassed"
        hasInvalidOutput -> "NaN/INF"
        isProcessing -> "DSP ${cpuLoad.toInt()}%"
        else -> "Active"
    }

    val statusColor = when {
        slot.isBypassed -> DangerRed
        hasInvalidOutput -> WarningOrange
        else -> TextMuted
    }

    // A small LED and the reading: lit while the device is processing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(STATUS_DOT_SPACING)
    ) {
        Box(
            modifier = Modifier
                .size(STATUS_DOT_SIZE)
                .clip(CircleShape)
                .background(
                    when {
                        // Bypassed: no LED, but its room is kept so the header's width does not change
                        slot.isBypassed -> Color.Transparent
                        isProcessing && !hasInvalidOutput -> SignalGreen
                        else -> statusColor.copy(alpha = STATUS_DOT_IDLE_ALPHA)
                    }
                )
        )

        // The reading takes the room of its widest value, with digits of equal width, so the header
        // around it does not shift as the number gains or loses a digit
        Box(contentAlignment = Alignment.CenterStart) {
            Text(
                text = STATUS_WIDEST_TEXT,
                fontSize = STATUS_TEXT_SIZE,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = TABULAR_DIGITS),
                color = Color.Transparent,
                maxLines = 1,
                softWrap = false
            )

            Text(
                text = statusText,
                fontSize = STATUS_TEXT_SIZE,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = TABULAR_DIGITS),
                color = statusColor,
                maxLines = 1,
                softWrap = false,
                // Without its LED the text takes the LED's place, keeping the same margin from the divider
                modifier = if (slot.isBypassed) {
                    Modifier.offset(x = -(STATUS_DOT_SIZE + STATUS_DOT_SPACING))
                } else {
                    Modifier
                }
            )
        }
    }
}

/**
 * The views of the slot's device (parameters, plugin UI, presets) as buttons on one shared track: each
 * named, the one shown raised. A device with a single view needs no switch.
 */
@Composable
private fun ModeSwitch(
    modifier: Modifier = Modifier,
    slot: RackSlotData,
    accent: Color,
    currentMode: StudioRackViewMode,
    onModeSelected: (StudioRackViewMode) -> Unit
) {
    // Every view is always there, so the switch keeps its shape; one the device lacks is greyed out
    val modes = listOf(
        StudioRackViewMode.PARAMETERS,
        StudioRackViewMode.NATIVE_SURFACE,
        StudioRackViewMode.PRESETS
    )

    if (slot.device == null || slot.isLoading) {
        return
    }

    val density = LocalDensity.current
    val measurePolicy = remember(density) {
        with(density) {
            SwitchSegmentsMeasurePolicy(
                spacingPx = SWITCH_SEGMENT_SPACING.roundToPx(),
                paddingPx = SWITCH_SEGMENT_PADDING.roundToPx(),
                minPaddingPx = SWITCH_SEGMENT_MIN_PADDING.roundToPx()
            )
        }
    }

    Layout(
        modifier = modifier
            .clip(RoundedCornerShape(SWITCH_CORNER_RADIUS))
            .background(StudioSurfaceVariant)
            .padding(SWITCH_PADDING),
        measurePolicy = measurePolicy,
        content = {
            modes.forEach { mode ->
                val isActive = currentMode == mode
                val isAvailable = when (mode) {
                    StudioRackViewMode.NATIVE_SURFACE -> slot.hasCustomUi
                    StudioRackViewMode.PRESETS -> slot.presetCount > 1
                    else -> true
                }

                // Every view is named; the one shown is raised
                Row(
                    modifier = Modifier
                        .height(SWITCH_SEGMENT_SIZE)
                        .widthIn(min = SWITCH_SEGMENT_SIZE)
                        .clip(RoundedCornerShape(SWITCH_SEGMENT_CORNER_RADIUS))
                        .background(
                            if (isActive) {
                                StudioSurfaceElevated
                            } else {
                                Color.Transparent
                            }
                        )
                        .alpha(
                            if (isAvailable) {
                                1f
                            } else {
                                UNAVAILABLE_VIEW_ALPHA
                            }
                        )
                        .clickable(
                            enabled = isAvailable,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onModeSelected(mode) }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SWITCH_ICON_SPACING, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = modeIcon(mode),
                        contentDescription = mode.title,
                        tint = if (isActive) {
                            accent
                        } else {
                            TextMuted
                        },
                        modifier = Modifier.size(SWITCH_ICON_SIZE)
                    )

                    Text(
                        text = if (mode == StudioRackViewMode.PRESETS && isAvailable) {
                            "${mode.title} · ${slot.presetCount}"
                        } else {
                            mode.title
                        },
                        fontSize = SWITCH_FONT_SIZE,
                        fontWeight = FontWeight.Medium,
                        color = if (isActive) {
                            TextPrimary
                        } else {
                            TextSecondary
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    )
}

/**
 * Lays the view switch's segments out in a row, each with its label centred and [paddingPx] on either side.
 * They are of equal width, as wide as the widest, when that fits. On a narrower screen each is as wide as its
 * label or its mirror's on the other side, whichever is wider, and they share what is left, so the middle one
 * stays centred: the padding shrinks first, down to [minPaddingPx]. Only when that does not fit does each keep
 * just its own label's room, and when even that does not, they are narrowed in proportion.
 */
private class SwitchSegmentsMeasurePolicy(
    private val spacingPx: Int,
    private val paddingPx: Int,
    private val minPaddingPx: Int
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val count = measurables.size

        if (count == 0) {
            return layout(constraints.minWidth, constraints.minHeight) {}
        }

        val totalSpacing = spacingPx * (count - 1)
        // What each label (with its icon) needs, without the padding
        val contentWidths = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val widest = contentWidths.max()
        val available = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - totalSpacing).coerceAtLeast(0)
        } else {
            Int.MAX_VALUE
        }
        val wanted = (constraints.minWidth - totalSpacing).coerceAtLeast(0)
        val minPaddingTotal = 2 * minPaddingPx * count
        // Each segment as wide as its mirror on the other side, so the middle one stays centred
        val mirroredWidths = contentWidths.mapIndexed { index, width -> maxOf(width, contentWidths[count - 1 - index]) }
        val mirroredTotal = mirroredWidths.sum()
        val contentTotal = contentWidths.sum()

        val widths = if ((widest + 2L * paddingPx) * count <= available) {
            // Equal widths, stretched to fill the width the switch is given; what does not divide goes to the middle
            val equalWidths = List(count) { widest + 2 * paddingPx }
            sharedOut(equalWidths, (wanted - equalWidths.sum()).coerceAtLeast(0), keepsMirror = true)
        } else if (mirroredTotal.toLong() + minPaddingTotal <= available) {
            sharedOut(mirroredWidths, available - mirroredTotal, keepsMirror = true)
        } else if (contentTotal.toLong() + minPaddingTotal <= available) {
            sharedOut(contentWidths, available - contentTotal, keepsMirror = false)
        } else {
            val withPadding = contentWidths.map { it + 2 * minPaddingPx }
            val total = withPadding.sum()
            withPadding.map { width -> (width.toLong() * available / total).toInt() }
        }

        val placeables = measurables.mapIndexed { index, measurable ->
            measurable.measure(Constraints.fixedWidth(widths[index]).copy(maxHeight = constraints.maxHeight))
        }
        val width = (widths.sum() + totalSpacing).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = placeables.maxOf { it.height }.coerceIn(constraints.minHeight, constraints.maxHeight)

        return layout(width, height) {
            var x = 0

            placeables.forEach { placeable ->
                placeable.placeRelative(x, (height - placeable.height) / 2)
                x += placeable.width + spacingPx
            }
        }
    }

    /**
     * Adds [extra] to [widths] in equal shares. What does not divide goes to the middle when [keepsMirror],
     * so the sides stay alike, and else to the first segments.
     */
    private fun sharedOut(widths: List<Int>, extra: Int, keepsMirror: Boolean): List<Int> {
        val count = widths.size
        val share = extra / count
        val remainder = extra % count
        val middle = count / 2

        return widths.mapIndexed { index, width ->
            width + share + when {
                !keepsMirror -> if (index < remainder) {
                    1
                } else {
                    0
                }
                count % 2 == 1 && index == middle -> remainder
                count % 2 == 0 && (index == middle || index == middle - 1) -> remainder / 2
                else -> 0
            }
        }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        if (measurables.isEmpty()) {
            return 0
        }

        val widest = measurables.maxOf { it.maxIntrinsicWidth(height) }

        return (widest + 2 * paddingPx) * measurables.size + spacingPx * (measurables.size - 1)
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        if (measurables.isEmpty()) {
            return 0
        }

        return measurables.sumOf { it.minIntrinsicWidth(height) + 2 * minPaddingPx } + spacingPx * (measurables.size - 1)
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        return measurables.maxOfOrNull { it.maxIntrinsicHeight(Constraints.Infinity) } ?: 0
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        return measurables.maxOfOrNull { it.minIntrinsicHeight(Constraints.Infinity) } ?: 0
    }
}
