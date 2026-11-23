package com.monosubs.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Colores con significado financiero, independientes del esquema Material. */
data class FinanceColors(
    /** Ahorro: gastando menos que antes, suscripciones canceladas. */
    val good: Color,
    val expense: Color,
    val warning: Color,
)

private val LightFinance = FinanceColors(
    good = Color(0xFF1B7F45), expense = Color(0xFFC62828), warning = Color(0xFFB26A00),
)
private val DarkFinance = FinanceColors(
    good = Color(0xFF7DDB9A), expense = Color(0xFFFF8A80), warning = Color(0xFFFFB74D),
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinance }

// Paleta tomada del buzo verde y el pelaje del mono.
private val LightColors = lightColorScheme(
    primary = Color(0xFF1B7F45), onPrimary = Color.White,
    primaryContainer = Color(0xFFBFF0CC), onPrimaryContainer = Color(0xFF00210E),
    secondary = Color(0xFF8A5A2B), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5E8D4), onSecondaryContainer = Color(0xFF0F2A14),
    tertiary = Color(0xFF3F5FA8), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDAE2FF), onTertiaryContainer = Color(0xFF001946),
    background = Color(0xFFFAFAF8), onBackground = Color(0xFF1A1C1A),
    surface = Color(0xFFFAFAF8), onSurface = Color(0xFF1A1C1A),
    surfaceVariant = Color(0xFFE1E4DD), onSurfaceVariant = Color(0xFF50564F),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF4F5F2),
    surfaceContainer = Color(0xFFEFF1EC), surfaceContainerHigh = Color(0xFFE9ECE6), surfaceContainerHighest = Color(0xFFE3E6E0),
    outline = Color(0xFF717971), outlineVariant = Color(0xFFD3D8D0),
    error = Color(0xFFBA1A1A), onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7DDB9A), onPrimary = Color(0xFF003918),
    primaryContainer = Color(0xFF00522A), onPrimaryContainer = Color(0xFFBFF0CC),
    secondary = Color(0xFFF2BE8C), onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF334B37), onSecondaryContainer = Color(0xFFD0E8D2),
    tertiary = Color(0xFFB0C6FF), onTertiary = Color(0xFF0B2D6E),
    tertiaryContainer = Color(0xFF274486), onTertiaryContainer = Color(0xFFDAE2FF),
    background = Color(0xFF111311), onBackground = Color(0xFFE3E5E0),
    surface = Color(0xFF111311), onSurface = Color(0xFFE3E5E0),
    surfaceVariant = Color(0xFF3F463F), onSurfaceVariant = Color(0xFFC1C9BF),
    surfaceContainerLowest = Color(0xFF0C0E0C), surfaceContainerLow = Color(0xFF191C19),
    surfaceContainer = Color(0xFF1D201D), surfaceContainerHigh = Color(0xFF272A26), surfaceContainerHighest = Color(0xFF313430),
    outline = Color(0xFF8A938A), outlineVariant = Color(0xFF383E38),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
)

@Composable
fun MonoSubsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    CompositionLocalProvider(LocalFinanceColors provides if (darkTheme) DarkFinance else LightFinance) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

object MonoTheme {
    val finance: FinanceColors
        @Composable get() = LocalFinanceColors.current
}
