package com.ebookreader.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.ebookreader.ui.theme.AppShapes
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.Spacing

/** Campo de texto de varias líneas (para notas), con borde fino. */
@Composable
fun AppTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(AppShapes.medium)
            .border(1.dp, colors.divider, AppShapes.medium)
            .padding(Spacing.md),
    ) {
        if (value.isEmpty()) {
            Text(hint, style = AppTheme.typography.body, color = colors.textSecondary)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = AppTheme.typography.body.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
