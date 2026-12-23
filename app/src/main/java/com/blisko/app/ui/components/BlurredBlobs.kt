package com.blisko.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.blisko.app.ui.theme.AppColors
import com.blisko.app.ui.theme.AppTheme

@Composable
fun BlurredBlobs(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    colors: AppColors = AppTheme.colors,
) {
    val boost = if (colors.isDark) 1.25f else 1f
    val a = (0.30f * intensity * boost).coerceAtMost(0.60f)
    val b = (0.26f * intensity * boost).coerceAtMost(0.55f)
    val c = (0.22f * intensity * boost).coerceAtMost(0.50f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.62f
        fun blob(color: Color, cx: Float, cy: Float, radius: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color, color.copy(alpha = color.alpha * 0.55f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
        }
        blob(colors.primary.copy(alpha = a), w * 0.12f, h * 0.08f, r)
        blob(colors.tertiary.copy(alpha = b), w * 0.98f, h * 0.30f, r * 0.95f)
        blob(colors.secondary.copy(alpha = c), w * 0.35f, h * 0.78f, r)
        blob(colors.primary.copy(alpha = b * 0.8f), w * 0.95f, h * 0.95f, r * 0.8f)
    }
}
