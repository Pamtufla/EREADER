package com.ebookreader.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ebookreader.ui.theme.AppTheme

/** Cinta de marcador: se rellena con el acento y "asienta" con un ligero cambio de escala al activarse. */
@Composable
fun BookmarkGlyph(active: Boolean, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val motion = AppTheme.motion
    val fill by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = motion.micro<Float>(),
        label = "bookmark-fill",
    )
    val scale by animateFloatAsState(
        targetValue = if (active) 1f else 0.92f,
        animationSpec = motion.micro<Float>(),
        label = "bookmark-scale",
    )
    val outline = if (active) colors.accent else colors.textSecondary
    val accent = colors.accent
    Canvas(modifier.size(24.dp).graphicsLayer { scaleX = scale; scaleY = scale }) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.25f, h * 0.12f)
            lineTo(w * 0.75f, h * 0.12f)
            lineTo(w * 0.75f, h * 0.88f)
            lineTo(w * 0.5f, h * 0.68f)
            lineTo(w * 0.25f, h * 0.88f)
            close()
        }
        drawPath(path, accent.copy(alpha = fill))
        drawPath(path, outline, style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))
    }
}

@Composable
fun BookmarkButton(active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = if (active) "Quitar marcador" else "Añadir marcador" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BookmarkGlyph(active)
    }
}
