package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.core.accessibility.rememberReducedMotionEnabled
import com.example.domain.model.PhonixThemeMode

val LocalPhonixColors = staticCompositionLocalOf { MidnightExtendedColors }

object PhonixThemeTokens {
    val colors: PhonixExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPhonixColors.current
}

@Composable
fun PhonixTheme(
    themeMode: PhonixThemeMode = PhonixThemeMode.MIDNIGHT_AMBER,
    content: @Composable () -> Unit,
) {
    val isDark = themeMode == PhonixThemeMode.MIDNIGHT_AMBER
    val reducedMotion = rememberReducedMotionEnabled()
    val targetScheme = if (isDark) MidnightAmberColorScheme else CrystalLightColorScheme
    val extendedColors = if (isDark) MidnightExtendedColors else CrystalExtendedColors

    val colorScheme = if (reducedMotion) {
        targetScheme
    } else {
        animatePrimarySurfaceColors(targetScheme)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalPhonixColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PhonixTypography,
            shapes = PhonixShapes,
            content = content,
        )
    }
}

@Composable
private fun animatePrimarySurfaceColors(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 200)
    val background by animateColorAsState(target.background, spec, label = "bg")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "onBg")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "onSurface")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVar")
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    return target.copy(
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        primary = primary,
    )
}
