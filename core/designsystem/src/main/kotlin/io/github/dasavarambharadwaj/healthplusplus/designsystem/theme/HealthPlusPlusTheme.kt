package io.github.dasavarambharadwaj.healthplusplus.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthExtendedColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthFocusPalettes
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSeedPalettes
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthThemeMode
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthThemeSeed
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthTypography
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LightHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthFocusColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.SeedPalette

val HealthShapes = Shapes(
    small = RoundedCornerShape(HealthRadii.Small),
    medium = RoundedCornerShape(HealthRadii.Medium),
    large = RoundedCornerShape(HealthRadii.Large),
    extraLarge = RoundedCornerShape(HealthRadii.ExtraLarge),
)

private fun SeedPalette.toLightColorScheme(): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = primarySoft,
    onSecondary = onPrimary,
    secondaryContainer = trackBg,
    onSecondaryContainer = inkPrimary,
    background = surfaceBase,
    onBackground = inkPrimary,
    surface = surfaceBase,
    onSurface = inkPrimary,
    surfaceVariant = surfaceContainer,
    onSurfaceVariant = inkSecondary,
    surfaceContainerLowest = surfaceBase,
    surfaceContainerLow = surfaceBase,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHigh,
    outline = borderSubtle,
    outlineVariant = borderSubtle,
)

private fun SeedPalette.toDarkColorScheme(amoled: Boolean): ColorScheme {
    val baseSurface = if (amoled) HealthSeedPalettes.AmoledSurface else surfaceBase
    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = primarySoft,
        onSecondary = onPrimary,
        secondaryContainer = trackBg,
        onSecondaryContainer = inkPrimary,
        background = baseSurface,
        onBackground = inkPrimary,
        surface = baseSurface,
        onSurface = inkPrimary,
        surfaceVariant = surfaceContainer,
        onSurfaceVariant = inkSecondary,
        surfaceContainerLowest = baseSurface,
        surfaceContainerLow = baseSurface,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHigh,
        outline = borderSubtle,
        outlineVariant = borderSubtle,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HealthPlusPlusTheme(
    themeMode: HealthThemeMode = HealthThemeMode.SYSTEM,
    seed: HealthThemeSeed = HealthThemeSeed.SAGE,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        HealthThemeMode.SYSTEM -> isSystemInDarkTheme()
        HealthThemeMode.LIGHT -> false
        HealthThemeMode.DARK, HealthThemeMode.AMOLED -> true
    }
    val isAmoled = themeMode == HealthThemeMode.AMOLED
    val context = LocalContext.current

    val palette = HealthSeedPalettes.paletteFor(seed = seed, isDark = isDark)
    val baseScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (isDark) palette.toDarkColorScheme(amoled = isAmoled) else palette.toLightColorScheme()
    }

    val colorScheme = remember(baseScheme, isAmoled) {
        if (isAmoled) {
            baseScheme.copy(
                background = HealthSeedPalettes.AmoledSurface,
                surface = HealthSeedPalettes.AmoledSurface,
                surfaceContainerLowest = HealthSeedPalettes.AmoledSurface,
                surfaceContainerLow = HealthSeedPalettes.AmoledSurface,
                surfaceContainer = HealthSeedPalettes.AmoledSurface,
            )
        } else {
            baseScheme
        }
    }

    val extendedColors = remember(colorScheme, palette, useDynamicColor, isAmoled) {
        HealthExtendedColors(
            surfaceBase = if (isAmoled) HealthSeedPalettes.AmoledSurface else colorScheme.background,
            surfaceContainer = colorScheme.surfaceContainer,
            surfaceContainerHigh = colorScheme.surfaceContainerHigh,
            primarySoft = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                colorScheme.primary.copy(alpha = 0.72f)
            } else {
                palette.primarySoft
            },
            trackBg = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                colorScheme.surfaceContainerHigh
            } else {
                palette.trackBg
            },
            inkPrimary = colorScheme.onBackground,
            inkSecondary = colorScheme.onSurfaceVariant,
            borderSubtle = colorScheme.outlineVariant,
        )
    }

    // Derive ALL of Today's surfaces, tiles, and category accents from colorScheme so the
    // selected theme (Purple/Sage/Ocean/Terracotta/Dynamic/AMOLED) governs the ENTIRE app —
    // zero hardcoded green/teal/amber/purple/blue category overrides!
    val baseFocusColors = if (isDark) HealthFocusPalettes.Dark else HealthFocusPalettes.Light
    val focusColors = remember(baseFocusColors, colorScheme, isAmoled, isDark) {
        val primary = colorScheme.primary
        val primaryContainer = colorScheme.primaryContainer
        val onPrimaryContainer = colorScheme.onPrimaryContainer
        val secondary = colorScheme.secondary
        val secondaryContainer = colorScheme.secondaryContainer
        val surfaceContainer = colorScheme.surfaceContainer
        val surfaceContainerHigh = colorScheme.surfaceContainerHigh
        val tonalFill = if (isDark) primaryContainer else primaryContainer
        val tonalTrack = if (isDark) surfaceContainerHigh else colorScheme.surfaceVariant
        val tonalIconBg = primary.copy(alpha = if (isDark) 0.22f else 0.14f)
        val uniformPalette = baseFocusColors.teal.copy(
            fill = tonalFill,
            track = tonalTrack,
            bright = primary,
            iconBg = tonalIconBg,
        )
        baseFocusColors.copy(
            background = if (isAmoled) HealthSeedPalettes.AmoledSurface else colorScheme.background,
            surface = surfaceContainer,
            surfaceEmpty = if (isAmoled) HealthSeedPalettes.AmoledSurface else colorScheme.surfaceVariant,
            surfaceHigh = surfaceContainerHigh,
            teal = uniformPalette,
            amber = uniformPalette.copy(
                fill = secondaryContainer,
                bright = secondary,
            ),
            purple = uniformPalette,
            blue = uniformPalette,
            editPillBg = primaryContainer,
            editPillInk = onPrimaryContainer,
            addBadgeBg = primary,
            chipDarkBg = surfaceContainerHigh,
            neutralIconBg = colorScheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.08f),
            greenIcon = primary,
            blueIcon = primary,
            labelOnFilled = onPrimaryContainer.copy(alpha = 0.78f),
            valueOnFilled = onPrimaryContainer,
        )
    }

    val baseChartTokens = if (isDark) HealthChartTokens() else LightHealthChartTokens
    val chartTokens = remember(baseChartTokens, colorScheme, isAmoled, isDark) {
        val primary = colorScheme.primary
        val primaryContainer = colorScheme.primaryContainer
        val onPrimary = colorScheme.onPrimary
        val onPrimaryContainer = colorScheme.onPrimaryContainer
        val secondary = colorScheme.secondary
        val surfaceVariant = colorScheme.surfaceVariant
        val onSurfaceVariant = colorScheme.onSurfaceVariant
        val bandTint = primary.copy(alpha = if (isDark) 0.18f else 0.14f)
        baseChartTokens.copy(
            canvas = if (isAmoled) HealthSeedPalettes.AmoledSurface else colorScheme.background,
            card = colorScheme.surfaceContainer,
            cardSubtle = if (isAmoled) HealthSeedPalettes.AmoledSurface else surfaceVariant,
            pillSurface = colorScheme.surfaceContainerHigh,
            pillSelectedBg = primary,
            pillSelectedInk = onPrimary,
            chipSelectedBg = primaryContainer,
            chipSelectedInk = onPrimaryContainer,
            linkAccent = primary,
            inRangeGreen = primary,
            inRangeBand = bandTint,
            outOfRangeAmber = onSurfaceVariant,
            exerciseTeal = primary,
            exerciseTealTrack = bandTint,
            sleepAwake = onSurfaceVariant.copy(alpha = 0.55f),
            sleepRem = primary.copy(alpha = 0.60f),
            sleepLight = primary.copy(alpha = 0.80f),
            sleepDeep = primary,
            sleepTrack = colorScheme.surfaceContainerHigh,
            zoneLight = primary.copy(alpha = 0.42f),
            zoneModerate = primary.copy(alpha = 0.62f),
            zoneVigorous = primary.copy(alpha = 0.82f),
            zonePeak = primary,
            scrubLine = colorScheme.onBackground,
            textPrimary = colorScheme.onBackground,
            textSecondary = onSurfaceVariant,
            divider = colorScheme.outlineVariant,
        )
    }

    CompositionLocalProvider(
        LocalHealthColors provides extendedColors,
        LocalHealthFocusColors provides focusColors,
        LocalHealthChartTokens provides chartTokens,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = HealthTypography,
            shapes = HealthShapes,
            content = content,
        )
    }
}
