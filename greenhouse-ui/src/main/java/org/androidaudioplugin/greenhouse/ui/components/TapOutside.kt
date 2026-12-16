package org.androidaudioplugin.greenhouse.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** Only the latest touch matters to a watcher: older ones are dropped rather than queued. */
private const val TOUCH_DOWN_BUFFER = 1

/** The touch-downs anywhere in a screen, in window coordinates, for controls that react to a tap elsewhere. */
class ScreenTouches {
    private val downFlow = MutableSharedFlow<Offset>(
        extraBufferCapacity = TOUCH_DOWN_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val downs: SharedFlow<Offset> = downFlow

    internal fun report(positionInWindow: Offset) {
        downFlow.tryEmit(positionInWindow)
    }
}

val LocalScreenTouches = staticCompositionLocalOf<ScreenTouches?> { null }

/**
 * Watches every touch-down in [content] (before its controls handle it, and without taking it from them)
 * and gives them to [onTapOutside] watchers below.
 */
@Composable
fun ScreenTouchWatcher(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val touches = remember { ScreenTouches() }
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }

    CompositionLocalProvider(LocalScreenTouches provides touches) {
        Box(
            modifier = modifier
                .onGloballyPositioned { holder[0] = it }
                .pointerInput(touches) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val layout = holder[0]

                        if (layout != null && layout.isAttached) {
                            touches.report(layout.localToWindow(down.position))
                        }
                    }
                },
            content = content
        )
    }
}

/**
 * Calls [onTapOutside] when, while [isEnabled], a touch goes down in the screen outside this element:
 * e.g. to put back a button armed for a confirmation tap.
 */
fun Modifier.onTapOutside(isEnabled: Boolean, onTapOutside: () -> Unit): Modifier = composed {
    val touches = LocalScreenTouches.current
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val currentOnTapOutside by rememberUpdatedState(onTapOutside)

    if (isEnabled && touches != null) {
        LaunchedEffect(touches) {
            touches.downs.collect { position ->
                val layout = holder[0]

                if (layout == null || !layout.isAttached || !layout.boundsInWindow().contains(position)) {
                    currentOnTapOutside()
                }
            }
        }
    }

    onGloballyPositioned { holder[0] = it }
}
