package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MidadTheme

@Composable
fun Modifier.atelierPaperBackdrop(): Modifier {
    val colors = MidadTheme.colors
    val glowColor = if (colors.isDark) {
        colors.accent.copy(alpha = 0.06f)
    } else {
        colors.vellum.copy(alpha = 0.72f)
    }
    val cornerWarmth = if (colors.isDark) {
        colors.verified.copy(alpha = 0.04f)
    } else {
        colors.accent.copy(alpha = 0.035f)
    }
    val ruleColor = colors.rule.copy(alpha = if (colors.isDark) 0.25f else 0.42f)

    return this
        .background(colors.canvas)
        .drawBehind {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.12f),
                    radius = size.maxDimension * 0.65f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(cornerWarmth, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.88f),
                    radius = size.maxDimension * 0.55f
                )
            )
            // Subtle architectural notebook margin hairlines at top and side
            val marginX = 16.dp.toPx()
            drawLine(
                color = ruleColor,
                start = Offset(marginX, 0f),
                end = Offset(marginX, size.height),
                strokeWidth = 0.75.dp.toPx()
            )
        }
}

@Composable
fun CalligraphyNibEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    inkColor: Color = MidadTheme.colors.inkPrimary,
    accentColor: Color = MidadTheme.colors.accent
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val nibPath = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.82f, h * 0.52f)
            lineTo(w * 0.68f, h * 0.84f)
            lineTo(w * 0.32f, h * 0.84f)
            lineTo(w * 0.18f, h * 0.52f)
            close()
        }
        drawPath(
            path = nibPath,
            color = inkColor,
            style = Stroke(width = w * 0.085f)
        )
        drawLine(
            color = inkColor,
            start = Offset(w * 0.50f, h * 0.08f),
            end = Offset(w * 0.50f, h * 0.52f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = accentColor,
            radius = w * 0.115f,
            center = Offset(w * 0.50f, h * 0.55f)
        )
        drawLine(
            color = inkColor,
            start = Offset(w * 0.30f, h * 0.94f),
            end = Offset(w * 0.70f, h * 0.94f),
            strokeWidth = w * 0.085f,
            cap = StrokeCap.Round
        )
    }
}
