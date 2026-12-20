package io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Monochrome static seed palettes from DESIGN.md used when dynamic wallpaper color is disabled
 * or unavailable (API < 31).
 */
enum class HealthThemeSeed {
    SAGE,
    OCEAN,
    TERRACOTTA,
    LILAC,
}

enum class HealthThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED,
}

object HealthSpacing {
    val Space1 = 4.dp
    val Space2 = 8.dp
    val Space3 = 12.dp
    val Space4 = 18.dp
    val Space5 = 22.dp
    val Space6 = 32.dp
    val CompactHorizontalMargin = 20.dp
}

object HealthRadii {
    val Small = 12.dp
    val Medium = 20.dp
    val Large = 24.dp
    val ExtraLarge = 34.dp
}

object HealthStatusColors {
    val RecoveryHigh = Color(0xFF2E7D32)
    val RecoveryMid = Color(0xFFD97706)
    val Alert = Color(0xFFBA1A1A)
}

@Immutable
data class HealthExtendedColors(
    val surfaceBase: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val primarySoft: Color,
    val trackBg: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val borderSubtle: Color,
    val statusRecoveryHigh: Color = HealthStatusColors.RecoveryHigh,
    val statusRecoveryMid: Color = HealthStatusColors.RecoveryMid,
    val statusAlert: Color = HealthStatusColors.Alert,
)

@Immutable
internal data class SeedPalette(
    val surfaceBase: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val primary: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val trackBg: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val borderSubtle: Color,
)

internal object HealthSeedPalettes {
    val AmoledSurface = Color(0xFF000000)

    // Exact Sage Meadow tokens from DESIGN.md
    val SageLight = SeedPalette(
        surfaceBase = Color(0xFFF4F7F0),
        surfaceContainer = Color(0xFFE6EEDB),
        surfaceContainerHigh = Color(0xFFCBE7A2),
        primary = Color(0xFF35691E),
        primarySoft = Color(0xFF678D52),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCBE7A2),
        onPrimaryContainer = Color(0xFF102006),
        trackBg = Color(0xFFDCE5CF),
        inkPrimary = Color(0xFF171D14),
        inkSecondary = Color(0xFF636D5D),
        borderSubtle = Color(0xFFCFD6C7),
    )

    val SageDark = SeedPalette(
        surfaceBase = Color(0xFF10140E),
        surfaceContainer = Color(0xFF1B2117),
        surfaceContainerHigh = Color(0xFF283222),
        primary = Color(0xFFA7D379),
        primarySoft = Color(0xFF7EA855),
        onPrimary = Color(0xFF163800),
        primaryContainer = Color(0xFF27500B),
        onPrimaryContainer = Color(0xFFCBE7A2),
        trackBg = Color(0xFF283222),
        inkPrimary = Color(0xFFE6E9E0),
        inkSecondary = Color(0xFF949E8E),
        borderSubtle = Color(0xFF323A2E),
    )

    val OceanLight = SeedPalette(
        surfaceBase = Color(0xFFF2F6F9),
        surfaceContainer = Color(0xFFE2EBF2),
        surfaceContainerHigh = Color(0xFFC2DCF0),
        primary = Color(0xFF1C5D82),
        primarySoft = Color(0xFF5384A1),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC2DCF0),
        onPrimaryContainer = Color(0xFF072335),
        trackBg = Color(0xFFD5E2EC),
        inkPrimary = Color(0xFF141B20),
        inkSecondary = Color(0xFF5A6770),
        borderSubtle = Color(0xFFC9D4DC),
    )

    val OceanDark = SeedPalette(
        surfaceBase = Color(0xFF0E1317),
        surfaceContainer = Color(0xFF182026),
        surfaceContainerHigh = Color(0xFF233039),
        primary = Color(0xFF8CC5E8),
        primarySoft = Color(0xFF669BBC),
        onPrimary = Color(0xFF00324D),
        primaryContainer = Color(0xFF0D4769),
        onPrimaryContainer = Color(0xFFC2DCF0),
        trackBg = Color(0xFF233039),
        inkPrimary = Color(0xFFE1E8EC),
        inkSecondary = Color(0xFF8D9AA3),
        borderSubtle = Color(0xFF2E3840),
    )

    val TerracottaLight = SeedPalette(
        surfaceBase = Color(0xFFF9F4F0),
        surfaceContainer = Color(0xFFF0E4DB),
        surfaceContainerHigh = Color(0xFFF2CDB6),
        primary = Color(0xFF8C4523),
        primarySoft = Color(0xFFA96D50),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF2CDB6),
        onPrimaryContainer = Color(0xFF311204),
        trackBg = Color(0xFFE8D8CC),
        inkPrimary = Color(0xFF211814),
        inkSecondary = Color(0xFF6F6058),
        borderSubtle = Color(0xFFDAD0C9),
    )

    val TerracottaDark = SeedPalette(
        surfaceBase = Color(0xFF16110E),
        surfaceContainer = Color(0xFF221B17),
        surfaceContainerHigh = Color(0xFF322721),
        primary = Color(0xFFF1B393),
        primarySoft = Color(0xFFC78A6B),
        onPrimary = Color(0xFF4D1E08),
        primaryContainer = Color(0xFF6B3014),
        onPrimaryContainer = Color(0xFFF2CDB6),
        trackBg = Color(0xFF322721),
        inkPrimary = Color(0xFFEDE4DF),
        inkSecondary = Color(0xFFA4958C),
        borderSubtle = Color(0xFF3D332D),
    )

    val LilacLight = SeedPalette(
        surfaceBase = Color(0xFFF7F4F9),
        surfaceContainer = Color(0xFFECE5F2),
        surfaceContainerHigh = Color(0xFFDFCCF0),
        primary = Color(0xFF62427F),
        primarySoft = Color(0xFF866B9F),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDFCCF0),
        onPrimaryContainer = Color(0xFF210E33),
        trackBg = Color(0xFFE1D8E8),
        inkPrimary = Color(0xFF1D1821),
        inkSecondary = Color(0xFF665E6D),
        borderSubtle = Color(0xFFD5CDD9),
    )

    val LilacDark = SeedPalette(
        surfaceBase = Color(0xFF131016),
        surfaceContainer = Color(0xFF1F1A24),
        surfaceContainerHigh = Color(0xFF2D2534),
        primary = Color(0xFFD2B7EB),
        primarySoft = Color(0xFFA88DC2),
        onPrimary = Color(0xFF361951),
        primaryContainer = Color(0xFF4D2E6A),
        onPrimaryContainer = Color(0xFFDFCCF0),
        trackBg = Color(0xFF2D2534),
        inkPrimary = Color(0xFFE8E2EC),
        inkSecondary = Color(0xFF9C92A5),
        borderSubtle = Color(0xFF393240),
    )

    fun paletteFor(seed: HealthThemeSeed, isDark: Boolean): SeedPalette = when (seed) {
        HealthThemeSeed.SAGE -> if (isDark) SageDark else SageLight
        HealthThemeSeed.OCEAN -> if (isDark) OceanDark else OceanLight
        HealthThemeSeed.TERRACOTTA -> if (isDark) TerracottaDark else TerracottaLight
        HealthThemeSeed.LILAC -> if (isDark) LilacDark else LilacLight
    }
}

val LocalHealthColors = staticCompositionLocalOf {
    val p = HealthSeedPalettes.SageLight
    HealthExtendedColors(
        surfaceBase = p.surfaceBase,
        surfaceContainer = p.surfaceContainer,
        surfaceContainerHigh = p.surfaceContainerHigh,
        primarySoft = p.primarySoft,
        trackBg = p.trackBg,
        inkPrimary = p.inkPrimary,
        inkSecondary = p.inkSecondary,
        borderSubtle = p.borderSubtle,
    )
}
