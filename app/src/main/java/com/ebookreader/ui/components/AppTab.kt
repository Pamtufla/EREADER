package com.ebookreader.ui.components

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ebookreader.ui.theme.AppShapes
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.Spacing
import com.ebookreader.ui.theme.ThemeMode

/** Opción seleccionable con subrayado de acento. */
@Composable
fun AppTab(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val motion = AppTheme.motion
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.textSecondary,
        animationSpec = motion.micro<Color>(),
        label = "tab-color",
    )
    val underline by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = motion.micro<Float>(),
        label = "tab-underline",
    )
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(label, style = AppTheme.typography.label, color = textColor)
        Spacer(Modifier.height(Spacing.xs))
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .graphicsLayer { alpha = underline }
                .background(colors.accent)
        )
    }
}

/** Acción de texto sin fondo, con feedback sutil al presionar. */
@Composable
fun AppTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.colors.textPrimary,
    description: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val a by animateFloatAsState(
        targetValue = if (pressed) 0.6f else 1f,
        animationSpec = AppTheme.motion.micro<Float>(),
        label = "action-alpha",
    )
    Box(
        modifier = modifier
            .graphicsLayer { alpha = a }
            .semantics { if (description != null) contentDescription = description }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = Spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = AppTheme.typography.label, color = color)
    }
}

/** Selector de tema: cuatro opciones en un recuadro; la elegida se rellena con el color de acento. */
@Composable
fun ThemeSelector(mode: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(AppShapes.medium)
            .border(1.dp, colors.divider, AppShapes.medium),
    ) {
        ThemeMode.entries.forEach { m ->
            ThemeSegment(label = m.label, selected = m == mode, onClick = { onChange(m) })
        }
    }
}

@Composable
private fun RowScope.ThemeSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val motion = AppTheme.motion
    val background by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.surface,
        animationSpec = motion.micro<Color>(),
        label = "segment-background",
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .background(background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .defaultMinSize(minHeight = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = AppTheme.typography.label,
            color = if (selected) colors.onAccent else colors.textPrimary,
        )
    }
}
