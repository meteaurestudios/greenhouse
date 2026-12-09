package org.androidaudioplugin.greenhouse.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.androidaudioplugin.greenhouse.ui.theme.KeyboardBlackKey
import org.androidaudioplugin.greenhouse.ui.theme.KeyboardWhiteKey
import org.androidaudioplugin.greenhouse.ui.theme.StudioPanelBorder

private const val GRID_SIZE = 24f
private const val BODY_LEFT = 2f
private const val BODY_TOP = 5f
private const val BODY_WIDTH = 20f
private const val BODY_HEIGHT = 14f
private const val BODY_CORNER_RADIUS = 2.5f
private const val WHITE_KEY_COUNT = 3
private const val BLACK_KEY_WIDTH = 3f
private const val BLACK_KEY_HEIGHT = 8.5f
private const val BLACK_KEY_CORNER_RADIUS = 0.6f
private const val SEPARATOR_WIDTH = 0.8f

/**
 * A keyboard: filled white keys with the black keys on top. Drawn rather than taken from an icon set,
 * so the keys read as keys at a small size.
 */
@Composable
fun PianoKeysIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val unit = size.minDimension / GRID_SIZE
        val bodyTopLeft = Offset(BODY_LEFT * unit, BODY_TOP * unit)
        val bodySize = Size(BODY_WIDTH * unit, BODY_HEIGHT * unit)
        val corner = CornerRadius(BODY_CORNER_RADIUS * unit)
        val keyWidth = BODY_WIDTH / WHITE_KEY_COUNT

        // The white keys
        drawRoundRect(
            color = KeyboardWhiteKey,
            topLeft = bodyTopLeft,
            size = bodySize,
            cornerRadius = corner
        )

        // Between the white keys, then the black keys over the top of those lines
        for (key in 1 until WHITE_KEY_COUNT) {
            val x = (BODY_LEFT + key * keyWidth) * unit

            drawRect(
                color = StudioPanelBorder,
                topLeft = Offset(x - SEPARATOR_WIDTH * unit / 2, BODY_TOP * unit),
                size = Size(SEPARATOR_WIDTH * unit, BODY_HEIGHT * unit)
            )

            drawRoundRect(
                color = KeyboardBlackKey,
                topLeft = Offset(x - BLACK_KEY_WIDTH * unit / 2, BODY_TOP * unit),
                size = Size(BLACK_KEY_WIDTH * unit, BLACK_KEY_HEIGHT * unit),
                cornerRadius = CornerRadius(BLACK_KEY_CORNER_RADIUS * unit)
            )
        }
    }
}
