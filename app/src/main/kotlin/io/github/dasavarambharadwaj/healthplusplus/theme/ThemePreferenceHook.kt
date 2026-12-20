package io.github.dasavarambharadwaj.healthplusplus.theme

import androidx.compose.runtime.Composable
import io.github.dasavarambharadwaj.healthplusplus.designsystem.theme.HealthPlusPlusTheme
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthThemeMode
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthThemeSeed
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeMode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemePreference
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeSeed

fun StoredThemePreference.toHealthThemeMode(): HealthThemeMode = when (mode) {
    StoredThemeMode.SYSTEM -> HealthThemeMode.SYSTEM
    StoredThemeMode.LIGHT -> HealthThemeMode.LIGHT
    StoredThemeMode.DARK -> HealthThemeMode.DARK
    StoredThemeMode.AMOLED -> HealthThemeMode.AMOLED
}

fun StoredThemePreference.toHealthThemeSeed(): HealthThemeSeed = when (seed) {
    StoredThemeSeed.SAGE -> HealthThemeSeed.SAGE
    StoredThemeSeed.OCEAN -> HealthThemeSeed.OCEAN
    StoredThemeSeed.TERRACOTTA -> HealthThemeSeed.TERRACOTTA
    StoredThemeSeed.LILAC -> HealthThemeSeed.LILAC
}

/**
 * Reactive theme hook binding persisted `app_state.db` preferences to `HealthPlusPlusTheme`
 * (`E03-REQ-02`). Unknown persisted values are already normalized by the repository parser.
 */
@Composable
fun HealthPlusPlusThemeFromPreference(
    preference: StoredThemePreference,
    content: @Composable () -> Unit,
) {
    HealthPlusPlusTheme(
        themeMode = preference.toHealthThemeMode(),
        seed = preference.toHealthThemeSeed(),
        useDynamicColor = preference.useDynamicColor,
        content = content,
    )
}
