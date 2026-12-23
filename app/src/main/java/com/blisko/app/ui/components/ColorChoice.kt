package com.blisko.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme
import com.blisko.app.ui.theme.LocalUiConfig

@Composable
fun ColorChoice(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
) {
    val colors = AppTheme.colors
    val animations = LocalUiConfig.current.animations
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.86f
            selected -> 1.12f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 520f),
        label = "colorScale",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.onSurface else Color.Transparent,
        animationSpec = tween(if (animations) 220 else 0),
        label = "colorBorder",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.3f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "checkScale",
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(if (animations) 180 else 0),
        label = "checkAlpha",
    )
    Box(
        modifier = modifier
            .size(size + 10.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .border(2.dp, borderColor, CircleShape)
            .padding(3.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(lerp(color, Color.White, 0.18f), color, lerp(color, Color.Black, 0.12f)),
                ),
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = checkScale
                scaleY = checkScale
                alpha = checkAlpha
            },
        ) {
            M3Icon(
                imageVector = AppIcons.Check,
                contentDescription = "Wybrany",
                modifier = Modifier.size(size * 0.45f),
                tint = Color.White,
            )
        }
    }
}
