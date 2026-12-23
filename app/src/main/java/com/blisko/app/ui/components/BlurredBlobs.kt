package com.blisko.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.blisko.app.ui.theme.AppColors
import com.blisko.app.ui.theme.AppTheme
import com.blisko.app.ui.theme.LocalUiConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
    val animated = LocalUiConfig.current.animations
    val phase = if (animated) {
        val transition = rememberInfiniteTransition(label = "blobs")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(durationMillis = 26000, easing = LinearEasing)),
            label = "phase",
        )
        value
    } else 0f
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
        val s1 = sin(phase)
        val c1 = cos(phase)
        val s2 = sin(phase * 1.31f + 0.9f)
        val c2 = cos(phase * 1.31f + 0.9f)
        val s3 = sin(phase * 0.73f + 2.1f)
        blob(colors.primary.copy(alpha = a * (0.9f + 0.1f * s2)), w * (0.12f + 0.05f * s1), h * (0.08f + 0.03f * c1), r * (1f + 0.08f * s2))
        blob(colors.tertiary.copy(alpha = b * (0.9f + 0.1f * s3)), w * (0.98f + 0.04f * c1), h * (0.30f + 0.05f * s2), r * (0.95f + 0.07f * c2))
        blob(colors.secondary.copy(alpha = c * (0.9f + 0.1f * s1)), w * (0.35f + 0.05f * c2), h * (0.78f + 0.04f * s1), r * (1f + 0.06f * s3))
        blob(colors.primary.copy(alpha = b * 0.8f * (0.9f + 0.1f * c2)), w * (0.95f + 0.03f * s3), h * (0.95f + 0.03f * c1), r * (0.8f + 0.06f * s2))
    }
}
