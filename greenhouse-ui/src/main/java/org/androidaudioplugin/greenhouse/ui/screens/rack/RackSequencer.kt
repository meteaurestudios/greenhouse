package org.androidaudioplugin.greenhouse.ui.screens.rack

import androidx.activity.compose.BackHandler
import androidx.compose.ui.window.PopupProperties
import org.androidaudioplugin.greenhouse.ui.components.HideNavigationBarInWindow
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.androidaudioplugin.greenhouse.core.MidiSequencer
import org.androidaudioplugin.greenhouse.core.TransportState
import org.androidaudioplugin.greenhouse.ui.HostViewModel
import org.androidaudioplugin.greenhouse.ui.components.CONTROL_CONTENT_SPACING
import org.androidaudioplugin.greenhouse.ui.components.CONTROL_DISABLED_ALPHA
import org.androidaudioplugin.greenhouse.ui.components.CONTROL_HEIGHT
import org.androidaudioplugin.greenhouse.ui.components.CONTROL_HORIZONTAL_PADDING
import org.androidaudioplugin.greenhouse.ui.components.CONTROL_ICON_SIZE
import org.androidaudioplugin.greenhouse.ui.components.CONTROL_LABEL_FONT_SIZE
import org.androidaudioplugin.greenhouse.ui.components.CONTROL_SHAPE
import org.androidaudioplugin.greenhouse.ui.components.CONTROL_SPACING
import org.androidaudioplugin.greenhouse.ui.components.LevelFader
import org.androidaudioplugin.greenhouse.ui.components.controlContentColor
import org.androidaudioplugin.greenhouse.ui.components.controlSurface
import org.androidaudioplugin.greenhouse.ui.components.pressScale
import org.androidaudioplugin.greenhouse.ui.components.toggleClickable
import org.androidaudioplugin.greenhouse.ui.components.formatLevelDb
import org.androidaudioplugin.greenhouse.ui.host.SequenceNote
import org.androidaudioplugin.greenhouse.ui.host.SequencerController
import org.androidaudioplugin.greenhouse.ui.host.SequencerController.Companion.formatBpm
import org.androidaudioplugin.greenhouse.ui.theme.*
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.withSign

private val SEQUENCER_CONTROL_SIZE = CONTROL_HEIGHT
private val TEMPO_BOX_HORIZONTAL_PADDING = CONTROL_CONTENT_SPACING
// Inside the keyboard panel, which pads it
private val STRIP_SPACING = CONTROL_SPACING
private val STRIP_LANE_HEIGHT = 74.dp
private val STRIP_BUTTON_HORIZONTAL_PADDING = CONTROL_HORIZONTAL_PADDING
private val STRIP_BUTTON_CONTENT_SPACING = CONTROL_CONTENT_SPACING
private val STRIP_DROPDOWN_MIN_WIDTH = 0.dp
private val STRIP_TEXT_SIZE = CONTROL_LABEL_FONT_SIZE
private val SEQUENCER_ICON_SIZE = CONTROL_ICON_SIZE
private val SEQUENCER_RECORD_DOT_SIZE = 10.dp
private const val IDLE_RECORD_DOT_ALPHA = 0.7f
private const val BLINK_PERIOD_MS = 500
private const val BLINK_MIN_ALPHA = 0.25f
// Notes are capsules as tall as their pitch row leaves room for
private val LANE_NOTE_MIN_HEIGHT = 4.dp
private val LANE_NOTE_MAX_HEIGHT = 9.dp
private val LANE_NOTE_ROW_GAP = 1.dp
private val LANE_VERTICAL_PADDING = 3.dp
private val LANE_RULER_HEIGHT = 16.dp
private val LANE_PLAYHEAD_WIDTH = 1.dp
private val LANE_PLAYHEAD_POINTER_WIDTH = 6.dp
private val LANE_PLAYHEAD_POINTER_HEIGHT = 4.5.dp
// A held note can start up to a poll ahead of the polled playhead: it is not held across the loop end
private const val HELD_NOTE_MAX_LEAD_TICKS = MidiSequencer.PPQ
private const val NANOS_PER_MINUTE = 60_000_000_000.0
// The drawn playhead eases towards the polled position: this share of the gap each frame. A larger
// gap than PLAYHEAD_SNAP_TICKS (a jump) is closed at once.
private const val PLAYHEAD_CORRECTION = 0.2
private const val PLAYHEAD_SNAP_TICKS = MidiSequencer.PPQ / 2
private val LANE_BAR_LINE_WIDTH = 1.dp
private val LANE_HINT_FONT_SIZE = 11.5.sp
private val LANE_HINT_PADDING = 4.dp
private val LANE_HINT_SPACING = 6.dp
private val LANE_HINT_DOT_SIZE = 7.dp
private val LANE_HINT_ICON_SIZE = 13.dp
private const val BAR_LINE_ALPHA = 0.5f
private const val BEAT_LINE_ALPHA = 0.2f
// Beat lines are drawn only while the lane shows this many bars or fewer
private const val MAX_BARS_WITH_BEAT_LINES = 4
private const val NUM_PITCH_GUIDES = 3
private const val LANE_ALTERNATE_BAR_ALPHA = 0.28f
private const val LANE_PITCH_GUIDE_ALPHA = 0.25f
private val LANE_HAIRLINE_WIDTH = 0.75.dp
// The ruler above the notes: its fill, baseline, bar numbers and the beat ticks
private const val LANE_RULER_FILL_ALPHA = 0.5f
private const val LANE_RULER_BASELINE_ALPHA = 0.8f
private const val LANE_RULER_TICK_ALPHA = 0.5f
private val LANE_RULER_LINE_WIDTH = 1.dp
private val LANE_RULER_TICK_HEIGHT = 3.dp
private val LANE_RULER_TEXT_SIZE = 8.5.sp
private const val LANE_RULER_TEXT_ALPHA = 0.85f
private val LANE_RULER_TEXT_INSET = 4.dp
private val LENGTH_DROPDOWN_ICON_SIZE = 13.dp
// Note opacity follows the velocity, down to this for the softest notes so they stay visible
private const val LANE_NOTE_MIN_ALPHA = 0.45f
private val SHEET_HORIZONTAL_PADDING = 20.dp
private val SHEET_BOTTOM_PADDING = 16.dp
private val SHEET_ROW_SPACING = 14.dp
// Material's handle has 22 dp above and below it: this one keeps the title close to the top
private val SHEET_DRAG_HANDLE_TOP_PADDING = 14.dp
private val SHEET_DRAG_HANDLE_BOTTOM_PADDING = 12.dp
private val SHEET_DRAG_HANDLE_WIDTH = 32.dp
private val SHEET_DRAG_HANDLE_HEIGHT = 4.dp
// The sheet's actions (clear, import, export) are taller than its settings, easier to hit
private val SETTINGS_LABEL_WIDTH = 76.dp
private val SETTINGS_PILL_SPACING = 6.dp
// Every control of the sheet has this height and this text size
private val SETTINGS_CONTROL_HEIGHT = 36.dp
private val SETTINGS_TEXT_SIZE = CONTROL_LABEL_FONT_SIZE
private val SETTINGS_ACTION_ICON_SIZE = 16.dp
private val SETTINGS_DROPDOWN_MIN_WIDTH = 104.dp
// The arrow icon has its own blank (about 5 dp) on each side of its glyph: less padding after it
// balances the value and the arrow against the borders
private val DROPDOWN_START_PADDING = 10.dp
private val DROPDOWN_END_PADDING = 4.dp
private val DROPDOWN_ARROW_SPACING = 2.dp
private val DROPDOWN_ICON_SPACING = 3.dp
// Room for the widest value ("+12.0 dB")
private val METRONOME_VALUE_WIDTH = 60.dp
// The tempo drag speeds up with the distance: 1 BPM per this at first, the drag raised to the
// acceleration, so about 200 dp covers the whole range
private val BPM_DRAG_DISTANCE_PER_BPM = 4.dp
private const val BPM_DRAG_ACCELERATION = 1.45f
private val BPM_STEP_WIDTH = 32.dp
private val BPM_FIELD_VALUE_WIDTH = 72.dp
// The whole tempo field, which the quantize dropdown matches
private val BPM_FIELD_WIDTH = BPM_STEP_WIDTH * 2 + BPM_FIELD_VALUE_WIDTH
private const val BPM_TEXT_MAX_LENGTH = 5
// A wide digit, to size the loop length's room
private const val LENGTH_RESERVED_DIGIT = '8'
private const val MIDI_FILE_EXTENSION = ".mid"
private val MIDI_IMPORT_MIME_TYPES = arrayOf(SequencerController.MIDI_FILE_MIME_TYPE, "audio/x-midi", "*/*")

private fun formatLength(lengthBars: Int): String {
    if (lengthBars == 1) {
        return "1 bar"
    }

    return "$lengthBars bars"
}

/** Filled surface of the sequencer controls, outlined only to show a [focus] such as typing. */
private fun Modifier.sequencerControl(
    background: Color = StudioSurfaceElevated,
    focus: Color? = null
): Modifier {
    val surface = controlSurface(background = background)

    if (focus == null) {
        return surface
    }

    return surface.border(1.dp, focus, CONTROL_SHAPE)
}

/**
 * Transport strip of the sequencer, under the keyboard header, on two rows. First play / stop,
 * record, the tempo, the loop length and undo. Then a read-only lane of the recorded notes with the
 * playhead. Tapping the tempo or the lane opens the settings.
 */
@Composable
fun SequencerStrip(viewModel: HostViewModel) {
    val sequencer = viewModel.sequencer
    val status = sequencer.status
    val settings = sequencer.settings
    val isRunning = sequencer.isRunning
    val isArmed = status.state == TransportState.ARMED
    val blinkAlpha = blinkAlpha(isArmed)
    // The hint stands alone on the lane: no grid under it
    val showHint = isArmed || (!sequencer.hasEvents && !isRunning)
    var showSettings by remember { mutableStateOf(false) }
    // Undo removes the highest take, also while it is being recorded
    val undoTake = remember(sequencer.notes) { sequencer.notes.maxOfOrNull { it.take } }
    val playheadTick = if (status.state == TransportState.PLAYING) {
        rememberPlayheadTick(sequencer)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(STRIP_SPACING)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(STRIP_SPACING)
        ) {
            // Play from the start / stop
            ToggleBox(
                isActive = isRunning,
                onClickLabel = if (isRunning) {
                    "Stop Sequence"
                } else {
                    "Play Sequence"
                },
                onClick = { sequencer.togglePlayback() },
                modifier = Modifier.size(SEQUENCER_CONTROL_SIZE)
            ) {
                Icon(
                    imageVector = if (isRunning) {
                        Icons.Default.Stop
                    } else {
                        Icons.Default.PlayArrow
                    },
                    contentDescription = if (isRunning) {
                        "Stop"
                    } else {
                        "Play"
                    },
                    modifier = Modifier.size(SEQUENCER_ICON_SIZE)
                )
            }

            // Record: arm / punch in, punch out
            ToggleBox(
                isActive = status.isRecording,
                activeColor = BerryRose,
                onClickLabel = "Record",
                onClick = { sequencer.toggleRecording() },
                modifier = Modifier.size(SEQUENCER_CONTROL_SIZE)
            ) {
                Box(
                    modifier = Modifier
                        .size(SEQUENCER_RECORD_DOT_SIZE)
                        .graphicsLayer {
                            if (isArmed) {
                                alpha = blinkAlpha.value
                            }
                        }
                        .clip(CircleShape)
                        .background(
                            if (status.isRecording || isArmed) {
                                BerryRose
                            } else {
                                BerryRose.copy(alpha = IDLE_RECORD_DOT_ALPHA)
                            }
                        )
                )
            }

            // Tempo
            TempoBox(
                bpm = settings.bpm,
                onClick = { showSettings = true },
                modifier = Modifier.weight(1f)
            )

            // Quantize on / off: the grid it snaps to is in the settings
            ToggleBox(
                isActive = settings.isQuantizing,
                onClickLabel = if (settings.isQuantizing) {
                    "Quantize Off"
                } else {
                    "Quantize On"
                },
                onClick = { sequencer.updateSettings { it.copy(isQuantizing = !it.isQuantizing) } },
                modifier = Modifier.size(SEQUENCER_CONTROL_SIZE)
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Quantize",
                    modifier = Modifier.size(SEQUENCER_ICON_SIZE)
                )
            }

            LengthDropdown(sequencer = sequencer)

            // Undo: always at hand. While recording, it discards what the take recorded so far.
            // In the color of the take it removes while the lane highlights one.
            ToggleBox(
                isActive = undoTake != null,
                activeColor = TangerineGlow,
                isEnabled = sequencer.hasEvents || status.isRecording,
                onClickLabel = "Undo Last Take",
                onClick = { sequencer.undoLastTake() },
                modifier = Modifier.size(SEQUENCER_CONTROL_SIZE)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = null,
                    modifier = Modifier.size(SEQUENCER_ICON_SIZE)
                )
            }
        }

        // Read-only lane: tap it for the settings too
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(STRIP_LANE_HEIGHT)
                .sequencerControl(background = StudioBackground)
                .clickable { showSettings = true },
            contentAlignment = Alignment.Center
        ) {
            SequenceLane(
                notes = sequencer.notes,
                undoTake = undoTake,
                lengthTicks = status.lengthTicks,
                positionProvider = { sequencer.positionTick },
                modifier = Modifier.fillMaxSize()
            )

            if (playheadTick != null) {
                Playhead(
                    positionProvider = { playheadTick.doubleValue },
                    lengthTicks = status.lengthTicks,
                    color = if (status.isRecording) {
                        BerryRose
                    } else {
                        TextPrimary
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (showHint) {
                LaneHint(
                    isArmed = isArmed,
                    alpha = blinkAlpha
                )
            }
        }
    }

    if (showSettings) {
        SequencerSettingsSheet(
            viewModel = viewModel,
            onDismiss = { showSettings = false }
        )
    }
}

/**
 * The tempo in the strip ("120 bpm"). Tapping opens the settings. It has what the other controls
 * leave: where "bpm" does not fit, it shows the number alone.
 */
@Composable
private fun TempoBox(
    bpm: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val style = tabularTextStyle.copy(fontSize = STRIP_TEXT_SIZE, fontWeight = FontWeight.SemiBold)
    val number = formatBpm(bpm)
    val fullText = "$number bpm"

    BoxWithConstraints(
        modifier = modifier
            .height(SEQUENCER_CONTROL_SIZE)
            .sequencerControl()
            .clickable(onClickLabel = "Sequencer Settings", onClick = onClick)
            .padding(horizontal = TEMPO_BOX_HORIZONTAL_PADDING),
        contentAlignment = Alignment.Center
    ) {
        val fullTextWidth = with(LocalDensity.current) {
            remember(fullText, style, textMeasurer) { textMeasurer.measure(fullText, style).size.width }.toDp()
        }

        Text(
            text = if (fullTextWidth <= maxWidth) {
                fullText
            } else {
                number
            },
            style = style,
            color = TextPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Icon then label of a strip button, in the button's content colour. */
@Composable
private fun StripButtonContent(
    label: String,
    /** Every label the button can show: it keeps the width of the widest, so it does not resize when the label changes. */
    labels: List<String> = listOf(label),
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.padding(horizontal = STRIP_BUTTON_HORIZONTAL_PADDING),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(STRIP_BUTTON_CONTENT_SPACING)
    ) {
        icon()

        // The other labels are laid out unseen and unread, for their width
        Box(contentAlignment = Alignment.Center) {
            for (reserved in labels) {
                StripButtonLabel(
                    text = reserved,
                    modifier = if (reserved == label) {
                        Modifier
                    } else {
                        Modifier
                            .alpha(0f)
                            .clearAndSetSemantics {}
                    }
                )
            }
        }
    }
}

@Composable
private fun StripButtonLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        fontSize = STRIP_TEXT_SIZE,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = modifier
    )
}

/** Loop length: AUTO (the first take sets it) or a number of bars. The current length is offered even if it is not a preset. */
@Composable
private fun LengthDropdown(sequencer: SequencerController) {
    val isAuto = sequencer.settings.lengthBars == MidiSequencer.AUTO_LENGTH_BARS
    val bars = (sequencer.status.lengthTicks / MidiSequencer.TICKS_PER_BAR).toInt()
    val options = remember(bars) {
        (listOf(MidiSequencer.AUTO_LENGTH_BARS) + (SequencerController.LENGTH_OPTIONS + bars).sorted()).distinct()
    }

    val label = { option: Int ->
        when {
            option != MidiSequencer.AUTO_LENGTH_BARS -> formatLength(option)
            isAuto -> "Auto ($bars)"
            else -> "Auto"
        }
    }
    // The strip is tight: the closed dropdown shows the number (the loop icon says what it is), the menu the full text
    val displayLabel = { option: Int ->
        when {
            option != MidiSequencer.AUTO_LENGTH_BARS -> option.toString()
            else -> "Auto"
        }
    }
    // Room for the widest value (a number or Auto), so the neighbours do not move as it changes
    val widestDigits = LENGTH_RESERVED_DIGIT.toString().repeat(options.max().toString().length)
    val reservedLabels = listOf("Auto", widestDigits)

    SettingsDropdown(
        options = options,
        selected = sequencer.settings.lengthBars,
        label = label,
        displayLabel = displayLabel,
        reservedLabels = reservedLabels,
        icon = {
            Icon(
                imageVector = Icons.Default.Repeat,
                contentDescription = null,
                tint = SproutGreen,
                modifier = Modifier.size(LENGTH_DROPDOWN_ICON_SIZE)
            )
        },
        height = SEQUENCER_CONTROL_SIZE,
        minWidth = STRIP_DROPDOWN_MIN_WIDTH,
        onSelect = { option -> sequencer.updateSettings { it.copy(lengthBars = option) } }
    )
}

/** A hint overlay over the lane guiding recording or loop creation. */
@Composable
private fun LaneHint(
    isArmed: Boolean,
    alpha: State<Float>
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = LANE_RULER_HEIGHT)
            .padding(horizontal = LANE_HINT_PADDING),
        contentAlignment = Alignment.Center
    ) {
        if (isArmed) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LANE_HINT_SPACING, Alignment.CenterHorizontally),
                modifier = Modifier.graphicsLayer { this.alpha = alpha.value }
            ) {
                Box(
                    modifier = Modifier
                        .size(LANE_HINT_DOT_SIZE)
                        .clip(CircleShape)
                        .background(BerryRose)
                )

                Text(
                    text = "Armed · Play keys to record",
                    fontSize = LANE_HINT_FONT_SIZE,
                    fontWeight = FontWeight.Medium,
                    color = BerryRose,
                    maxLines = 1
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LANE_HINT_SPACING, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(LANE_HINT_ICON_SIZE)
                )

                Text(
                    text = "Tap Rec to start",
                    fontSize = LANE_HINT_FONT_SIZE,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

/** Blinks while isBlinking. Read it while drawing (graphicsLayer) so it does not recompose. */
@Composable
private fun blinkAlpha(isBlinking: Boolean): State<Float> {
    if (!isBlinking) {
        return remember { mutableFloatStateOf(1f) }
    }

    return rememberInfiniteTransition(label = "sequencerBlink").animateFloat(
        initialValue = 1f,
        targetValue = BLINK_MIN_ALPHA,
        animationSpec = infiniteRepeatable(tween(BLINK_PERIOD_MS, easing = LinearEasing), RepeatMode.Reverse),
        label = "sequencerBlinkAlpha"
    )
}

/** A control that is highlighted while active. Its content takes the matching colour. */
@Composable
private fun ToggleBox(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = SproutGreen,
    isEnabled: Boolean = true,
    onClickLabel: String? = null,
    /** A one-shot action (tap tempo) rather than a toggle: it keeps the press ripple, as its only feedback. */
    isMomentary: Boolean = false,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .pressScale(interactionSource)
            .alpha(
                if (isEnabled) {
                    1f
                } else {
                    CONTROL_DISABLED_ALPHA
                }
            )
            .controlSurface(isActive = isActive && isEnabled, accent = activeColor)
            .then(
                if (isMomentary) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        enabled = isEnabled,
                        onClickLabel = onClickLabel,
                        onClick = onClick
                    )
                } else {
                    Modifier.toggleClickable(
                        enabled = isEnabled,
                        onClickLabel = onClickLabel,
                        interactionSource = interactionSource,
                        onClick = onClick
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides controlContentColor(isActive, isEnabled, activeColor)) {
            content()
        }
    }
}

/**
 * Notes over the loop with musical timeline ruler, alternating measure lanes, and luminous notes.
 */
@Composable
private fun SequenceLane(
    notes: List<SequenceNote>,
    /** Take drawn in the undo color, or null. */
    undoTake: Int?,
    lengthTicks: Long,
    positionProvider: () -> Long,
    modifier: Modifier = Modifier
) {
    val lowestNote = remember(notes) { notes.minOfOrNull { it.note } ?: 0 }
    val highestNote = remember(notes) { notes.maxOfOrNull { it.note } ?: 0 }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val bars = (lengthTicks / MidiSequencer.TICKS_PER_BAR).toInt().coerceAtLeast(1)
    // The bar numbers are laid out once per loop length, not on each redraw with the playhead
    val rulerTextStyle = tabularTextStyle.copy(fontSize = LANE_RULER_TEXT_SIZE, fontWeight = FontWeight.Bold)
    val barNumberLayouts = remember(bars, textMeasurer, rulerTextStyle, density) {
        val style = rulerTextStyle.copy(color = TextSecondary.copy(alpha = LANE_RULER_TEXT_ALPHA))

        List(bars) { bar ->
            textMeasurer.measure("${bar + 1}", style)
        }
    }
    val currentBarNumberLayouts = remember(bars, textMeasurer, rulerTextStyle, density) {
        val style = rulerTextStyle.copy(color = SproutGreen)

        List(bars) { bar ->
            textMeasurer.measure("${bar + 1}", style)
        }
    }

    Canvas(modifier = modifier) {
        val rulerHeight = LANE_RULER_HEIGHT.toPx()
        val noteAreaHeight = size.height - rulerHeight

        // 1. Alternating measure shading in note area
        for (bar in 0 until bars) {
            val barStartTick = bar.toLong() * MidiSequencer.TICKS_PER_BAR
            val barEndTick = (bar + 1).toLong() * MidiSequencer.TICKS_PER_BAR
            val x0 = size.width * barStartTick / lengthTicks
            val x1 = size.width * barEndTick / lengthTicks

            if (bar % 2 == 1) {
                drawRect(
                    color = StudioSurfaceVariant.copy(alpha = LANE_ALTERNATE_BAR_ALPHA),
                    topLeft = Offset(x0, rulerHeight),
                    size = Size(x1 - x0, noteAreaHeight)
                )
            }
        }

        // 2. Horizontal pitch guide lines across note area
        for (guide in 1..NUM_PITCH_GUIDES) {
            val y = rulerHeight + (noteAreaHeight * guide / (NUM_PITCH_GUIDES + 1f))

            drawLine(
                color = StudioPanelBorder.copy(alpha = LANE_PITCH_GUIDE_ALPHA),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = LANE_HAIRLINE_WIDTH.toPx()
            )
        }

        // 3. Beat subdivisions and bar lines
        for (beat in 1 until bars * MidiSequencer.BEATS_PER_BAR) {
            val isBarLine = beat % MidiSequencer.BEATS_PER_BAR == 0

            if (!isBarLine && bars > MAX_BARS_WITH_BEAT_LINES) {
                continue
            }

            val x = size.width * (beat.toLong() * MidiSequencer.PPQ) / lengthTicks

            if (isBarLine) {
                drawLine(
                    color = StudioPanelBorder.copy(alpha = BAR_LINE_ALPHA),
                    start = Offset(x, rulerHeight),
                    end = Offset(x, size.height),
                    strokeWidth = LANE_BAR_LINE_WIDTH.toPx()
                )
            } else {
                drawLine(
                    color = StudioPanelBorder.copy(alpha = BEAT_LINE_ALPHA),
                    start = Offset(x, rulerHeight),
                    end = Offset(x, size.height),
                    strokeWidth = LANE_HAIRLINE_WIDTH.toPx()
                )
            }
        }

        // 4. Top Timeline Ruler Bar
        drawRect(
            color = StudioSurfaceVariant.copy(alpha = LANE_RULER_FILL_ALPHA),
            topLeft = Offset(0f, 0f),
            size = Size(size.width, rulerHeight)
        )

        drawLine(
            color = StudioPanelBorder.copy(alpha = LANE_RULER_BASELINE_ALPHA),
            start = Offset(0f, rulerHeight),
            end = Offset(size.width, rulerHeight),
            strokeWidth = LANE_RULER_LINE_WIDTH.toPx()
        )

        val currentPosition = positionProvider()
        val activeBarIndex = (currentPosition / MidiSequencer.TICKS_PER_BAR).toInt().coerceIn(0, bars - 1)

        for (bar in 0 until bars) {
            val barStartTick = bar.toLong() * MidiSequencer.TICKS_PER_BAR
            val x = size.width * barStartTick / lengthTicks
            val isCurrentBar = (bar == activeBarIndex)

            if (bar > 0) {
                drawLine(
                    color = StudioPanelBorder.copy(alpha = BAR_LINE_ALPHA),
                    start = Offset(x, 0f),
                    end = Offset(x, rulerHeight),
                    strokeWidth = LANE_RULER_LINE_WIDTH.toPx()
                )
            }

            val measureLayout = if (isCurrentBar) {
                currentBarNumberLayouts[bar]
            } else {
                barNumberLayouts[bar]
            }

            drawText(
                textLayoutResult = measureLayout,
                topLeft = Offset(x + LANE_RULER_TEXT_INSET.toPx(), (rulerHeight - measureLayout.size.height) / 2f)
            )

            for (beatInBar in 1 until MidiSequencer.BEATS_PER_BAR) {
                val beatTick = barStartTick + beatInBar * MidiSequencer.PPQ
                val beatX = size.width * beatTick / lengthTicks

                drawLine(
                    color = StudioPanelBorder.copy(alpha = LANE_RULER_TICK_ALPHA),
                    start = Offset(beatX, rulerHeight - LANE_RULER_TICK_HEIGHT.toPx()),
                    end = Offset(beatX, rulerHeight),
                    strokeWidth = LANE_RULER_LINE_WIDTH.toPx()
                )
            }
        }

        // 5. Recorded Notes
        if (notes.isNotEmpty()) {
            val padding = LANE_VERTICAL_PADDING.toPx()
            val usableNoteArea = noteAreaHeight - 2 * padding
            val noteRange = max(highestNote - lowestNote, 1)
            val rowHeight = usableNoteArea / (highestNote - lowestNote + 1)
            val noteHeight = (rowHeight - LANE_NOTE_ROW_GAP.toPx()).coerceIn(LANE_NOTE_MIN_HEIGHT.toPx(), LANE_NOTE_MAX_HEIGHT.toPx())
            val cornerRadius = CornerRadius(noteHeight / 2f, noteHeight / 2f)
            val effectiveRangeHeight = usableNoteArea - noteHeight

            for (note in notes) {
                val y = rulerHeight + padding + effectiveRangeHeight * (highestNote - note.note) / noteRange
                val baseColor = when {
                    note.take == undoTake -> TangerineGlow
                    note.slot == 0 -> SproutGreen
                    else -> PeriwinkleBlue
                }
                val velocityAlpha = (LANE_NOTE_MIN_ALPHA + (1f - LANE_NOTE_MIN_ALPHA) * note.velocity).coerceIn(0f, 1f)
                val color = baseColor.copy(alpha = velocityAlpha)

                fun drawNote(startTick: Long, endTick: Long) {
                    val x0 = size.width * startTick / lengthTicks
                    val x1 = size.width * endTick / lengthTicks
                    val noteWidth = max(x1 - x0, noteHeight)

                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x0, y),
                        size = Size(noteWidth, noteHeight),
                        cornerRadius = cornerRadius
                    )
                }

                // Read while drawing, only for held notes: the lane redraws with the playhead while one is held
                val endTick = if (note.endTick == SequenceNote.HELD) {
                    val position = positionProvider()

                    if (position < note.startTick && note.startTick - position <= HELD_NOTE_MAX_LEAD_TICKS) {
                        note.startTick
                    } else {
                        position
                    }
                } else {
                    note.endTick
                }

                // Held across the loop end: to the end, and from the start again
                if (endTick < note.startTick) {
                    drawNote(note.startTick, lengthTicks)
                    drawNote(0L, endTick)
                } else {
                    drawNote(note.startTick, endTick)
                }
            }
        }
    }
}

/**
 * Tick of the playhead while playing, moved on every frame at the tempo so it glides between the
 * positions polled from the engine, and eased back onto each of them. It changes every frame: read
 * it while drawing, not composing.
 */
@Composable
internal fun rememberPlayheadTick(sequencer: SequencerController): DoubleState {
    val tick = remember { mutableDoubleStateOf(sequencer.positionTick.toDouble()) }
    val lengthTicks = sequencer.status.lengthTicks.toDouble()
    val bpm = sequencer.settings.bpm

    LaunchedEffect(sequencer, lengthTicks, bpm) {
        val ticksPerNano = bpm * MidiSequencer.PPQ / NANOS_PER_MINUTE
        var lastFrameNanos = withFrameNanos { it }

        while (true) {
            withFrameNanos { frameNanos ->
                val polled = sequencer.positionTick + (frameNanos - sequencer.positionNanos) * ticksPerNano
                val advanced = tick.doubleValue + (frameNanos - lastFrameNanos) * ticksPerNano
                // The shorter way round the loop, so a wrap is not taken for a jump
                var gap = (polled - advanced).mod(lengthTicks)

                if (gap > lengthTicks / 2) {
                    gap -= lengthTicks
                }

                val next = if (abs(gap) > PLAYHEAD_SNAP_TICKS) {
                    polled
                } else {
                    advanced + gap * PLAYHEAD_CORRECTION
                }

                tick.doubleValue = next.mod(lengthTicks)
                lastFrameNanos = frameNanos
            }
        }
    }

    return tick
}

/** Drawn on its own and read while drawing, so it moves without redrawing the notes or recomposing. */
@Composable
private fun Playhead(
    positionProvider: () -> Double,
    lengthTicks: Long,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val x = size.width * (positionProvider() / lengthTicks).toFloat().coerceIn(0f, 1f)
        val pointerWidth = LANE_PLAYHEAD_POINTER_WIDTH.toPx()
        val pointerHeight = LANE_PLAYHEAD_POINTER_HEIGHT.toPx()

        // 1. Playhead pointer head at top of ruler
        val pointerPath = Path().apply {
            moveTo(x - pointerWidth / 2f, 0f)
            lineTo(x + pointerWidth / 2f, 0f)
            lineTo(x, pointerHeight)
            close()
        }
        drawPath(pointerPath, color)

        // 2. Crisp core beam
        drawLine(
            color = color,
            start = Offset(x, pointerHeight),
            end = Offset(x, size.height),
            strokeWidth = LANE_PLAYHEAD_WIDTH.toPx()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SequencerSettingsSheet(
    viewModel: HostViewModel,
    onDismiss: () -> Unit
) {
    val sequencer = viewModel.sequencer
    val settings = sequencer.settings
    val status = sequencer.status
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isClearArmed by remember { mutableStateOf(false) }
    var sheetCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var bpmFieldBounds by remember { mutableStateOf(Rect.Zero) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            sequencer.importMidiFile(uri)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(SequencerController.MIDI_FILE_MIME_TYPE)
    ) { uri ->
        if (uri != null) {
            sequencer.exportMidiFile(uri)
        }
    }

    // Sized to its content. It stops below the status bar and camera cutout; its content clears the navigation bar.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        sheetState = sheetState,
        containerColor = StudioSurface,
        dragHandle = { SheetDragHandle() },
        contentWindowInsets = { WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal) }
    ) {
        // Read here: the sheet is its own window, with its own focus, which the tempo field's belongs to
        val focusManager = LocalFocusManager.current

        HideNavigationBarInWindow()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sheetCoordinates = it }
                // A touch anywhere but on the tempo field ends typing in it. Observed, not consumed:
                // the touched control still gets it.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val coordinates = sheetCoordinates

                        if (coordinates != null && coordinates.isAttached &&
                            !bpmFieldBounds.contains(coordinates.localToRoot(down.position))) {
                            focusManager.clearFocus()
                        }
                    }
                }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SHEET_HORIZONTAL_PADDING)
                .padding(bottom = SHEET_BOTTOM_PADDING),
            verticalArrangement = Arrangement.spacedBy(SHEET_ROW_SPACING)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sequencer settings",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )

                Text(
                    text = if (sequencer.hasEvents) {
                        "${status.eventCount} events"
                    } else {
                        "Nothing recorded"
                    },
                    fontSize = 11.sp,
                    style = tabularTextStyle,
                    color = TextSecondary
                )
            }

            SettingsRow(title = "Tempo") {
                BpmField(
                    bpm = settings.bpm,
                    onBpmChange = { bpm -> sequencer.updateSettings { it.copy(bpm = bpm) } },
                    modifier = Modifier.onGloballyPositioned { bpmFieldBounds = it.boundsInRoot() }
                )

                SettingsPill(label = "Tap", isSelected = false, isMomentary = true) {
                    sequencer.tapTempo()
                }
            }

            SettingsRow(title = "Quantize") {
                // On / off is the button next to the tempo; here, the grid it snaps to, as wide as the tempo field
                SettingsDropdown(
                    options = SequencerController.QUANTIZE_OPTIONS,
                    selected = sequencer.quantizeOption,
                    label = { option -> option.label.uppercase() },
                    minWidth = BPM_FIELD_WIDTH,
                    onSelect = { option -> sequencer.updateSettings { it.copy(quantizeTicks = option.ticks) } }
                )
            }

            SettingsRow(title = "Metronome") {
                // Like the slots' LEVEL: the same fader and value, over a range and travel suited to a click
                LevelFader(
                    levelDb = settings.metronomeLevelDb,
                    minLevelDb = MidiSequencer.MIN_METRONOME_LEVEL_DB,
                    maxLevelDb = MidiSequencer.MAX_METRONOME_LEVEL_DB,
                    onLevelChange = { levelDb -> sequencer.updateSettings { it.copy(metronomeLevelDb = levelDb) } },
                    defaultLevelDb = MidiSequencer.DEFAULT_METRONOME_LEVEL_DB,
                    // A short range, used on both sides of 0 dB: even in dB rather than the slots' taper
                    isLinearInDb = true,
                    modifier = Modifier
                        .width(BPM_FIELD_WIDTH)
                        .height(SETTINGS_CONTROL_HEIGHT)
                )

                Text(
                    text = formatLevelDb(settings.metronomeLevelDb, MidiSequencer.MIN_METRONOME_LEVEL_DB, mutedLabel = "Off"),
                    fontSize = SETTINGS_TEXT_SIZE,
                    style = tabularTextStyle,
                    color = SproutGreen,
                    // Starts where the Tap button above does: the row's spacing puts it one gap after the fader
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(METRONOME_VALUE_WIDTH)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SettingsActionButton(
                    icon = Icons.Default.DeleteOutline,
                    label = if (isClearArmed) {
                        "Confirm"
                    } else {
                        "Clear"
                    },
                    isEnabled = sequencer.hasEvents && !status.isRecording,
                    color = BerryRose,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isClearArmed) {
                        sequencer.clear()
                    }

                    isClearArmed = !isClearArmed
                }

                SettingsActionButton(
                    icon = Icons.Default.FileDownload,
                    label = "Import .mid",
                    isEnabled = !status.isRecording,
                    modifier = Modifier.weight(1f)
                ) {
                    importLauncher.launch(MIDI_IMPORT_MIME_TYPES)
                }

                SettingsActionButton(
                    icon = Icons.Default.FileUpload,
                    label = "Export .mid",
                    isEnabled = sequencer.hasEvents,
                    modifier = Modifier.weight(1f)
                ) {
                    val sessionName = viewModel.sessions.currentSessionName
                    exportLauncher.launch(sessionName?.ifBlank { null }?.plus(MIDI_FILE_EXTENSION) ?: SequencerController.DEFAULT_EXPORT_FILE_NAME)
                }
            }
        }
    }
}

/** The sheet's drag handle, with less room around it than Material's. */
@Composable
private fun SheetDragHandle() {
    Box(
        modifier = Modifier.padding(top = SHEET_DRAG_HANDLE_TOP_PADDING, bottom = SHEET_DRAG_HANDLE_BOTTOM_PADDING)
    ) {
        Box(
            modifier = Modifier
                .size(width = SHEET_DRAG_HANDLE_WIDTH, height = SHEET_DRAG_HANDLE_HEIGHT)
                .clip(CircleShape)
                .background(TextMuted)
        )
    }
}

/** A setting on one line: its name, then its choices (wrapping if they do not fit). */
@Composable
private fun SettingsRow(
    title: String,
    content: @Composable () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            fontSize = CONTROL_LABEL_FONT_SIZE,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
            modifier = Modifier.width(SETTINGS_LABEL_WIDTH)
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SETTINGS_PILL_SPACING),
            verticalArrangement = Arrangement.spacedBy(SETTINGS_PILL_SPACING),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsPill(
    label: String,
    isSelected: Boolean,
    /** Every label the pill can show: it keeps the width of the widest, so it does not resize when the label changes. */
    labels: List<String> = listOf(label),
    icon: (@Composable () -> Unit)? = null,
    isMomentary: Boolean = false,
    onClick: () -> Unit
) {
    ToggleBox(
        isActive = isSelected,
        onClick = onClick,
        isMomentary = isMomentary,
        modifier = Modifier.height(SETTINGS_CONTROL_HEIGHT)
    ) {
        StripButtonContent(label = label, labels = labels) {
            icon?.invoke()
        }
    }
}

@Composable
private fun SettingsActionButton(
    icon: ImageVector,
    label: String,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary,
    onClick: () -> Unit
) {
    val contentColor = if (isEnabled) {
        color
    } else {
        TextMuted
    }

    Row(
        modifier = modifier
            .height(SETTINGS_CONTROL_HEIGHT)
            .sequencerControl()
            .clickable(enabled = isEnabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CONTROL_CONTENT_SPACING, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(SETTINGS_ACTION_ICON_SIZE)
        )

        Text(
            text = label,
            fontSize = CONTROL_LABEL_FONT_SIZE,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

/**
 * Tempo between - and + steps of 1 BPM. Drag the value sideways to change it, faster the further it
 * is dragged so the whole range is at hand, or tap it to type a value, applied when done or when it
 * loses focus. The engine clamps the value.
 */
@Composable
private fun BpmField(
    bpm: Double,
    onBpmChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var isEditing by remember { mutableStateOf(false) }
    // onFocusChanged also reports the initial, unfocused state: only a loss after gaining focus ends editing
    var hasEditorFocus by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(TextFieldValue()) }
    val focusRequester = remember { FocusRequester() }
    val currentBpm by rememberUpdatedState(bpm)
    val currentOnBpmChange by rememberUpdatedState(onBpmChange)
    val dragDistancePerBpm = with(LocalDensity.current) { BPM_DRAG_DISTANCE_PER_BPM.toPx() }

    fun commitText() {
        text.text.replace(',', '.').toDoubleOrNull()?.let(onBpmChange)
        isEditing = false
        hasEditorFocus = false
    }

    // A step while typing drops what was typed
    fun step(value: Double) {
        isEditing = false
        hasEditorFocus = false
        onBpmChange(value)
    }

    val gestures = if (isEditing) {
        Modifier
    } else {
        Modifier
            .pointerInput(dragDistancePerBpm) {
                var dragStartBpm = 0.0
                var dragDistance = 0f

                detectHorizontalDragGestures(
                    onDragStart = {
                        dragStartBpm = currentBpm.roundToInt().toDouble()
                        dragDistance = 0f
                    }
                ) { change, dragAmount ->
                    change.consume()
                    dragDistance += dragAmount
                    // Faster the further it is dragged
                    val steps = abs(dragDistance / dragDistancePerBpm).pow(BPM_DRAG_ACCELERATION).withSign(dragDistance)
                    val dragged = (dragStartBpm + steps.roundToInt())
                        .coerceIn(MidiSequencer.MIN_BPM, MidiSequencer.MAX_BPM)

                    if (dragged != currentBpm) {
                        currentOnBpmChange(dragged)
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures {
                    val current = formatBpm(currentBpm)
                    text = TextFieldValue(current, selection = TextRange(0, current.length))
                    isEditing = true
                }
            }
    }

    Row(
        modifier = modifier
            .height(SETTINGS_CONTROL_HEIGHT)
            .sequencerControl(
                focus = if (isEditing) {
                    SproutGreen
                } else {
                    null
                }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BpmStepButton(
            icon = Icons.Default.Remove,
            contentDescription = "Tempo Down",
            isEnabled = bpm > MidiSequencer.MIN_BPM,
            onClick = { step(max(ceil(bpm) - 1, MidiSequencer.MIN_BPM)) }
        )

        Box(
            modifier = Modifier
                .width(BPM_FIELD_VALUE_WIDTH)
                .fillMaxHeight()
                .then(gestures),
            contentAlignment = Alignment.Center
        ) {
            if (isEditing) {
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }

                // Closing the sheet while typing applies the value instead of losing it
                DisposableEffect(Unit) {
                    onDispose {
                        if (isEditing) {
                            commitText()
                        }
                    }
                }

                BasicTextField(
                    value = text,
                    onValueChange = { value ->
                        if (value.text.length <= BPM_TEXT_MAX_LENGTH) {
                            text = value
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = SETTINGS_TEXT_SIZE,
                        fontFeatureSettings = TABULAR_FIGURES,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(SproutGreen),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitText() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focus ->
                            if (focus.isFocused) {
                                hasEditorFocus = true
                            } else if (hasEditorFocus && isEditing) {
                                commitText()
                            }
                        }
                )
            } else {
                Text(
                    text = "${formatBpm(bpm)} bpm",
                    fontSize = 13.sp,
                    style = tabularTextStyle,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        BpmStepButton(
            icon = Icons.Default.Add,
            contentDescription = "Tempo Up",
            isEnabled = bpm < MidiSequencer.MAX_BPM,
            onClick = { step(min(floor(bpm) + 1, MidiSequencer.MAX_BPM)) }
        )
    }
}

@Composable
private fun BpmStepButton(
    icon: ImageVector,
    contentDescription: String,
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(BPM_STEP_WIDTH)
            .fillMaxHeight()
            .clickable(enabled = isEnabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isEnabled) {
                TextSecondary
            } else {
                TextMuted
            },
            modifier = Modifier.size(SEQUENCER_ICON_SIZE)
        )
    }
}

/** Picks one of options. */
@Composable
private fun <T> SettingsDropdown(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    icon: (@Composable () -> Unit)? = null,
    height: Dp = SETTINGS_CONTROL_HEIGHT,
    minWidth: Dp = SETTINGS_DROPDOWN_MIN_WIDTH,
    /** Every label the value can show: it keeps the width of the widest, so the neighbours do not move as it changes. */
    reservedLabels: List<String> = emptyList(),
    /** What the closed dropdown shows for the selected option, when shorter than its menu entry. */
    displayLabel: (T) -> String = label
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .height(height)
                .widthIn(min = minWidth)
                .sequencerControl()
                .clickable { isExpanded = true }
                .padding(start = DROPDOWN_START_PADDING, end = DROPDOWN_END_PADDING),
            verticalAlignment = Alignment.CenterVertically,
            // The value and its arrow, centered together
            horizontalArrangement = Arrangement.spacedBy(DROPDOWN_ARROW_SPACING, Alignment.CenterHorizontally)
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(DROPDOWN_ICON_SPACING))
            }

            Box(contentAlignment = Alignment.Center) {
                // The other labels are laid out unseen and unread, for their width
                for (reserved in reservedLabels) {
                    Text(
                        text = reserved,
                        fontSize = SETTINGS_TEXT_SIZE,
                        style = tabularTextStyle,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier
                            .alpha(0f)
                            .clearAndSetSemantics {}
                    )
                }

                Text(
                    text = displayLabel(selected),
                    fontSize = SETTINGS_TEXT_SIZE,
                    style = tabularTextStyle,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1
                )
            }

            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(SETTINGS_ACTION_ICON_SIZE)
            )
        }

        BackHandler(enabled = isExpanded) {
            isExpanded = false
        }

        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            // Not focusable: a focused popup window makes the system show the navigation bar again
            properties = PopupProperties(focusable = false),
            containerColor = StudioSurfaceElevated
        ) {
            for (option in options) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label(option),
                            fontSize = SETTINGS_TEXT_SIZE,
                            fontWeight = FontWeight.SemiBold,
                            color = if (option == selected) {
                                SproutGreen
                            } else {
                                TextPrimary
                            }
                        )
                    },
                    onClick = {
                        onSelect(option)
                        isExpanded = false
                    }
                )
            }
        }
    }
}
