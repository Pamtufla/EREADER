package com.ebookreader.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Tokens semánticos. Ningún componente debe usar colores literales. */
@Immutable
data class AppColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val divider: Color,
    val readingBackground: Color,
    val readingText: Color,
)

val LightColors = AppColors(
    isDark = false,
    background = Color(0xFFF8F7F4),
    surface = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF292824),
    textSecondary = Color(0xFF89877F),
    accent = Color(0xFFA58C6A),
    onAccent = Color(0xFF171715),
    divider = Color(0xFFEAE8E2),
    readingBackground = Color(0xFFF8F7F4),
    readingText = Color(0xFF292824),
)

val DarkColors = AppColors(
    isDark = true,
    background = Color(0xFF171715),
    surface = Color(0xFF22221F),
    textPrimary = Color(0xFFF0EFEA),
    textSecondary = Color(0xFFA5A39A),
    accent = Color(0xFFC1A681),
    onAccent = Color(0xFF171715),
    divider = Color(0xFF34332F),
    readingBackground = Color(0xFF171715),
    readingText = Color(0xFFF0EFEA),
)

// Sepia: fondo y texto de lectura son los tuyos; el resto de tokens los derivé
// para que la interfaz combine (surface, texto secundario, acento y divisores).
val SepiaColors = AppColors(
    isDark = false,
    background = Color(0xFFF1E9D8),
    surface = Color(0xFFF7F1E3),
    textPrimary = Color(0xFF39332A),
    textSecondary = Color(0xFF8A7F6B),
    accent = Color(0xFF9C7F55),
    onAccent = Color(0xFF171715),
    divider = Color(0xFFE0D5BE),
    readingBackground = Color(0xFFF1E9D8),
    readingText = Color(0xFF39332A),
)
