package org.androidaudioplugin.greenhouse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.androidaudioplugin.greenhouse.ui.theme.SproutGreen
import org.androidaudioplugin.greenhouse.ui.theme.StudioPanelBorder
import org.androidaudioplugin.greenhouse.ui.theme.StudioSurface
import org.androidaudioplugin.greenhouse.ui.theme.StudioSurfaceElevated
import org.androidaudioplugin.greenhouse.ui.theme.StudioSurfaceVariant
import org.androidaudioplugin.greenhouse.ui.theme.TextMuted
import org.androidaudioplugin.greenhouse.ui.theme.TextSecondary

/*
 * Shared look of the rack's panels and of the controls inside them.
 *
 * A panel is a bordered, rounded card (the main panel, the keyboard). Inside a panel, controls sit
 * one tone above the panel surface — defined by a single clean hairline border. No gradients, no
 * bevel effects. The premium feel comes from clear tone separation and strong active-state contrast,
 * not from decoration.
 */

val PANEL_CORNER_RADIUS = 20.dp
val PANEL_BORDER_WIDTH = 1.dp
val PANEL_SHAPE = RoundedCornerShape(PANEL_CORNER_RADIUS)
val CONTROL_HEIGHT = 36.dp
val CONTROL_CORNER_RADIUS = 10.dp
val CONTROL_SHAPE = RoundedCornerShape(CONTROL_CORNER_RADIUS)
val CONTROL_ICON_SIZE = 17.dp
val CONTROL_LABEL_FONT_SIZE = 12.sp
val CONTROL_HORIZONTAL_PADDING = 12.dp
val CONTROL_CONTENT_SPACING = 6.dp
val CONTROL_SPACING = 8.dp
// Fill of a control that is on, over the panel
const val CONTROL_ACTIVE_FILL_ALPHA = 0.18f
// The border ring of a control that is on
const val CONTROL_ACTIVE_BORDER_ALPHA = 0.5f
// A disabled control fades as a whole, not only its content
const val CONTROL_DISABLED_ALPHA = 0.55f
// A pressed control shrinks a little and springs back
const val CONTROL_PRESSED_SCALE = 0.93f

/** The bordered card of a rack panel. */
fun Modifier.panelSurface(background: Color = StudioSurface): Modifier {
    return clip(PANEL_SHAPE)
        .background(background)
        .border(PANEL_BORDER_WIDTH, StudioPanelBorder, PANEL_SHAPE)
}

/**
 * Clean elevated control surface. Buttons sit at [StudioSurfaceElevated] — one clear tone above
 * the [StudioSurfaceVariant] panel well — defined by a single hairline border. While [isActive],
 * the fill becomes a subtle [accent] tint with an accent-coloured border ring.
 */
fun Modifier.controlSurface(
    isActive: Boolean = false,
    accent: Color = SproutGreen,
    background: Color = StudioSurfaceElevated
): Modifier {
    val fill = if (isActive) {
        accent.copy(alpha = CONTROL_ACTIVE_FILL_ALPHA)
    } else {
        background
    }

    val borderColor = if (isActive) {
        accent.copy(alpha = CONTROL_ACTIVE_BORDER_ALPHA)
    } else {
        StudioPanelBorder
    }

    return clip(CONTROL_SHAPE)
        .background(fill)
        .border(PANEL_BORDER_WIDTH, borderColor, CONTROL_SHAPE)
}

/** Squeezes the control while it is pressed, with a springy release. Place it before the surface. */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) {
            CONTROL_PRESSED_SCALE
        } else {
            1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )

    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Click handling of a toggle, without the press ripple: the toggle changes colour as it is tapped,
 * which is the feedback, and the ripple's fade lingered over the new colour.
 */
fun Modifier.toggleClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit
): Modifier {
    return clickable(
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled,
        onClickLabel = onClickLabel,
        onClick = onClick
    )
}

/** Content colour of a control: its accent while on, muted while disabled. */
fun controlContentColor(isActive: Boolean, isEnabled: Boolean = true, accent: Color = SproutGreen): Color {
    return when {
        !isEnabled -> TextMuted
        isActive -> accent
        else -> TextSecondary
    }
}

/**
 * A control of a panel toolbar: an optional icon and a label, centered together. Highlighted in
 * [accent] while [isActive].
 */
@Composable
fun ControlButton(
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isActive: Boolean = false,
    isEnabled: Boolean = true,
    accent: Color = SproutGreen,
    height: Dp = CONTROL_HEIGHT,
    contentDescription: String? = null
) {
    val contentColor = controlContentColor(isActive, isEnabled, accent)
    val horizontalPadding = if (label == null) {
        0.dp
    } else {
        CONTROL_HORIZONTAL_PADDING
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .pressScale(interactionSource)
            // Icon only: a square
            .then(
                if (label == null) {
                    Modifier.size(height)
                } else {
                    Modifier.height(height)
                }
            )
            .alpha(
                if (isEnabled) {
                    1f
                } else {
                    CONTROL_DISABLED_ALPHA
                }
            )
            .controlSurface(isActive = isActive, accent = accent)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = isEnabled,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CONTROL_CONTENT_SPACING, Alignment.CenterHorizontally)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(CONTROL_ICON_SIZE)
                )
            }

            if (label != null) {
                Text(
                    text = label,
                    fontSize = CONTROL_LABEL_FONT_SIZE,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
