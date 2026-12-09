package org.androidaudioplugin.greenhouse.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import org.androidaudioplugin.greenhouse.ui.theme.SproutGreen

private const val ICON_GRID_SIZE = 24f
private const val NOTE_HEIGHT = 3.5f
private const val NOTE_CORNER_RADIUS = 1.2f

/** A note on the icon's 24 x 24 grid: its row (top edge) and horizontal extent. */
private class IconNote(val top: Float, val start: Float, val end: Float)

// Uneven on purpose: notes of different lengths, drifting left to right over the rows
private val ICON_NOTES = listOf(
    IconNote(top = 3f, start = 8f, end = 21f),
    IconNote(top = 10.25f, start = 3f, end = 10f),
    IconNote(top = 10.25f, start = 13f, end = 18f),
    IconNote(top = 17.5f, start = 6f, end = 15f),
    IconNote(top = 17.5f, start = 18f, end = 21f)
)

/** Staggered note bars of a piano roll: what a sequencer records and plays back. */
@Composable
fun PianoRollIcon(
    tint: Color = SproutGreen,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val unit = size.minDimension / ICON_GRID_SIZE

        for (note in ICON_NOTES) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(note.start * unit, note.top * unit),
                size = Size((note.end - note.start) * unit, NOTE_HEIGHT * unit),
                cornerRadius = CornerRadius(NOTE_CORNER_RADIUS * unit)
            )
        }
    }
}
