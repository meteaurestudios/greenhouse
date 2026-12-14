package org.androidaudioplugin.greenhouse.ui.components

import android.view.View
import android.view.Window
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.tappableElementIgnoringVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** How long the listener of [HideNavigationBarInWindow] waits for the bar to be reported hidden again. */
private const val REHIDE_TIMEOUT_MS = 500L

/** Hides the navigation bar of this window. A swipe from the bottom edge shows it for a moment. */
fun Window.hideNavigationBar() {
    val controller = WindowCompat.getInsetsController(this, decorView)

    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.navigationBars())
}

/**
 * Keeps the navigation bar hidden while this dialog or bottom sheet is shown: each is its own
 * window, which shows the bar again unless it hides it too. The keyboard also brings the bar back
 * and leaves it there when it folds, so the bar is hidden again whenever the system shows it.
 * (Menus are made non-focusable instead.)
 */
@Composable
fun HideNavigationBarInWindow() {
    val view = LocalView.current

    DisposableEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window

        window?.hideNavigationBar()

        // The show-then-hide below changes the visibility again: not reacted to until the bar is
        // reported hidden once more, or for a moment at most (a hide that changes nothing reports nothing)
        var isRehiding = false
        val endRehiding = Runnable { isRehiding = false }

        // The window ignores a plain hide after the keyboard folds (it believes the bar already hidden):
        // show the bar, then hide it.
        @Suppress("DEPRECATION")
        window?.decorView?.setOnSystemUiVisibilityChangeListener { flags ->
            val isBarHidden = flags and View.SYSTEM_UI_FLAG_HIDE_NAVIGATION != 0

            if (isBarHidden) {
                isRehiding = false
            } else if (!isRehiding) {
                isRehiding = true
                window.decorView.postDelayed(endRehiding, REHIDE_TIMEOUT_MS)
                WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.navigationBars())
                window.hideNavigationBar()
            }
        }

        onDispose {
            @Suppress("DEPRECATION")
            window?.decorView?.setOnSystemUiVisibilityChangeListener(null)
            window?.decorView?.removeCallbacks(endRehiding)
        }
    }
}

/**
 * The height of the gesture line at the bottom edge, which stays where the navigation bar is hidden:
 * content that sits at the edge keeps clear of it. Zero with the three buttons, where the hidden bar
 * leaves nothing behind, and without a navigation bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun gestureLineInset(): Dp {
    val isGestureNavigation = WindowInsets.tappableElementIgnoringVisibility.asPaddingValues().calculateBottomPadding() == 0.dp

    return if (isGestureNavigation) {
        WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }
}
