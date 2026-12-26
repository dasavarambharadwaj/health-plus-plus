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
    val CompactHorizontalMargin = 16.dp
    val FocusGridGap = 12.dp
}

object HealthRadii {
    val Small = 18.dp
    val Medium = 22.dp
    val Large = 26.dp
    val ExtraLarge = 34.dp
}

/**
 * Google Health Material 3 Expressive category tile colors matching the approved prototype
 * (teal activity, amber intensity/weight, purple sleep, blue clinical/vitals).
 */
@Immutable
data class HealthCategoryPalette(
    val fill: Color,
    val track: Color,
    val bright: Color,
    val iconBg: Color,
)

@Immutable
data class HealthFocusColors(
    val background: Color,
    val surface: Color,
    val surfaceEmpty: Color,
    val surfaceHigh: Color,
    val teal: HealthCategoryPalette,
    val amber: HealthCategoryPalette,
    val purple: HealthCategoryPalette,
    val blue: HealthCategoryPalette,
    val editPillBg: Color,
    val editPillInk: Color,
    val addBadgeBg: Color,
    val chipDarkBg: Color,
    val neutralIconBg: Color,
    val greenIcon: Color,
    val blueIcon: Color,
    val labelOnFilled: Color,
    val valueOnFilled: Color,
)

object HealthFocusPalettes {
    val Dark = HealthFocusColors(
        background = Color(0xFF0E1011),
        surface = Color(0xFF1A1D1F),
        surfaceEmpty = Color(0xFF141618),
        surfaceHigh = Color(0xFF24272B),
        teal = HealthCategoryPalette(
            fill = Color(0xFF00736B),
            track = Color(0xFF003E3A),
            bright = Color(0xFF48E0CF),
            iconBg = Color(0xFF004E49),
        ),
        amber = HealthCategoryPalette(
            fill = Color(0xFFB88400),
            track = Color(0xFF523B00),
            bright = Color(0xFFF5B923),
            iconBg = Color(0xFF463200),
        ),
        purple = HealthCategoryPalette(
            fill = Color(0xFF7D4CC4),
            track = Color(0xFF3E2563),
            bright = Color(0xFFB994F4),
            iconBg = Color(0xFF362056),
        ),
        blue = HealthCategoryPalette(
            fill = Color(0xFF0D5A87),
            track = Color(0xFF06314A),
            bright = Color(0xFF6CC4F7),
            iconBg = Color(0xFF083956),
        ),
        editPillBg = Color(0xFF1B3B5C),
        editPillInk = Color(0xFFD2E7FF),
        addBadgeBg = Color(0xFF2A5699),
        chipDarkBg = Color(0xFF16181A),
        neutralIconBg = Color(0x14FFFFFF),
        greenIcon = Color(0xFF67D67D),
        blueIcon = Color(0xFF6E9BE8),
        labelOnFilled = Color(0xD1FFFFFF),
        valueOnFilled = Color(0xFFFFFFFF),
    )

    val Light = HealthFocusColors(
        background = Color(0xFFF5F6F8),
        surface = Color(0xFFE8EAEE),
        surfaceEmpty = Color(0xFFEEF0F3),
        surfaceHigh = Color(0xFFDFE2E8),
        teal = HealthCategoryPalette(
            fill = Color(0xFFB4ECE6),
            track = Color(0xFFD9F1EE),
            bright = Color(0xFF006A62),
            iconBg = Color(0xFF9FE1DA),
        ),
        amber = HealthCategoryPalette(
            fill = Color(0xFFF9DEA0),
            track = Color(0xFFF3E9D2),
            bright = Color(0xFF8D6300),
            iconBg = Color(0xFFF5CF77),
        ),
        purple = HealthCategoryPalette(
            fill = Color(0xFFE1D0F9),
            track = Color(0xFFECE4F5),
            bright = Color(0xFF5E2FA3),
            iconBg = Color(0xFFD2B9F5),
        ),
        blue = HealthCategoryPalette(
            fill = Color(0xFFC6E4F7),
            track = Color(0xFFDEEDF6),
            bright = Color(0xFF0A527A),
            iconBg = Color(0xFFAFD8F2),
        ),
        editPillBg = Color(0xFFD3E5FB),
        editPillInk = Color(0xFF0E355A),
        addBadgeBg = Color(0xFF2A5699),
        chipDarkBg = Color(0xFFDDE1E7),
        neutralIconBg = Color(0x12000000),
        greenIcon = Color(0xFF1F7A38),
        blueIcon = Color(0xFF1D56A8),
        labelOnFilled = Color(0xB8000000),
        valueOnFilled = Color(0xFF171A1F),
    )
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

val LocalHealthFocusColors = staticCompositionLocalOf { HealthFocusPalettes.Dark }

/**
 * Calm matte Google Health-inspired chart & chrome colors (`E11`).
 * Used strictly for data visualization, connected range pills, and calm flat cards.
 */
@Immutable
data class HealthChartTokens(
    val canvas: Color = Color(0xFF0E1011),
    val card: Color = Color(0xFF1A1D1F),
    val cardSubtle: Color = Color(0xFF141618),
    val pillSurface: Color = Color(0xFF232629),
    val pillSelectedBg: Color = Color(0xFF80D4FF),
    val pillSelectedInk: Color = Color(0xFF00273B),
    val chipSelectedBg: Color = Color(0xFF0C4A6E),
    val chipSelectedInk: Color = Color(0xFFCDEEFF),
    val linkAccent: Color = Color(0xFF82CFFF),
    val inRangeGreen: Color = Color(0xFF62D37D),
    val inRangeBand: Color = Color(0xFF1B3422),
    val outOfRangeAmber: Color = Color(0xFFF5B942),
    val exerciseTeal: Color = Color(0xFF45D9C8),
    val exerciseTealTrack: Color = Color(0xFF142D2B),
    val sleepAwake: Color = Color(0xFFF48FB1),
    val sleepRem: Color = Color(0xFFA8E0F9),
    val sleepLight: Color = Color(0xFF7BB6FF),
    val sleepDeep: Color = Color(0xFF9B6BFF),
    val sleepTrack: Color = Color(0xFF24272B),
    val zoneLight: Color = Color(0xFF4FC3F7),
    val zoneModerate: Color = Color(0xFF69D687),
    val zoneVigorous: Color = Color(0xFFFFB74D),
    val zonePeak: Color = Color(0xFFF06292),
    val scrubLine: Color = Color(0xFFFFFFFF),
    val textPrimary: Color = Color(0xFFF1F3F5),
    val textSecondary: Color = Color(0xFF9AA0A6),
    val divider: Color = Color(0xFF262A2E),
)

val LightHealthChartTokens = HealthChartTokens(
    canvas = Color(0xFFF6F7F9),
    card = Color(0xFFFFFFFF),
    cardSubtle = Color(0xFFECEFF3),
    pillSurface = Color(0xFFE6EAF0),
    pillSelectedBg = Color(0xFF006494),
    pillSelectedInk = Color(0xFFFFFFFF),
    chipSelectedBg = Color(0xFFCEE9FF),
    chipSelectedInk = Color(0xFF003552),
    linkAccent = Color(0xFF006494),
    inRangeGreen = Color(0xFF1E7E3E),
    inRangeBand = Color(0xFFD6F0DD),
    outOfRangeAmber = Color(0xFFC27803),
    exerciseTeal = Color(0xFF00837B),
    exerciseTealTrack = Color(0xFFD4EFEC),
    sleepAwake = Color(0xFFC2185B),
    sleepRem = Color(0xFF0288D1),
    sleepLight = Color(0xFF2962FF),
    sleepDeep = Color(0xFF651FFF),
    sleepTrack = Color(0xFFE8EBF0),
    zoneLight = Color(0xFF0288D1),
    zoneModerate = Color(0xFF2E7D32),
    zoneVigorous = Color(0xFFEF6C00),
    zonePeak = Color(0xFFD81B60),
    scrubLine = Color(0xFF1A1D1F),
    textPrimary = Color(0xFF16181A),
    textSecondary = Color(0xFF5F6368),
    divider = Color(0xFFDADCE0),
)

val LocalHealthChartTokens = staticCompositionLocalOf { HealthChartTokens() }
