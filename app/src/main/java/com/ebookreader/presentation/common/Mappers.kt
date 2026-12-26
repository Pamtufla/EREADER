package com.ebookreader.presentation.common

import com.ebookreader.domain.model.ThemeChoice
import com.ebookreader.ui.theme.ThemeMode
import java.text.DateFormat
import java.util.Date
import java.util.Locale

fun ThemeChoice.toThemeMode(): ThemeMode = when (this) {
    ThemeChoice.System -> ThemeMode.System
    ThemeChoice.Light -> ThemeMode.Light
    ThemeChoice.Dark -> ThemeMode.Dark
    ThemeChoice.Sepia -> ThemeMode.Sepia
}

fun ThemeMode.toChoice(): ThemeChoice = when (this) {
    ThemeMode.System -> ThemeChoice.System
    ThemeMode.Light -> ThemeChoice.Light
    ThemeMode.Dark -> ThemeChoice.Dark
    ThemeMode.Sepia -> ThemeChoice.Sepia
}

fun formatSize(bytes: Long): String = when {
    bytes < 0 -> "Tamaño desconocido"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
}

fun formatDate(millis: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
