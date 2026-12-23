package com.blisko.app.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog as M3AlertDialog
import androidx.compose.material3.Badge as M3Badge
import androidx.compose.material3.BadgedBox as M3BadgedBox
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.ButtonDefaults as M3ButtonDefaults
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.CardDefaults as M3CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton as M3Fab
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.IconButtonDefaults as M3IconButtonDefaults
import androidx.compose.material3.LoadingIndicator as M3LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar as M3NavigationBar
import androidx.compose.material3.NavigationBarItem as M3NavigationBarItem
import androidx.compose.material3.OutlinedTextField as M3OutlinedTextField
import androidx.compose.material3.Scaffold as M3Scaffold
import androidx.compose.material3.SegmentedButton as M3SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults as M3SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow as M3SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider as M3Slider
import androidx.compose.material3.Switch as M3Switch
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.TextButton as M3TextButton
import androidx.compose.material3.TopAppBar as M3TopAppBar
import androidx.compose.material3.TopAppBarDefaults as M3TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme
import com.blisko.app.ui.theme.LocalUiConfig
import top.yukonga.miuix.kmp.basic.Badge as MxBadge
import top.yukonga.miuix.kmp.basic.Button as MxButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MxButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MxCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MxCardDefaults
import top.yukonga.miuix.kmp.basic.FloatingActionButton as MxFab
import top.yukonga.miuix.kmp.basic.Icon as MxIcon
import top.yukonga.miuix.kmp.basic.IconButton as MxIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator as MxInfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.NavigationBar as MxNavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem as MxNavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold as MxScaffold
import top.yukonga.miuix.kmp.basic.Slider as MxSlider
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as MxSmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch as MxSwitch
import top.yukonga.miuix.kmp.basic.TabRow as MxTabRow
import top.yukonga.miuix.kmp.basic.Text as MxText
import top.yukonga.miuix.kmp.basic.TextButton as MxTextButton
import top.yukonga.miuix.kmp.basic.TextField as MxTextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog as MxOverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class AppTextStyle { DISPLAY, TITLE, HEADLINE, SUBTITLE, BODY, LABEL, CAPTION }

@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    style: AppTextStyle = AppTextStyle.BODY,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val weight = fontWeight ?: when (style) {
        AppTextStyle.DISPLAY, AppTextStyle.TITLE, AppTextStyle.HEADLINE -> FontWeight.Bold
        AppTextStyle.SUBTITLE, AppTextStyle.LABEL -> FontWeight.Medium
        else -> null
    }
    if (AppTheme.isMiuix) {
        val ts = when (style) {
            AppTextStyle.DISPLAY -> MiuixTheme.textStyles.title1
            AppTextStyle.TITLE -> MiuixTheme.textStyles.title4
            AppTextStyle.HEADLINE -> MiuixTheme.textStyles.headline1
            AppTextStyle.SUBTITLE -> MiuixTheme.textStyles.subtitle
            AppTextStyle.BODY -> MiuixTheme.textStyles.main
            AppTextStyle.LABEL -> MiuixTheme.textStyles.body2
            AppTextStyle.CAPTION -> MiuixTheme.textStyles.footnote1
        }
        MxText(
            text = text,
            modifier = modifier,
            color = color,
            fontWeight = weight,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow,
            style = ts,
        )
    } else {
        val ts = when (style) {
            AppTextStyle.DISPLAY -> MaterialTheme.typography.headlineLarge
            AppTextStyle.TITLE -> MaterialTheme.typography.titleLarge
            AppTextStyle.HEADLINE -> MaterialTheme.typography.titleMedium
            AppTextStyle.SUBTITLE -> MaterialTheme.typography.bodyMedium
            AppTextStyle.BODY -> MaterialTheme.typography.bodyLarge
            AppTextStyle.LABEL -> MaterialTheme.typography.labelLarge
            AppTextStyle.CAPTION -> MaterialTheme.typography.bodySmall
        }
        M3Text(
            text = text,
            modifier = modifier,
            color = color,
            fontWeight = weight,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow,
            style = ts,
        )
    }
}

@Composable
fun DsScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = AppTheme.colors.background,
    content: @Composable (PaddingValues) -> Unit,
) {
    if (AppTheme.isMiuix) {
        MxScaffold(
            modifier = modifier,
            topBar = topBar,
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            containerColor = containerColor,
            content = content,
        )
    } else {
        M3Scaffold(
            modifier = modifier,
            topBar = topBar,
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            containerColor = containerColor,
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DsTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = AppTheme.colors
    if (AppTheme.isMiuix) {
        MxSmallTopAppBar(
            title = title,
            color = colors.background,
            titleColor = colors.onBackground,
            subtitle = subtitle ?: "",
            subtitleColor = colors.onBackgroundVariant,
            navigationIcon = {
                if (onBack != null) {
                    MxIconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp)) {
                        MxIcon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = "Wróć",
                            modifier = Modifier.size(24.dp),
                            tint = colors.onBackground,
                        )
                    }
                }
            },
            actions = actions,
        )
    } else {
        M3TopAppBar(
            title = {
                Column {
                    M3Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrEmpty()) {
                        M3Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                if (onBack != null) {
                    DsIconButton(
                        onClick = onBack,
                        icon = AppIcons.ArrowBack,
                        contentDescription = "Wróć",
                        tint = colors.onBackground,
                    )
                }
            },
            actions = actions,
            colors = M3TopAppBarDefaults.topAppBarColors(
                containerColor = colors.background,
                scrolledContainerColor = colors.background,
            ),
        )
    }
}

@Composable
fun rememberPressScale(interaction: MutableInteractionSource, pressedScale: Float = 0.96f): Float {
    val pressed by interaction.collectIsPressedAsState()
    val enabled = LocalUiConfig.current.animations
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
        label = "pressScale",
    )
    return scale
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    containerColor: Color = AppTheme.colors.surfaceContainer,
    cornerRadius: Dp? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val corner = cornerRadius ?: (20f * LocalUiConfig.current.cornerScale).dp
    if (AppTheme.isMiuix) {
        MxCard(
            modifier = modifier,
            cornerRadius = corner,
            insideMargin = contentPadding,
            colors = MxCardDefaults.defaultColors(
                color = containerColor,
                contentColor = AppTheme.colors.onSurface,
            ),
            onClick = onClick,
            onLongPress = onLongClick,
            content = content,
        )
    } else {
        val shape = RoundedCornerShape(corner)
        val cardColors = M3CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = AppTheme.colors.onSurface,
        )
        val interaction = remember { MutableInteractionSource() }
        val scale = rememberPressScale(interaction, 0.965f)
        val clickModifier = if (onClick != null || onLongClick != null) {
            Modifier
                .clip(shape)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .combinedClickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClick = { onClick?.invoke() },
                    onLongClick = onLongClick,
                )
        } else {
            Modifier
        }
        val borderModifier = Modifier.border(
            width = 1.dp,
            color = AppTheme.colors.outlineVariant.copy(alpha = 0.26f),
            shape = shape,
        )
        M3Card(
            modifier = modifier.then(borderModifier).then(clickModifier),
            shape = shape,
            colors = cardColors,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    }
}

enum class DsButtonStyle { PRIMARY, TONAL, TEXT, DESTRUCTIVE }

@Composable
fun DsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: DsButtonStyle = DsButtonStyle.PRIMARY,
    icon: ImageVector? = null,
) {
    val cs = LocalUiConfig.current.cornerScale
    val colors = AppTheme.colors
    if (AppTheme.isMiuix) {
        if (style == DsButtonStyle.TEXT) {
            MxTextButton(
                text = text,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                colors = MxButtonDefaults.textButtonColors(
                    textColor = if (enabled) colors.primary else colors.onSurfaceVariant,
                ),
            )
            return
        }
        MxButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            cornerRadius = (16f * cs).dp,
            colors = when (style) {
                DsButtonStyle.TONAL -> MxButtonDefaults.buttonColors(
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                )
                DsButtonStyle.DESTRUCTIVE -> MxButtonDefaults.buttonColors(
                    color = colors.error,
                    contentColor = colors.onError,
                )
                else -> MxButtonDefaults.buttonColorsPrimary()
            },
        ) {
            if (icon != null) {
                MxIcon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            MxText(text = text, style = MiuixTheme.textStyles.button)
        }
    } else {
        val shape = RoundedCornerShape((18f * cs).dp)
        if (style == DsButtonStyle.TEXT) {
            M3TextButton(onClick = onClick, modifier = modifier, enabled = enabled) {
                if (icon != null) {
                    M3Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                M3Text(text = text, style = MaterialTheme.typography.labelLarge)
            }
            return
        }
        val interaction = remember { MutableInteractionSource() }
        val scale = rememberPressScale(interaction, 0.95f)
        M3Button(
            onClick = onClick,
            modifier = modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            enabled = enabled,
            shape = shape,
            interactionSource = interaction,
            colors = when (style) {
                DsButtonStyle.TONAL -> M3ButtonDefaults.filledTonalButtonColors()
                DsButtonStyle.DESTRUCTIVE -> M3ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError,
                )
                else -> M3ButtonDefaults.buttonColors()
            },
        ) {
            if (icon != null) {
                M3Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            M3Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun DsIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.colors.onSurface,
    background: Color = Color.Transparent,
    enabled: Boolean = true,
    size: Dp = 44.dp,
) {
    if (AppTheme.isMiuix) {
        MxIconButton(
            onClick = onClick,
            modifier = modifier.size(size),
            enabled = enabled,
            backgroundColor = background,
            cornerRadius = size / 2,
            minHeight = size,
            minWidth = size,
        ) {
            MxIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp),
                tint = tint,
            )
        }
    } else {
        val interaction = remember { MutableInteractionSource() }
        val scale = rememberPressScale(interaction, 0.88f)
        M3IconButton(
            onClick = onClick,
            modifier = modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            enabled = enabled,
            interactionSource = interaction,
            colors = M3IconButtonDefaults.iconButtonColors(
                containerColor = background,
                contentColor = tint,
            ),
        ) {
            M3Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun DsFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    if (AppTheme.isMiuix) {
        MxFab(onClick = onClick, modifier = modifier, containerColor = colors.primary) {
            MxIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(26.dp),
                tint = colors.onPrimary,
            )
        }
    } else {
        val interaction = remember { MutableInteractionSource() }
        val scale = rememberPressScale(interaction, 0.92f)
        M3Fab(
            onClick = onClick,
            modifier = modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            shape = RoundedCornerShape((18f * LocalUiConfig.current.cornerScale).dp),
            containerColor = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
            interactionSource = interaction,
        ) {
            M3Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
fun DsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (AppTheme.isMiuix) {
        MxSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    } else {
        M3Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    }
}

@Composable
fun DsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val cs = LocalUiConfig.current.cornerScale
    val colors = AppTheme.colors
    if (AppTheme.isMiuix) {
        MxTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            cornerRadius = (16f * cs).dp,
            label = placeholder,
            useLabelAsPlaceholder = true,
            enabled = enabled,
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            leadingIcon = leadingIcon?.let {
                {
                    MxIcon(
                        imageVector = it,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 12.dp).size(22.dp),
                        tint = colors.onSurfaceVariant,
                    )
                }
            },
            trailingIcon = trailingIcon,
            visualTransformation = visualTransformation,
        )
    } else {
        M3OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            isError = isError,
            placeholder = { M3Text(text = placeholder, style = MaterialTheme.typography.bodyLarge) },
            leadingIcon = leadingIcon?.let {
                {
                    M3Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                    )
                }
            },
            trailingIcon = trailingIcon,
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape((18f * cs).dp),
        )
    }
}

@Composable
fun DsSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
) {
    if (AppTheme.isMiuix) {
        MxSlider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            valueRange = valueRange,
            steps = steps,
        )
    } else {
        M3Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

@Composable
fun DsSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (AppTheme.isMiuix) {
        MxTabRow(
            tabs = options,
            selectedTabIndex = selectedIndex,
            onTabSelected = onSelect,
            modifier = modifier,
        )
    } else {
        M3SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
            options.forEachIndexed { index, label ->
                M3SegmentedButton(
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    shape = M3SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    label = {
                        M3Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DsLoading(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    color: Color = AppTheme.colors.primary,
) {
    if (AppTheme.isMiuix) {
        MxInfiniteProgressIndicator(modifier = modifier, color = color, size = size)
    } else {
        M3LoadingIndicator(modifier = modifier.size(size), color = color)
    }
}

@Composable
fun DsDialog(
    show: Boolean,
    title: String,
    text: String? = null,
    confirmText: String = "OK",
    dismissText: String? = null,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    if (!show) return
    val colors = AppTheme.colors
    val cs = LocalUiConfig.current.cornerScale
    if (AppTheme.isMiuix) {
        MxOverlayDialog(
            show = show,
            title = title,
            summary = text,
            onDismissRequest = onDismiss,
            cornerRadius = (24f * cs).dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                extraContent?.invoke(this)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (dismissText != null) {
                        MxTextButton(
                            text = dismissText,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            colors = MxButtonDefaults.textButtonColors(textColor = colors.onSurfaceVariant),
                        )
                    }
                    MxButton(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        cornerRadius = (14f * cs).dp,
                        colors = if (destructive) {
                            MxButtonDefaults.buttonColors(color = colors.error, contentColor = colors.onError)
                        } else {
                            MxButtonDefaults.buttonColorsPrimary()
                        },
                    ) {
                        MxText(text = confirmText)
                    }
                }
            }
        }
    } else {
        M3AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                M3TextButton(
                    onClick = onConfirm,
                    colors = if (destructive) {
                        M3ButtonDefaults.textButtonColors(contentColor = colors.error)
                    } else {
                        M3ButtonDefaults.textButtonColors()
                    },
                ) {
                    M3Text(confirmText)
                }
            },
            dismissButton = dismissText?.let { label ->
                {
                    M3TextButton(onClick = onDismiss) {
                        M3Text(label)
                    }
                }
            },
            title = { M3Text(title) },
            text = if (text != null || extraContent != null) {
                {
                    Column {
                        if (text != null) M3Text(text)
                        extraContent?.invoke(this)
                    }
                }
            } else {
                null
            },
        )
    }
}

data class DsNavItem(
    val label: String,
    val icon: ImageVector,
    val badge: Int = 0,
)

@Composable
fun DsNavigationBar(
    items: List<DsNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    if (AppTheme.isMiuix) {
        MxNavigationBar(
            modifier = modifier,
            color = colors.surface,
            showDivider = true,
        ) {
            items.forEachIndexed { index, item ->
                MxNavigationBarItem(
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    icon = item.icon,
                    label = item.label,
                    badge = if (item.badge > 0) {
                        {
                            MxBadge {
                                MxText(
                                    text = if (item.badge > 99) "99+" else item.badge.toString(),
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            }
        }
    } else {
        M3NavigationBar(
            modifier = modifier,
            containerColor = colors.surfaceContainer,
        ) {
            items.forEachIndexed { index, item ->
                M3NavigationBarItem(
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    icon = {
                        if (item.badge > 0) {
                            M3BadgedBox(
                                badge = {
                                    M3Badge {
                                        M3Text(text = if (item.badge > 99) "99+" else item.badge.toString())
                                    }
                                },
                            ) {
                                M3Icon(imageVector = item.icon, contentDescription = item.label)
                            }
                        } else {
                            M3Icon(imageVector = item.icon, contentDescription = item.label)
                        }
                    },
                    label = { M3Text(item.label) },
                )
            }
        }
    }
}

@Composable
fun DsFloatingNavBar(
    items: List<DsNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val animations = LocalUiConfig.current.animations
    val shape = RoundedCornerShape(32.dp)
    val highlight = if (colors.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.75f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = colors.primary.copy(alpha = 0.35f),
                spotColor = colors.primary.copy(alpha = 0.45f),
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.surfaceContainerHigh.copy(alpha = if (colors.isDark) 0.82f else 0.86f),
                        colors.surfaceContainer.copy(alpha = if (colors.isDark) 0.72f else 0.78f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(highlight, colors.outlineVariant.copy(alpha = 0.35f)),
                ),
                shape = shape,
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (animations && pressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 650f),
                    label = "navPress",
                )
                val weight by animateFloatAsState(
                    targetValue = if (selected) 1.6f else 1f,
                    animationSpec = if (animations) spring(dampingRatio = 0.72f, stiffness = 380f) else tween(0),
                    label = "navWeight",
                )
                val bg by animateColorAsState(
                    targetValue = if (selected) colors.primaryContainer else Color.Transparent,
                    animationSpec = tween(if (animations) 260 else 0),
                    label = "navBg",
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    animationSpec = tween(if (animations) 220 else 0),
                    label = "navTint",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.1f else 1f,
                    animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
                    label = "navIcon",
                )
                Row(
                    modifier = Modifier
                        .weight(weight)
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .background(bg)
                        .clickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                        ) { onSelect(index) }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    M3Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                        tint = tint,
                    )
                    AnimatedVisibility(
                        visible = item.badge > 0,
                        enter = if (animations) {
                            fadeIn(tween(160)) + scaleIn(
                                initialScale = 0.5f,
                                animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
                            )
                        } else {
                            fadeIn(tween(0))
                        },
                        exit = if (animations) fadeOut(tween(120)) + scaleOut(targetScale = 0.5f) else fadeOut(tween(0)),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(17.dp)
                                    .clip(CircleShape)
                                    .background(colors.error),
                                contentAlignment = Alignment.Center,
                            ) {
                                M3Text(
                                    text = if (item.badge > 9) "9+" else item.badge.toString(),
                                    color = colors.onError,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = selected,
                        enter = if (animations) {
                            fadeIn(tween(200, delayMillis = 50)) + expandHorizontally(
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                            )
                        } else {
                            fadeIn(tween(0))
                        },
                        exit = if (animations) {
                            fadeOut(tween(90)) + shrinkHorizontally(animationSpec = tween(150))
                        } else {
                            fadeOut(tween(0))
                        },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(6.dp))
                            AppText(
                                text = item.label,
                                style = AppTextStyle.CAPTION,
                                color = colors.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
