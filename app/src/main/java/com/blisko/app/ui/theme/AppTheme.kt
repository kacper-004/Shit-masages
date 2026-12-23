package com.blisko.app.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.blisko.app.data.AppSettings
import com.blisko.app.data.BubbleStyle
import com.blisko.app.data.DesignSystem
import com.blisko.app.data.PaletteId
import com.blisko.app.data.ThemeMode
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.DynamicScheme
import com.materialkolor.scheme.SchemeTonalSpot
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors

@Immutable
data class AppColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val onBackgroundVariant: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
    val divider: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val scrim: Color,
    val isDark: Boolean,
    val design: DesignSystem,
)

@Immutable
data class UiConfig(
    val cornerScale: Float = 1f,
    val animations: Boolean = true,
    val bubbleStyle: BubbleStyle = BubbleStyle.ROUNDED,
)

val LocalDesignSystem = compositionLocalOf { DesignSystem.MATERIAL }
val LocalUiConfig = compositionLocalOf { UiConfig() }
val LocalAppColors = compositionLocalOf { materialAppColors(lightColorScheme(), false) }

object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable get() = LocalAppColors.current

    val design: DesignSystem
        @Composable @ReadOnlyComposable get() = LocalDesignSystem.current

    val isMiuix: Boolean
        @Composable @ReadOnlyComposable get() = LocalDesignSystem.current == DesignSystem.MIUIX

    val ui: UiConfig
        @Composable @ReadOnlyComposable get() = LocalUiConfig.current
}

fun materialAppColors(s: ColorScheme, dark: Boolean): AppColors = AppColors(
    primary = s.primary,
    onPrimary = s.onPrimary,
    primaryContainer = s.primaryContainer,
    onPrimaryContainer = s.onPrimaryContainer,
    secondary = s.secondary,
    onSecondary = s.onSecondary,
    secondaryContainer = s.secondaryContainer,
    onSecondaryContainer = s.onSecondaryContainer,
    tertiary = s.tertiary,
    onTertiary = s.onTertiary,
    tertiaryContainer = s.tertiaryContainer,
    onTertiaryContainer = s.onTertiaryContainer,
    background = s.background,
    onBackground = s.onBackground,
    onBackgroundVariant = s.onSurfaceVariant,
    surface = s.surface,
    onSurface = s.onSurface,
    surfaceVariant = s.surfaceVariant,
    onSurfaceVariant = s.onSurfaceVariant,
    surfaceContainerLow = s.surfaceContainerLow,
    surfaceContainer = s.surfaceContainer,
    surfaceContainerHigh = s.surfaceContainerHigh,
    surfaceContainerHighest = s.surfaceContainerHighest,
    outline = s.outline,
    outlineVariant = s.outlineVariant,
    divider = s.outlineVariant,
    error = s.error,
    onError = s.onError,
    errorContainer = s.errorContainer,
    onErrorContainer = s.onErrorContainer,
    inverseSurface = s.inverseSurface,
    inverseOnSurface = s.inverseOnSurface,
    scrim = s.scrim,
    isDark = dark,
    design = DesignSystem.MATERIAL,
)

fun miuixAppColors(c: MiuixColors, dark: Boolean, amoled: Boolean): AppColors = AppColors(
    primary = c.primary,
    onPrimary = c.onPrimary,
    primaryContainer = c.primaryContainer,
    onPrimaryContainer = c.onPrimaryContainer,
    secondary = c.secondary,
    onSecondary = c.onSecondary,
    secondaryContainer = c.secondaryContainer,
    onSecondaryContainer = c.onSurfaceContainer,
    tertiary = c.primary,
    onTertiary = c.onPrimary,
    tertiaryContainer = c.tertiaryContainer,
    onTertiaryContainer = c.onTertiaryContainer,
    background = if (amoled) Color.Black else c.background,
    onBackground = c.onBackground,
    onBackgroundVariant = c.onBackgroundVariant,
    surface = if (amoled) Color.Black else c.surface,
    onSurface = c.onSurface,
    surfaceVariant = c.surfaceVariant,
    onSurfaceVariant = c.onSurfaceVariantSummary,
    surfaceContainerLow = c.surfaceContainer,
    surfaceContainer = c.surfaceContainer,
    surfaceContainerHigh = c.surfaceContainerHigh,
    surfaceContainerHighest = c.surfaceContainerHighest,
    outline = c.outline,
    outlineVariant = c.dividerLine,
    divider = c.dividerLine,
    error = c.error,
    onError = c.onError,
    errorContainer = c.errorContainer,
    onErrorContainer = c.onErrorContainer,
    inverseSurface = c.onBackground,
    inverseOnSurface = c.background,
    scrim = c.windowDimming,
    isDark = dark,
    design = DesignSystem.MIUIX,
)

private fun seedMaterialScheme(seed: Long, dark: Boolean): ColorScheme = runCatching {
    val hct = Hct.fromInt(seed.toInt())
    val dyn = SchemeTonalSpot(
        hct,
        dark,
        0.0,
        ColorSpec.SpecVersion.SPEC_2025,
        DynamicScheme.Platform.PHONE,
    )
    val base = if (dark) darkColorScheme() else lightColorScheme()
    base.copy(
        primary = Color(dyn.primary),
        onPrimary = Color(dyn.onPrimary),
        primaryContainer = Color(dyn.primaryContainer),
        onPrimaryContainer = Color(dyn.onPrimaryContainer),
        inversePrimary = Color(dyn.inversePrimary),
        secondary = Color(dyn.secondary),
        onSecondary = Color(dyn.onSecondary),
        secondaryContainer = Color(dyn.secondaryContainer),
        onSecondaryContainer = Color(dyn.onSecondaryContainer),
        tertiary = Color(dyn.tertiary),
        onTertiary = Color(dyn.onTertiary),
        tertiaryContainer = Color(dyn.tertiaryContainer),
        onTertiaryContainer = Color(dyn.onTertiaryContainer),
        background = Color(dyn.background),
        onBackground = Color(dyn.onBackground),
        surface = Color(dyn.surface),
        onSurface = Color(dyn.onSurface),
        surfaceVariant = Color(dyn.surfaceVariant),
        onSurfaceVariant = Color(dyn.onSurfaceVariant),
        surfaceTint = Color(dyn.surfaceTint),
        inverseSurface = Color(dyn.inverseSurface),
        inverseOnSurface = Color(dyn.inverseOnSurface),
        error = Color(dyn.error),
        onError = Color(dyn.onError),
        errorContainer = Color(dyn.errorContainer),
        onErrorContainer = Color(dyn.onErrorContainer),
        outline = Color(dyn.outline),
        outlineVariant = Color(dyn.outlineVariant),
        scrim = Color(dyn.scrim),
        surfaceBright = Color(dyn.surfaceBright),
        surfaceDim = Color(dyn.surfaceDim),
        surfaceContainer = Color(dyn.surfaceContainer),
        surfaceContainerHigh = Color(dyn.surfaceContainerHigh),
        surfaceContainerHighest = Color(dyn.surfaceContainerHighest),
        surfaceContainerLow = Color(dyn.surfaceContainerLow),
        surfaceContainerLowest = Color(dyn.surfaceContainerLowest),
        primaryFixed = Color(dyn.primaryFixed),
        primaryFixedDim = Color(dyn.primaryFixedDim),
        onPrimaryFixed = Color(dyn.onPrimaryFixed),
        onPrimaryFixedVariant = Color(dyn.onPrimaryFixedVariant),
        secondaryFixed = Color(dyn.secondaryFixed),
        secondaryFixedDim = Color(dyn.secondaryFixedDim),
        onSecondaryFixed = Color(dyn.onSecondaryFixed),
        onSecondaryFixedVariant = Color(dyn.onSecondaryFixedVariant),
        tertiaryFixed = Color(dyn.tertiaryFixed),
        tertiaryFixedDim = Color(dyn.tertiaryFixedDim),
        onTertiaryFixed = Color(dyn.onTertiaryFixed),
        onTertiaryFixedVariant = Color(dyn.onTertiaryFixedVariant),
    )
}.getOrElse { if (dark) darkColorScheme() else lightColorScheme() }

private fun materialScheme(
    context: Context,
    palette: PaletteId,
    dark: Boolean,
    dynamic: Boolean,
    amoled: Boolean,
): ColorScheme {
    val base = when {
        dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> seedMaterialScheme(palette.seed, dark)
    }
    if (!amoled) return base
    return base.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0B0B0B),
        surfaceContainer = Color(0xFF101010),
        surfaceContainerHigh = Color(0xFF161616),
        surfaceContainerHighest = Color(0xFF1C1C1C),
        surfaceBright = Color(0xFF242424),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BliskoTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val canDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val useDynamic = settings.dynamicColor && canDynamic
    val amoled = settings.amoledBlack && dark

    val baseDensity = LocalDensity.current
    val density = remember(baseDensity, settings.fontScale) {
        Density(baseDensity.density, baseDensity.fontScale * settings.fontScale)
    }
    val uiConfig = UiConfig(
        cornerScale = settings.cornerScale,
        animations = settings.animations,
        bubbleStyle = settings.bubbleStyle,
    )

    when (settings.design) {
        DesignSystem.MATERIAL -> {
            val scheme = remember(context, settings.palette, dark, useDynamic, amoled) {
                materialScheme(context.applicationContext, settings.palette, dark, useDynamic, amoled)
            }
            val motion = if (settings.animations) MotionScheme.expressive() else MotionScheme.standard()
            MaterialExpressiveTheme(colorScheme = scheme, motionScheme = motion) {
                CompositionLocalProvider(
                    LocalDesignSystem provides DesignSystem.MATERIAL,
                    LocalAppColors provides materialAppColors(scheme, dark),
                    LocalUiConfig provides uiConfig,
                    LocalDensity provides density,
                ) { content() }
            }
        }
        DesignSystem.MIUIX -> {
            val mode = when {
                useDynamic -> ColorSchemeMode.MonetSystem
                dark -> ColorSchemeMode.MonetDark
                else -> ColorSchemeMode.MonetLight
            }
            val keyColor = if (useDynamic) null else Color(settings.palette.seed)
            val controller = remember(mode, keyColor, dark) {
                ThemeController(
                    colorSchemeMode = mode,
                    keyColor = keyColor,
                    colorSpec = ThemeColorSpec.Spec2025,
                    paletteStyle = ThemePaletteStyle.TonalSpot,
                    isDark = dark,
                )
            }
            MiuixTheme(controller = controller) {
                val colors = miuixAppColors(MiuixTheme.colorScheme, dark, amoled)
                CompositionLocalProvider(
                    LocalDesignSystem provides DesignSystem.MIUIX,
                    LocalAppColors provides colors,
                    LocalUiConfig provides uiConfig,
                    LocalDensity provides density,
                ) { content() }
            }
        }
    }
}
