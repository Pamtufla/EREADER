package com.ebookreader.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    System("Sistema"),
    Light("Claro"),
    Dark("Oscuro"),
    Sepia("Sepia"),
}

private val LocalColors = compositionLocalOf { LightColors }
private val LocalTypography = compositionLocalOf { DefaultAppTypography }

/** Acceso a los tokens: AppTheme.colors, AppTheme.typography, AppTheme.motion */
object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable get() = LocalColors.current
    val typography: AppTypography
        @Composable @ReadOnlyComposable get() = LocalTypography.current
    val motion: Motion
        @Composable @ReadOnlyComposable get() = LocalMotion.current
}

@Composable
private fun animateToken(target: Color, motion: Motion): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = motion.interfaceSpec<Color>(),
        label = "theme-token",
    ).value

/**
 * reduceAnimations: ajuste propio de la app. Se suma al ajuste de accesibilidad del
 * sistema (escala de animación = 0); si cualquiera de los dos está activo, no hay animaciones.
 */
@Composable
fun AppTheme(
    mode: ThemeMode,
    reduceAnimations: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val systemReduced = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    val motion = remember(systemReduced, reduceAnimations) {
        Motion(reduced = systemReduced || reduceAnimations)
    }

    val target = when (mode) {
        ThemeMode.System -> if (systemDark) DarkColors else LightColors
        ThemeMode.Light -> LightColors
        ThemeMode.Dark -> DarkColors
        ThemeMode.Sepia -> SepiaColors
    }

    val colors = AppColors(
        isDark = target.isDark,
        background = animateToken(target.background, motion),
        surface = animateToken(target.surface, motion),
        textPrimary = animateToken(target.textPrimary, motion),
        textSecondary = animateToken(target.textSecondary, motion),
        accent = animateToken(target.accent, motion),
        onAccent = animateToken(target.onAccent, motion),
        divider = animateToken(target.divider, motion),
        readingBackground = animateToken(target.readingBackground, motion),
        readingText = animateToken(target.readingText, motion),
    )

    val scheme = if (colors.isDark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.divider,
            outlineVariant = colors.divider,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.divider,
            outlineVariant = colors.divider,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !colors.isDark
                isAppearanceLightNavigationBars = !colors.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalColors provides colors,
        LocalTypography provides DefaultAppTypography,
        LocalMotion provides motion,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
