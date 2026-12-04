package com.monosubs.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.monosubs.app.data.repository.ThemeMode
import com.monosubs.app.ui.AppViewModel
import com.monosubs.app.ui.MonoApp
import com.monosubs.app.ui.components.LocalRates
import com.monosubs.app.ui.theme.MonoSubsTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splash.setKeepOnScreenCondition { appViewModel.settings.value == null }

        setContent {
            val settings by appViewModel.settings.collectAsState()
            val rates by appViewModel.rates.collectAsState()
            val current = settings ?: return@setContent // todavía en splash
            val dark = when (current.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            MonoSubsTheme(darkTheme = dark, dynamicColor = current.dynamicColor) {
                // La pantalla inicial se decide una sola vez: onboarding si es el primer arranque.
                CompositionLocalProvider(LocalRates provides rates) {
                    MonoApp(onboardingDone = startOnboardingDone(current.onboardingDone), mascotEvents = appViewModel.mascotEvents)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appViewModel.refreshRatesIfStale()
    }

    private var startDecision: Boolean? = null

    private fun startOnboardingDone(current: Boolean): Boolean = startDecision ?: current.also { startDecision = it }
}
