package io.github.dasavarambharadwaj.healthplusplus.features.insights

import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BiologicalSex
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.UserProfileContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart

/**
 * Strictly on-device optional profile & opt-in vault preferences persisted in `app_state.db`
 * via existing `user_settings` keys (zero Room schema migration, `INV-1`, `INV-4`).
 */
data class LocalUserProfile(
    val ageYears: Int? = null,
    val biologicalSex: BiologicalSex? = null,
    val measuredHrMaxBpm: Int? = null,
    val diabetesContext: Boolean = false,
    val cycleVaultEnabled: Boolean = false,
    val nutritionVaultEnabled: Boolean = false,
    val fhirVaultEnabled: Boolean = false,
    // Epic 12: strictly opt-in (off by default) rough aerobic estimates
    val showRoughEstimates: Boolean = false,
    val waistCircumferenceCm: Double? = null,
    val huntActivityIndex: Double? = null,
) {
    fun toUserProfileContext(): UserProfileContext = UserProfileContext(
        ageYears = ageYears,
        biologicalSex = biologicalSex,
        measuredHrMaxBpm = measuredHrMaxBpm?.toDouble(),
        diabetesContext = diabetesContext,
    )

    /**
     * Exact count of the 33 approved `E02` rules that have their optional demographic inputs
     * satisfied (`33` max). Missing `age` or `sex` gracefully falls back (`INV-4`).
     */
    fun unlockedRuleCount(): Int {
        var locked = 0
        if (ageYears == null) {
            // Rules with age-specific norm branches still run general defaults where defined;
            // only HRmax/zones require age or measuredHrMax.
            if (measuredHrMaxBpm == null) locked += 2 // cardio.hrmax_estimate, workouts.hrr_zone_minutes
            locked += 1 // body.bmi_reference adult >= 20 guard
        }
        if (biologicalSex == null) {
            locked += 3 // cardio.vo2max_friend_reference, body.body_fat_reference, body.bmr_mifflin_st_jeor
        }
        return (TOTAL_RULES - locked).coerceIn(0, TOTAL_RULES)
    }

    companion object {
        const val TOTAL_RULES = 33
        const val KEY_AGE_YEARS = "profile_age_years"
        const val KEY_BIOLOGICAL_SEX = "profile_biological_sex"
        const val KEY_MEASURED_HR_MAX = "profile_measured_hrmax_bpm"
        const val KEY_DIABETES_CONTEXT = "profile_diabetes_context"
        const val KEY_OPT_IN_CYCLE = "opt_in_cycle_vault"
        const val KEY_OPT_IN_NUTRITION = "opt_in_nutrition_vault"
        const val KEY_OPT_IN_FHIR = "opt_in_fhir_vault"
        const val KEY_SHOW_ROUGH_ESTIMATES = "rough_estimates_enabled"
        const val KEY_WAIST_CM = "profile_waist_cm"
        const val KEY_HUNT_ACTIVITY_INDEX = "profile_hunt_activity_index"
    }
}

fun AppStateRepository.observeLocalUserProfile(): Flow<LocalUserProfile> {
    val ageFlow = observeSetting(LocalUserProfile.KEY_AGE_YEARS).onStart { emit(null) }
    val sexFlow = observeSetting(LocalUserProfile.KEY_BIOLOGICAL_SEX).onStart { emit(null) }
    val hrFlow = observeSetting(LocalUserProfile.KEY_MEASURED_HR_MAX).onStart { emit(null) }
    val dmFlow = observeSetting(LocalUserProfile.KEY_DIABETES_CONTEXT).onStart { emit(null) }
    val cycleFlow = observeSetting(LocalUserProfile.KEY_OPT_IN_CYCLE).onStart { emit(null) }
    val nutFlow = observeSetting(LocalUserProfile.KEY_OPT_IN_NUTRITION).onStart { emit(null) }
    val fhirFlow = observeSetting(LocalUserProfile.KEY_OPT_IN_FHIR).onStart { emit(null) }
    val roughFlow = observeSetting(LocalUserProfile.KEY_SHOW_ROUGH_ESTIMATES).onStart { emit(null) }
    val waistFlow = observeSetting(LocalUserProfile.KEY_WAIST_CM).onStart { emit(null) }
    val huntPaFlow = observeSetting(LocalUserProfile.KEY_HUNT_ACTIVITY_INDEX).onStart { emit(null) }

    val base = combine(ageFlow, sexFlow, hrFlow, dmFlow) { age, sex, hr, dm ->
        LocalUserProfile(
            ageYears = age?.toIntOrNull()?.takeIf { it in 13..120 },
            biologicalSex = sex?.let { raw ->
                BiologicalSex.entries.firstOrNull { it.name == raw.trim().uppercase(java.util.Locale.ROOT) }
            },
            measuredHrMaxBpm = hr?.toIntOrNull()?.takeIf { it in 100..230 },
            diabetesContext = dm.equals("true", ignoreCase = true),
        )
    }
    val vaults = combine(base, cycleFlow, nutFlow, fhirFlow) { profile, cycle, nut, fhir ->
        profile.copy(
            cycleVaultEnabled = cycle.equals("true", ignoreCase = true),
            nutritionVaultEnabled = nut.equals("true", ignoreCase = true),
            fhirVaultEnabled = fhir.equals("true", ignoreCase = true),
        )
    }
    return combine(vaults, roughFlow, waistFlow, huntPaFlow) { profile, rough, waist, pa ->
        profile.copy(
            showRoughEstimates = rough.equals("true", ignoreCase = true),
            waistCircumferenceCm = waist?.toDoubleOrNull()?.takeIf { it in 40.0..200.0 },
            huntActivityIndex = pa?.toDoubleOrNull()?.takeIf { it in 0.0..45.0 },
        )
    }.distinctUntilChanged()
}

suspend fun AppStateRepository.saveLocalUserProfile(
    profile: LocalUserProfile,
    updatedEpochMs: Long,
) {
    setSetting(LocalUserProfile.KEY_AGE_YEARS, profile.ageYears?.toString().orEmpty(), updatedEpochMs)
    setSetting(LocalUserProfile.KEY_BIOLOGICAL_SEX, profile.biologicalSex?.name.orEmpty(), updatedEpochMs)
    setSetting(LocalUserProfile.KEY_MEASURED_HR_MAX, profile.measuredHrMaxBpm?.toString().orEmpty(), updatedEpochMs)
    setSetting(LocalUserProfile.KEY_DIABETES_CONTEXT, profile.diabetesContext.toString(), updatedEpochMs)
    setSetting(LocalUserProfile.KEY_OPT_IN_CYCLE, profile.cycleVaultEnabled.toString(), updatedEpochMs)
    setSetting(LocalUserProfile.KEY_OPT_IN_NUTRITION, profile.nutritionVaultEnabled.toString(), updatedEpochMs)
    setSetting(LocalUserProfile.KEY_OPT_IN_FHIR, profile.fhirVaultEnabled.toString(), updatedEpochMs)
    setSetting(LocalUserProfile.KEY_SHOW_ROUGH_ESTIMATES, profile.showRoughEstimates.toString(), updatedEpochMs)
    setSetting(LocalUserProfile.KEY_WAIST_CM, profile.waistCircumferenceCm?.toString().orEmpty(), updatedEpochMs)
    setSetting(LocalUserProfile.KEY_HUNT_ACTIVITY_INDEX, profile.huntActivityIndex?.toString().orEmpty(), updatedEpochMs)
}
