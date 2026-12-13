package com.ferdyhape.nearly

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.ferdyhape.nearly.data.settings.LocalSettings
import com.ferdyhape.nearly.ui.loading.LOADING_MIN_MS
import com.ferdyhape.nearly.ui.loading.LoadingScreen
import com.ferdyhape.nearly.ui.pairing.PairingScreen
import com.ferdyhape.nearly.ui.theme.NearlyTheme
import com.ferdyhape.nearly.ui.theme.ThemeMode
import com.ferdyhape.nearly.ui.update.UpdateDialogHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var localSettings: LocalSettings

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Debug builds only: `--ez hold_loading true` keeps the loading screen up to test a stuck start.
        val hold = BuildConfig.DEBUG && intent.getBooleanExtra(EXTRA_HOLD_LOADING, false)
        setContent {
            val chosen by localSettings.theme.collectAsState()
            ThemeMode.choice = chosen
            NearlyTheme {
                var splash by rememberSaveable { mutableStateOf(true) }
                LaunchedEffect(Unit) {
                    if (splash && !hold) {
                        delay(LOADING_MIN_MS)
                        splash = false
                    }
                }
                Box {
                    PairingScreen()
                    UpdateDialogHost()
                    AnimatedVisibility(visible = splash, exit = fadeOut()) { LoadingScreen(hold = hold) }
                }
            }
        }
    }

    private companion object {
        const val EXTRA_HOLD_LOADING = "hold_loading"
    }
}
