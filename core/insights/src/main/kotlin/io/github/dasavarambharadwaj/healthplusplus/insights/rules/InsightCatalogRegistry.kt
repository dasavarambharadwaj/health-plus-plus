package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog

/**
 * Master registry of all 41 approved deterministic rules (33 E02 + 8 E12).
 */
object InsightCatalogRegistry {

    const val EXPECTED_RULE_COUNT: Int = 41

    val citationsByRule: Map<InsightRuleId, List<CitationId>> = linkedMapOf(
        // Activity (#1–#4)
        ActivityRules.MVPA_WEEKLY_MINUTES_ID to ActivityRules.MVPA_CITATIONS,
        ActivityRules.STEPS_DAILY_REFERENCE_ID to ActivityRules.STEPS_CITATIONS,
        ActivityRules.CADENCE_INTENSITY_MINUTES_ID to ActivityRules.CADENCE_CITATIONS,
        ActivityRules.ACTIVE_ENERGY_BASELINE_ID to ActivityRules.ACTIVE_ENERGY_CITATIONS,
        // Sleep (#5–#9)
        SleepRules.DURATION_BAND_ID to SleepRules.DURATION_CITATIONS,
        SleepRules.EFFICIENCY_RATIO_ID to SleepRules.EFFICIENCY_CITATIONS,
        SleepRules.STAGES_PERSONAL_BASELINE_ID to SleepRules.STAGES_CITATIONS,
        SleepRules.REGULARITY_INDEX_ID to SleepRules.REGULARITY_CITATIONS,
        SleepRules.MINDFULNESS_WEEKLY_CONTEXT_ID to SleepRules.MINDFULNESS_CITATIONS,
        // Recovery (#10–#14)
        RecoveryRules.HRV_LNRMSSD_BASELINE_ID to RecoveryRules.HRV_CITATIONS,
        RecoveryRules.RHR_BASELINE_DELTA_ID to RecoveryRules.RHR_CITATIONS,
        RecoveryRules.SKIN_TEMP_DELTA_BASELINE_ID to RecoveryRules.SKIN_TEMP_CITATIONS,
        RecoveryRules.RESP_RATE_BASELINE_DELTA_ID to RecoveryRules.RESP_RATE_CITATIONS,
        RecoveryRules.SIGNAL_SUMMARY_UNWEIGHTED_ID to RecoveryRules.SIGNAL_SUMMARY_CITATIONS,
        // Cardio (#15–#17)
        CardioRules.VO2MAX_FRIEND_REFERENCE_ID to CardioRules.VO2MAX_CITATIONS,
        CardioRules.RHR_REFERENCE_BAND_ID to CardioRules.RHR_REF_CITATIONS,
        CardioRules.HRMAX_ESTIMATE_ID to CardioRules.HRMAX_CITATIONS,
        // Workouts (#18–#21)
        WorkoutRules.HRR_ZONE_MINUTES_ID to WorkoutRules.HRR_ZONE_CITATIONS,
        WorkoutRules.SRPE_SESSION_LOAD_ID to WorkoutRules.SRPE_CITATIONS,
        WorkoutRules.WEEKLY_VOLUME_TREND_ID to WorkoutRules.WEEKLY_VOLUME_CITATIONS,
        WorkoutRules.STRENGTH_DAYS_WEEKLY_ID to WorkoutRules.STRENGTH_CITATIONS,
        // Body Composition (#22–#26)
        BodyCompositionRules.WEIGHT_ROLLING_TREND_ID to BodyCompositionRules.WEIGHT_CITATIONS,
        BodyCompositionRules.BMI_REFERENCE_ID to BodyCompositionRules.BMI_CITATIONS,
        BodyCompositionRules.BODY_FAT_REFERENCE_ID to BodyCompositionRules.BODY_FAT_CITATIONS,
        BodyCompositionRules.COMPOSITION_PERSONAL_TRENDS_ID to BodyCompositionRules.COMPOSITION_TREND_CITATIONS,
        BodyCompositionRules.BMR_MIFFLIN_ST_JEOR_ID to BodyCompositionRules.BMR_CITATIONS,
        // Clinical Reference (#27–#33)
        ClinicalReferenceRules.BP_REFERENCE_CATEGORY_ID to ClinicalReferenceRules.BP_CITATIONS,
        ClinicalReferenceRules.SPO2_REFERENCE_BAND_ID to ClinicalReferenceRules.SPO2_CITATIONS,
        ClinicalReferenceRules.GLUCOSE_REFERENCE_BAND_ID to ClinicalReferenceRules.GLUCOSE_CITATIONS,
        ClinicalReferenceRules.GLUCOSE_CGM_TIR_ID to ClinicalReferenceRules.CGM_TIR_CITATIONS,
        ClinicalReferenceRules.BODY_TEMP_REFERENCE_BAND_ID to ClinicalReferenceRules.BODY_TEMP_CITATIONS,
        ClinicalReferenceRules.RESP_RATE_REFERENCE_BAND_ID to ClinicalReferenceRules.RESP_RATE_CITATIONS,
        ClinicalReferenceRules.RHR_REFERENCE_FLAG_ID to ClinicalReferenceRules.RHR_FLAG_CITATIONS,
        // Extended Open-Science (Epic 12, #34–#41)
        ExtendedOpenScienceRules.NOCTURNAL_HR_DIP_ID to ExtendedOpenScienceRules.NOCTURNAL_HR_DIP_CITATIONS,
        ExtendedOpenScienceRules.HR_RECOVERY_1MIN_TREND_ID to ExtendedOpenScienceRules.HR_RECOVERY_1MIN_CITATIONS,
        ExtendedOpenScienceRules.RU_SATED_CHECK_ID to ExtendedOpenScienceRules.RU_SATED_CITATIONS,
        ExtendedOpenScienceRules.BANISTER_TRIMP_LOAD_ID to ExtendedOpenScienceRules.BANISTER_TRIMP_CITATIONS,
        ExtendedOpenScienceRules.FITNESS_FATIGUE_FORM_ID to ExtendedOpenScienceRules.FITNESS_FATIGUE_CITATIONS,
        ExtendedOpenScienceRules.FOSTER_MONOTONY_STRAIN_ID to ExtendedOpenScienceRules.FOSTER_MONOTONY_CITATIONS,
        ExtendedOpenScienceRules.HUNT_FITNESS_AGE_ESTIMATE_ID to ExtendedOpenScienceRules.HUNT_FITNESS_AGE_CITATIONS,
        ExtendedOpenScienceRules.UTH_VO2MAX_RATIO_ESTIMATE_ID to ExtendedOpenScienceRules.UTH_VO2MAX_CITATIONS,
    )

    val allRuleIds: List<InsightRuleId> = citationsByRule.keys.toList()

    /**
     * Returns any `(ruleId, missingCitationId)` pairs that do not resolve in [InstitutionalCitationCatalog].
     * An empty list guarantees 100% citation integrity across all 33 rules (`INV-3`).
     */
    fun findUnresolvedCitations(): List<Pair<InsightRuleId, CitationId>> {
        val unresolved = mutableListOf<Pair<InsightRuleId, CitationId>>()
        for ((ruleId, citations) in citationsByRule) {
            for (citationId in citations) {
                if (InstitutionalCitationCatalog.byId(citationId) == null) {
                    unresolved.add(ruleId to citationId)
                }
            }
        }
        return unresolved
    }

    fun validateAllCitationsResolvable(): Boolean =
        citationsByRule.size == EXPECTED_RULE_COUNT &&
            citationsByRule.values.all { it.isNotEmpty() } &&
            findUnresolvedCitations().isEmpty()
}
