package com.blisko.app.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsCard
import com.blisko.app.ui.design.DsSwitch
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme
import com.blisko.app.ui.theme.LocalUiConfig
import com.blisko.app.util.decodeAvatarBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val AvatarPalette = listOf(
    Color(0xFF6750A4),
    Color(0xFF1E88E5),
    Color(0xFF00897B),
    Color(0xFF2E9E5B),
    Color(0xFFF4511E),
    Color(0xFFD81B60),
    Color(0xFF8E24AA),
    Color(0xFF546E7A),
)

private fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (parts.isEmpty()) return "?"
    return parts.take(2).joinToString("") { it.first().uppercaseChar().toString() }
}

@Composable
fun Avatar(
    name: String,
    colorIndex: Int,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    online: Boolean? = null,
    imageData: String = "",
) {
    val bg = AvatarPalette[((colorIndex % AvatarPalette.size) + AvatarPalette.size) % AvatarPalette.size]
    val initials = remember(name) { initialsOf(name) }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, imageData) {
        value = if (imageData.isEmpty()) null else withContext(Dispatchers.Default) { decodeAvatarBitmap(imageData) }
    }
    val animations = LocalUiConfig.current.animations
    val dotColor by animateColorAsState(
        targetValue = if (online == true) Color(0xFF2ECC71) else Color(0xFF9AA0A6),
        animationSpec = tween(if (animations) 320 else 0),
        label = "onlineDot",
    )
    val dotScale by animateFloatAsState(
        targetValue = if (online == true) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 480f),
        label = "dotScale",
    )
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(lerp(bg, Color.White, 0.22f), bg, lerp(bg, Color.Black, 0.14f)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(
                targetState = bitmap,
                animationSpec = tween(if (animations) 260 else 0),
                modifier = Modifier.fillMaxSize(),
                label = "avatar",
            ) { bmp ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                    } else {
                        M3Text(
                            text = initials,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (size.value * 0.36f).sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (online != null) {
            val dot = maxOf(11.dp, size * 0.28f)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dot)
                    .graphicsLayer {
                        scaleX = dotScale
                        scaleY = dotScale
                    }
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(2.dp, AppTheme.colors.background, CircleShape),
            )
        }
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AppText(text = title, style = AppTextStyle.DISPLAY)
            if (!subtitle.isNullOrEmpty()) {
                AppText(
                    text = subtitle,
                    style = AppTextStyle.SUBTITLE,
                    color = AppTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(AppTheme.colors.divider.copy(alpha = 0.6f)),
    )
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    titleColor: Color = AppTheme.colors.onSurface,
    leadingIcon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppTheme.colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                M3Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = AppTheme.colors.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            AppText(text = title, style = AppTextStyle.BODY, color = titleColor, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrEmpty()) {
                AppText(
                    text = subtitle,
                    style = AppTextStyle.CAPTION,
                    color = AppTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    SettingRow(
        title = title,
        subtitle = subtitle,
        titleColor = if (enabled) AppTheme.colors.onSurface else AppTheme.colors.onSurfaceVariant,
        leadingIcon = leadingIcon,
        trailing = {
            DsSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

@Composable
fun SettingClickRow(
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    titleColor: Color = AppTheme.colors.onSurface,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val animations = LocalUiConfig.current.animations
    val scale by animateFloatAsState(
        targetValue = if (animations && pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 650f),
        label = "rowPress",
    )
    SettingRow(
        title = title,
        subtitle = subtitle,
        titleColor = titleColor,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick),
        leadingIcon = leadingIcon,
        trailing = {
            if (trailingContent != null) {
                trailingContent()
            } else {
                M3Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = AppTheme.colors.onSurfaceVariant,
                )
            }
        },
    )
}

@Composable
fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 16.dp)) {
        AppText(
            text = title.uppercase(),
            style = AppTextStyle.CAPTION,
            color = AppTheme.colors.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        )
        DsCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp),
            content = content,
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val animations = LocalUiConfig.current.animations
    val float: Float
    val halo: Float
    if (animations) {
        val transition = rememberInfiniteTransition(label = "empty")
        float = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "float",
        ).value
        halo = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "halo",
        ).value
    } else {
        float = 0f
        halo = 0f
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        val s = 0.9f + 0.18f * halo
                        scaleX = s
                        scaleY = s
                        alpha = 0.30f * (1f - halo) + 0.08f
                    }
                    .clip(CircleShape)
                    .background(colors.primary),
            )
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        val s = 1f + 0.03f * float
                        scaleX = s
                        scaleY = s
                        translationY = -5.dp.toPx() * float
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(colors.primaryContainer, colors.tertiaryContainer),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                M3Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = colors.onPrimaryContainer,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        AppText(text = title, style = AppTextStyle.TITLE, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        AppText(
            text = description,
            style = AppTextStyle.SUBTITLE,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
