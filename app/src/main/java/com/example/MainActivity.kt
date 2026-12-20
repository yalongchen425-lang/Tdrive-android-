package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.configureAppCheck
import com.example.data.model.DesignLanguage
import com.example.data.model.ThemeMode
import com.example.ui.DriveViewModel
import com.example.ui.TeleDriveRoot
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.TeleDriveTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DriveViewModel by viewModels {
        val container = (application as TeleDriveApp).container
        DriveViewModel.factory(container.repository, container.geminiService)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        handleIncomingShareIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.config.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val strings = stringsFor(state.config.appLanguage)

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWinUi3 = when (state.config.designLanguage) {
                    DesignLanguage.AUTO -> maxWidth >= 840.dp
                    DesignLanguage.M3_EXPRESSIVE -> false
                    DesignLanguage.WINUI3_FLUENT -> true
                }

                CompositionLocalProvider(LocalAppStrings provides strings) {
                    TeleDriveTheme(
                        darkTheme = darkTheme,
                        isWinUi3 = isWinUi3
                    ) {
                        TeleDriveRoot(viewModel = viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    viewModel.uploadUris(listOf(uri))
                    intent.action = null
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                if (!uris.isNullOrEmpty()) {
                    viewModel.uploadUris(uris)
                    intent.action = null
                }
            }
        }
    }
}
