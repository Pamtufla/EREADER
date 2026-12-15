package com.ebookreader.presentation.placeholder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.ebookreader.ui.components.AppDivider
import com.ebookreader.ui.components.topAndSideInsets
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.Spacing

/** Panel vacío y sereno para las secciones que se completan en fases posteriores. */
@Composable
fun EmptyPanelScreen(title: String, message: String) {
    val colors = AppTheme.colors
    Column(Modifier.fillMaxSize().background(colors.background).topAndSideInsets()) {
        Column(Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)) {
            Text(title, style = AppTheme.typography.display, color = colors.textPrimary)
        }
        AppDivider()
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = message,
                modifier = Modifier.padding(horizontal = Spacing.xl),
                style = AppTheme.typography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
