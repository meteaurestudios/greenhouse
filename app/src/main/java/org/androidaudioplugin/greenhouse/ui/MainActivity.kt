package org.androidaudioplugin.greenhouse.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import org.androidaudioplugin.greenhouse.ui.components.hideNavigationBar
import org.androidaudioplugin.greenhouse.ui.theme.*

class MainActivity : ComponentActivity() {
    private val viewModel: HostViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Edge to edge on every Android version, as Android 15+ always is: screens scroll under the
        // navigation bar instead of stopping above it. Dark bars, with light icons, for the dark theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        lifecycle.addObserver(viewModel)

        // Only on a fresh start: a recreated activity (process restored, configuration change) still
        // carries the intent it was started with, and importing it again would replace the rack
        if (savedInstanceState == null) {
            handleIntent(intent)
        }

        setContent {
            GreenhouseTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainHostApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)

        // Also when the system shows the bar again, e.g. after a dialog
        if (hasFocus) {
            window.hideNavigationBar()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val uri = intent?.data

        if (intent?.action == Intent.ACTION_VIEW && uri != null) {
            viewModel.sessions.importSessionFromUri(uri)
        }
    }
}
