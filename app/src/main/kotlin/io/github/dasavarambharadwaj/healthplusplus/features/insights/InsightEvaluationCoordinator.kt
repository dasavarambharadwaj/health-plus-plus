package io.github.dasavarambharadwaj.healthplusplus.features.insights

import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.common.applySourceFilter
import io.github.dasavarambharadwaj.healthplusplus.features.common.matchesSourceKey
import io.github.dasavarambharadwaj.healthplusplus.features.common.preferPrimaryRows
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ActivityIntensityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BasalMetabolicRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodGlucosePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodPressurePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyFatPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateVariabilityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeightPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.MassPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.OxygenSaturationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RespiratoryRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.Vo2MaxPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.WeightPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedHeartRateMinute
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricKey
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ActivityRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BodyCompositionRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.CardioRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ClinicalReferenceRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ExtendedOpenScienceRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.RecoveryRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.SleepRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.WorkoutRules
import kotlinx.serialization.KSerializer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

val <T> InsightEvaluation<T>.payload: T?
    get() = when (this) {
        is InsightEvaluation.Computed -> payload
        is InsightEvaluation.InsufficientData -> partialPayload
    }

val <T> InsightEvaluation<T>.summaryText: String
    get() = when (this) {
        is InsightEvaluation.Computed -> result.summaryText
        is InsightEvaluation.InsufficientData -> detail
    }

/**
 * Snapshot aggregating live `:core:insights` rule evaluations from cached `health_cache.db`
 * rows (`INV-1`–`INV-4`). Never mutates Health Connect or writes network calls.
 */
data class Epic2InsightSnapshot(
    val referenceDate: LocalDate,
    val mvpaWeekly: InsightEvaluation<ActivityRules.MvpaWeeklyPayload>? = null,
    val stepsDaily: InsightEvaluation<ActivityRules.StepsDailyPayload>? = null,
    val activeEnergy: InsightEvaluation<ActivityRules.ActiveEnergyPayload>? = null,
    val sleepDuration: InsightEvaluation<SleepRules.SleepDurationPayload>? = null,
    val sleepEfficiency: InsightEvaluation<SleepRules.SleepEfficiencyPayload>? = null,
    val sleepStages: InsightEvaluation<SleepRules.SleepStagesPayload>? = null,
    val sleepRegularity: InsightEvaluation<SleepRules.SleepRegularityPayload>? = null,
    val mindfulnessWeekly: InsightEvaluation<SleepRules.MindfulnessWeeklyPayload>? = null,
    val latestSleepSession: SleepRules.SleepSessionData? = null,
    val hrvBaseline: InsightEvaluation<RecoveryRules.HrvBaselinePayload>? = null,
    val rhrBaseline: InsightEvaluation<RecoveryRules.RhrBaselinePayload>? = null,
    val skinTempBaseline: InsightEvaluation<RecoveryRules.SkinTempBaselinePayload>? = null,
    val respRateBaseline: InsightEvaluation<RecoveryRules.RespRateBaselinePayload>? = null,
    val recoverySummary: InsightEvaluation<RecoveryRules.RecoverySignalSummaryPayload>? = null,
    val vo2Max: InsightEvaluation<CardioRules.Vo2MaxPayload>? = null,
    val rhrCardioRef: InsightEvaluation<CardioRules.CardioRhrPayload>? = null,
    val hrMaxEstimate: InsightEvaluation<CardioRules.HrMaxEstimatePayload>? = null,
    val weeklyVolume: InsightEvaluation<WorkoutRules.WeeklyVolumePayload>? = null,
    val strengthDays: InsightEvaluation<WorkoutRules.StrengthDaysPayload>? = null,
    val weightTrend: InsightEvaluation<BodyCompositionRules.WeightTrendPayload>? = null,
    val bmiRef: InsightEvaluation<BodyCompositionRules.BmiPayload>? = null,
    val bodyFatRef: InsightEvaluation<BodyCompositionRules.BodyFatPayload>? = null,
    val leanTrend: InsightEvaluation<BodyCompositionRules.CompositionTrendPayload>? = null,
    val boneTrend: InsightEvaluation<BodyCompositionRules.CompositionTrendPayload>? = null,
    val waterTrend: InsightEvaluation<BodyCompositionRules.CompositionTrendPayload>? = null,
    val bmrEstimate: InsightEvaluation<BodyCompositionRules.BmrPayload>? = null,
    val bpRef: InsightEvaluation<ClinicalReferenceRules.BpReferencePayload>? = null,
    val spo2Ref: InsightEvaluation<ClinicalReferenceRules.Spo2Payload>? = null,
    val glucoseRef: InsightEvaluation<ClinicalReferenceRules.GlucoseReferencePayload>? = null,
    val cgmTir: InsightEvaluation<ClinicalReferenceRules.CgmTirPayload>? = null,
    val bodyTempRef: InsightEvaluation<ClinicalReferenceRules.BodyTempPayload>? = null,
    val latestSleepHrPoints: List<Int> = emptyList(),
    val latestSleepHrvPoints: List<Double> = emptyList(),
    val recentDailySteps: List<Long> = emptyList(),
    val recentWeeklyWorkoutMinutes: List<Double> = emptyList(),
    val recentWeightPointsKg: List<Double> = emptyList(),
    // Epic 12 extended open-science evaluations
    val nocturnalHrDip: InsightEvaluation<ExtendedOpenScienceRules.NocturnalHrDipPayload>? = null,
    val fitnessFatigue: InsightEvaluation<ExtendedOpenScienceRules.FitnessFatiguePayload>? = null,
    val fosterMonotony: InsightEvaluation<ExtendedOpenScienceRules.FosterMonotonyPayload>? = null,
    val huntFitnessAge: InsightEvaluation<ExtendedOpenScienceRules.HuntFitnessAgePayload>? = null,
    val uthVo2MaxRatio: InsightEvaluation<ExtendedOpenScienceRules.UthVo2MaxPayload>? = null,
    val latestSleepMidpointHourLocal: Double? = null,
    val latestSleepDurationMinutes: Double? = null,
    val latestSleepEfficiencyPct: Double? = null,
    val sleepRegularityMidpointSdMin: Double? = null,
    val latestRhrBpm: Double? = null,
    val hasSyncedVo2Max: Boolean = false,
)

/**
 * Coordinates read-only evaluation of `:core:insights` rules for `Explore`, `Sleep/Recovery`,
 * `Workouts`, `Body/Clinical`, and `Glance` widgets.
 */
class InsightEvaluationCoordinator(
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) {
    suspend fun evaluate(
        profile: LocalUserProfile = LocalUserProfile(),
        sourceFilter: SourceFilterPreference = SourceFilterPreference(),
    ): Epic2InsightSnapshot {
        val nowMs = clockEpochMs()
        val refDate = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val start90Ms = refDate.minusDays(90).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val profileCtx = profile.toUserProfileContext()
        val perms = runCatching {
            permissionStateRepository.getSnapshots().associate { it.permissionName to it.state }
        }.getOrDefault(emptyMap())

        fun granted(type: RecordTypeCode): Boolean =
            perms[type.permissionName] == HealthPermissionState.GRANTED

        suspend fun rows(type: RecordTypeCode, startMs: Long = start90Ms): List<CachedRecordRow> {
            if (!granted(type)) return emptyList()
            return runCatching {
                healthCacheRepository.getRecordsInRange(type, startMs, nowMs)
            }.getOrDefault(emptyList()).applySourceFilter(sourceFilter)
        }

        // Activity (#1, #2, #4)
        val intensityRows = rows(RecordTypeCode.ACTIVITY_INTENSITY, refDate.minusDays(14).atStartOfDay(zoneId).toInstant().toEpochMilli())
        val dailyIntensity = intensityRows.groupBy { toLocalDate(it.startTimeEpochMs) }.map { (d, list) ->
            var mod = 0.0
            var vig = 0.0
            list.forEach { row ->
                val p = decode(ActivityIntensityPayload.serializer(), row.payloadJson) ?: return@forEach
                val min = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L) / 60_000.0
                if (p.activityIntensityType == 1) vig += min else mod += min
            }
            ActivityRules.DailyIntensityMinutes(d, mod, vig)
        }
        val mvpaWeekly = if (granted(RecordTypeCode.ACTIVITY_INTENSITY) && dailyIntensity.isNotEmpty()) {
            runCatching {
                ActivityRules.evaluateMvpaWeekly(
                    ActivityRules.MvpaWeeklyInput(dailyIntensity, refDate, permissionGranted = true),
                )
            }.getOrNull()
        } else null

        val start35Date = refDate.minusDays(35)
        val stepRows = rows(RecordTypeCode.STEPS, start35Date.atStartOfDay(zoneId).toInstant().toEpochMilli())
        val stepRawGrouped = stepRows.groupBy { toLocalDate(it.startTimeEpochMs) }
        val stepBucketsByDate = if (sourceFilter.isSingleSourceActive) {
            emptyMap()
        } else {
            runCatching {
                healthCacheRepository.getAggregateBucketsInRange(
                    AggregateMetricKey.STEPS_COUNT.storageKey,
                    start35Date.toString(),
                    refDate.toString(),
                )
            }.getOrDefault(emptyList()).associateBy { it.localDate }
        }
        val stepsByDate = mutableMapOf<LocalDate, Long>()
        for (offset in 35 downTo 0) {
            val d = refDate.minusDays(offset.toLong())
            val dayRows = stepRawGrouped[d].orEmpty()
            val primarySum = if (sourceFilter.isPriorityActive && dayRows.any { matchesSourceKey(it.dataOriginPackage, sourceFilter.primaryPackage) }) {
                dayRows.filter { matchesSourceKey(it.dataOriginPackage, sourceFilter.primaryPackage) }
                    .sumOf { decode(StepsPayload.serializer(), it.payloadJson)?.count ?: 0L }
                    .takeIf { it > 0L }
            } else null
            val bucketVal = stepBucketsByDate[d.toString()]
                ?.let { decode(AggregateBucketPayload.serializer(), it.valueJson) }
                ?.let { (it.longValue ?: it.doubleValue?.toLong()) }
            val v = primarySum ?: bucketVal ?: dayRows
                .preferPrimaryRows(sourceFilter)
                .groupBy { it.dataOriginPackage }
                .values
                .maxOfOrNull { list -> list.sumOf { decode(StepsPayload.serializer(), it.payloadJson)?.count ?: 0L } }
            if (v != null && v > 0L) stepsByDate[d] = v
        }
        val stepsDaily = if (stepsByDate.isNotEmpty()) {
            runCatching {
                ActivityRules.evaluateStepsDaily(
                    ActivityRules.StepsDailyInput(
                        dailySteps = stepsByDate.entries.map { ActivityRules.DailySteps(it.key, it.value) },
                        referenceDate = refDate,
                        profile = profileCtx,
                    ),
                )
            }.getOrNull()
        } else null
        val recentDailySteps = (6 downTo 0).map { offset -> stepsByDate[refDate.minusDays(offset.toLong())] ?: 0L }

        val activeKcalRows = rows(RecordTypeCode.ACTIVE_CALORIES_BURNED, start35Date.atStartOfDay(zoneId).toInstant().toEpochMilli())
        val kcalRawGrouped = activeKcalRows.groupBy { toLocalDate(it.startTimeEpochMs) }
        val kcalBucketsByDate = runCatching {
            healthCacheRepository.getAggregateBucketsInRange(
                AggregateMetricKey.ACTIVE_CALORIES_KCAL.storageKey,
                start35Date.toString(),
                refDate.toString(),
            )
        }.getOrDefault(emptyList()).associateBy { it.localDate }
        val activeKcalDaily = (35 downTo 0).mapNotNull { offset ->
            val d = refDate.minusDays(offset.toLong())
            val bucketVal = kcalBucketsByDate[d.toString()]
                ?.let { decode(AggregateBucketPayload.serializer(), it.valueJson) }
                ?.let { it.doubleValue ?: it.longValue?.toDouble() }
            val v = bucketVal ?: kcalRawGrouped[d]
                ?.groupBy { it.dataOriginPackage }
                ?.values
                ?.maxOfOrNull { list -> list.sumOf { decode(EnergyPayload.serializer(), it.payloadJson)?.kilocalories ?: 0.0 } }
            if (v != null && v > 0.0) d to v else null
        }
        val activeEnergy = if (activeKcalDaily.isNotEmpty()) {
            runCatching { ActivityRules.evaluateActiveEnergyBaseline(ActivityRules.ActiveEnergyInput(activeKcalDaily, refDate)) }.getOrNull()
        } else null

        // Sleep (#5–#9)
        val sleepRows = rows(RecordTypeCode.SLEEP_SESSION, refDate.minusDays(35).atStartOfDay(zoneId).toInstant().toEpochMilli())
        val sleepSessions = sleepRows.mapNotNull { row ->
            val p = decode(SleepSessionPayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            if (row.endTimeEpochMs <= row.startTimeEpochMs) return@mapNotNull null
            val endDate = toLocalDate(row.endTimeEpochMs)
            val stages = p.stages.map { s ->
                val durMin = (s.endTimeEpochMs - s.startTimeEpochMs).coerceAtLeast(0L) / 60_000.0
                SleepRules.SleepStageSegment(
                    stageType = mapSleepStage(s.stage),
                    durationMinutes = durMin,
                    startTime = Instant.ofEpochMilli(s.startTimeEpochMs),
                    endTime = Instant.ofEpochMilli(s.endTimeEpochMs),
                )
            }
            SleepRules.SleepSessionData(
                date = endDate,
                startTime = Instant.ofEpochMilli(row.startTimeEpochMs),
                endTime = Instant.ofEpochMilli(row.endTimeEpochMs),
                startZoneOffset = row.startZoneOffsetSeconds?.let(ZoneOffset::ofTotalSeconds),
                endZoneOffset = row.endZoneOffsetSeconds?.let(ZoneOffset::ofTotalSeconds),
                stages = stages,
            )
        }.sortedByDescending { it.endTime }
        val latestSleep = sleepSessions.firstOrNull()
        val sleepDuration = if (sleepSessions.isNotEmpty()) {
            // Take the single longest sleep session per end date to avoid 2x multi-source/nap inflation.
            val nights = sleepSessions.groupBy { it.date }.mapNotNull { (d, list) ->
                val primary = list.maxByOrNull { it.endTime.toEpochMilli() - it.startTime.toEpochMilli() } ?: return@mapNotNull null
                d to ((primary.endTime.toEpochMilli() - primary.startTime.toEpochMilli()) / 60_000.0)
            }
            runCatching { SleepRules.evaluateDurationBand(SleepRules.SleepDurationInput(nights, refDate, profileCtx)) }.getOrNull()
        } else null
        val sleepEfficiency = latestSleep?.let {
            runCatching { SleepRules.evaluateEfficiencyRatio(SleepRules.SleepEfficiencyInput(it, sleepSessions.drop(1))) }.getOrNull()
        }
        val sleepStages = latestSleep?.takeIf { it.stages.isNotEmpty() }?.let {
            runCatching { SleepRules.evaluateStagesPersonalBaseline(SleepRules.SleepStagesInput(it, sleepSessions.drop(1))) }.getOrNull()
        }
        val sleepRegularity = if (sleepSessions.size >= 2) {
            runCatching { SleepRules.evaluateRegularityIndex(SleepRules.SleepRegularityInput(sleepSessions, refDate)) }.getOrNull()
        } else null

        val mindfulRows = rows(RecordTypeCode.MINDFULNESS_SESSION, refDate.minusDays(14).atStartOfDay(zoneId).toInstant().toEpochMilli())
        val mindfulSessions = mindfulRows.map { row ->
            SleepRules.MindfulnessSessionData(
                date = toLocalDate(row.startTimeEpochMs),
                durationMinutes = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L) / 60_000.0,
            )
        }
        val mindfulnessWeekly = if (granted(RecordTypeCode.MINDFULNESS_SESSION)) {
            runCatching { SleepRules.evaluateMindfulnessWeekly(SleepRules.MindfulnessWeeklyInput(mindfulSessions, refDate)) }.getOrNull()
        } else null

        // Recovery (#10–#14)
        val hrvRows = rows(RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD, refDate.minusDays(35).atStartOfDay(zoneId).toInstant().toEpochMilli())
        val hrvSamples = hrvRows.mapNotNull { row ->
            val p = decode(HeartRateVariabilityPayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            RecoveryRules.HrvSample(toLocalDate(row.startTimeEpochMs), p.rmssdMillis, row.dataOriginPackage)
        }
        val hrvBaseline = if (hrvSamples.isNotEmpty()) {
            runCatching { RecoveryRules.evaluateHrvBaseline(RecoveryRules.HrvBaselineInput(hrvSamples, refDate)) }.getOrNull()
        } else null

        val rhrRows = rows(RecordTypeCode.RESTING_HEART_RATE, refDate.minusDays(35).atStartOfDay(zoneId).toInstant().toEpochMilli())
        val rhrDaily = rhrRows.mapNotNull { row ->
            val p = decode(RestingHeartRatePayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            toLocalDate(row.startTimeEpochMs) to p.beatsPerMinute.toDouble()
        }.groupBy({ it.first }, { it.second }).map { (d, vals) -> d to vals.average() }
        val rhrBaseline = if (rhrDaily.isNotEmpty()) {
            runCatching { RecoveryRules.evaluateRhrBaselineDelta(RecoveryRules.RhrBaselineInput(rhrDaily, refDate)) }.getOrNull()
        } else null

        val skinStartMs = refDate.minusDays(35).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val skinRows = if (granted(RecordTypeCode.SKIN_TEMPERATURE)) {
            runCatching { healthCacheRepository.getOverlappingRecords(RecordTypeCode.SKIN_TEMPERATURE, skinStartMs, nowMs) }
                .getOrDefault(emptyList())
        } else emptyList()
        val skinSamples = skinRows.flatMap { row ->
            val p = decode(SkinTemperaturePayload.serializer(), row.payloadJson) ?: return@flatMap emptyList()
            val loc = mapSkinTempLocation(p.measurementLocation)
            val avg = p.deltas.takeIf { it.isNotEmpty() }?.map { it.deltaCelsius }?.average() ?: return@flatMap emptyList()
            listOf(RecoveryRules.SkinTempSample(toLocalDate(row.startTimeEpochMs), avg, loc))
        }
        val skinTempBaseline = if (skinSamples.isNotEmpty()) {
            runCatching { RecoveryRules.evaluateSkinTempDeltaBaseline(RecoveryRules.SkinTempBaselineInput(skinSamples, refDate)) }.getOrNull()
        } else null

        val respRows = rows(RecordTypeCode.RESPIRATORY_RATE, refDate.minusDays(35).atStartOfDay(zoneId).toInstant().toEpochMilli())
        val respDaily = respRows.mapNotNull { row ->
            val p = decode(RespiratoryRatePayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            toLocalDate(row.startTimeEpochMs) to p.breathsPerMinute
        }.groupBy({ it.first }, { it.second }).map { (d, vals) -> d to vals.average() }
        val respRateBaseline = if (respDaily.isNotEmpty()) {
            runCatching { RecoveryRules.evaluateRespRateBaselineDelta(RecoveryRules.RespRateBaselineInput(respDaily, refDate)) }.getOrNull()
        } else null

        val recoverySummary = runCatching {
            RecoveryRules.evaluateSignalSummaryUnweighted(
                RecoveryRules.RecoverySignalSummaryInput(
                    hrv = hrvBaseline,
                    rhr = rhrBaseline,
                    skinTemp = skinTempBaseline,
                    respRate = respRateBaseline,
                ),
            )
        }.getOrNull()

        val latestSleepHrvPoints = latestSleep?.let { s ->
            hrvRows.filter { it.startTimeEpochMs in s.startTime.toEpochMilli()..s.endTime.toEpochMilli() }
                .sortedBy { it.startTimeEpochMs }
                .mapNotNull { decode(HeartRateVariabilityPayload.serializer(), it.payloadJson)?.rmssdMillis }
        }.orEmpty()

        // Cardio (#15–#17)
        val vo2Rows = rows(RecordTypeCode.VO2_MAX)
        val vo2Samples = vo2Rows.mapNotNull { row ->
            val p = decode(Vo2MaxPayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            CardioRules.Vo2MaxSample(toLocalDate(row.startTimeEpochMs), p.vo2MlPerMinKg, mapVo2Method(p.measurementMethod))
        }
        val vo2Max = if (vo2Samples.isNotEmpty()) {
            runCatching { CardioRules.evaluateVo2MaxFriendReference(CardioRules.Vo2MaxInput(vo2Samples, refDate, profileCtx)) }.getOrNull()
        } else null
        val rhrCardioRef = if (rhrDaily.isNotEmpty()) {
            runCatching { CardioRules.evaluateRhrReferenceBand(CardioRules.CardioRhrInput(rhrDaily, refDate)) }.getOrNull()
        } else null
        val hrMaxEstimate = runCatching { CardioRules.evaluateHrMax(profileCtx) }.getOrNull()

        // Workouts (#20–#21)
        val exRows = rows(RecordTypeCode.EXERCISE_SESSION, refDate.minusDays(42).atStartOfDay(zoneId).toInstant().toEpochMilli())
        val exEntries = exRows.mapNotNull { row ->
            val p = decode(ExerciseSessionPayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            val dur = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L) / 60_000.0
            WorkoutRules.ExerciseSessionEntry(
                date = toLocalDate(row.startTimeEpochMs),
                durationMinutes = dur,
                rateOfPerceivedExertion = p.rateOfPerceivedExertion?.toDouble(),
                isStrength = isStrengthExercise(p.exerciseType),
            )
        }
        val weeklyVolume = if (exEntries.isNotEmpty()) {
            runCatching { WorkoutRules.evaluateWeeklyVolumeTrend(WorkoutRules.WeeklyVolumeInput(exEntries, refDate)) }.getOrNull()
        } else null
        val strengthDays = if (granted(RecordTypeCode.EXERCISE_SESSION)) {
            runCatching { WorkoutRules.evaluateStrengthDaysWeekly(WorkoutRules.StrengthDaysInput(exEntries, refDate)) }.getOrNull()
        } else null
        val recentWeeklyWorkoutMinutes = (4 downTo 0).map { weekOffset ->
            val end = refDate.minusDays((weekOffset * 7).toLong())
            val start = end.minusDays(6)
            exEntries.filter { it.date in start..end }.sumOf { it.durationMinutes }
        }

        // Body (#22–#26)
        val weightRows = rows(RecordTypeCode.WEIGHT)
        val weights = weightRows.sortedBy { it.startTimeEpochMs }.mapNotNull { row ->
            val p = decode(WeightPayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            toLocalDate(row.startTimeEpochMs) to p.kilograms
        }
        val heightMeters = rows(RecordTypeCode.HEIGHT, 0L).maxByOrNull { it.startTimeEpochMs }?.let { row ->
            decode(HeightPayload.serializer(), row.payloadJson)?.meters
        }
        val weightTrend = if (weights.isNotEmpty()) {
            runCatching { BodyCompositionRules.evaluateWeightRollingTrend(BodyCompositionRules.WeightTrendInput(weights, refDate)) }.getOrNull()
        } else null
        val bmiRef = if (weights.isNotEmpty()) {
            runCatching { BodyCompositionRules.evaluateBmiReference(BodyCompositionRules.BmiInput(weights, heightMeters, refDate, profileCtx)) }.getOrNull()
        } else null
        val bfRows = rows(RecordTypeCode.BODY_FAT)
        val bfList = bfRows.mapNotNull { row ->
            decode(BodyFatPayload.serializer(), row.payloadJson)?.let { toLocalDate(row.startTimeEpochMs) to it.percentage }
        }
        val bodyFatRef = if (bfList.isNotEmpty()) {
            runCatching { BodyCompositionRules.evaluateBodyFatReference(BodyCompositionRules.BodyFatInput(bfList, refDate, profileCtx)) }.getOrNull()
        } else null
        val leanTrend = rows(RecordTypeCode.LEAN_BODY_MASS).mapNotNull { row ->
            decode(MassPayload.serializer(), row.payloadJson)?.let { toLocalDate(row.startTimeEpochMs) to it.kilograms }
        }.takeIf { it.isNotEmpty() }?.let {
            runCatching {
                BodyCompositionRules.evaluateCompositionPersonalTrend(
                    BodyCompositionRules.CompositionTrendInput(BodyCompositionRules.CompositionMetricType.LEAN_BODY_MASS, it, refDate),
                )
            }.getOrNull()
        }
        val boneTrend = rows(RecordTypeCode.BONE_MASS).mapNotNull { row ->
            decode(MassPayload.serializer(), row.payloadJson)?.let { toLocalDate(row.startTimeEpochMs) to it.kilograms }
        }.takeIf { it.isNotEmpty() }?.let {
            runCatching {
                BodyCompositionRules.evaluateCompositionPersonalTrend(
                    BodyCompositionRules.CompositionTrendInput(BodyCompositionRules.CompositionMetricType.BONE_MASS, it, refDate),
                )
            }.getOrNull()
        }
        val waterTrend = rows(RecordTypeCode.BODY_WATER_MASS).mapNotNull { row ->
            decode(MassPayload.serializer(), row.payloadJson)?.let { toLocalDate(row.startTimeEpochMs) to it.kilograms }
        }.takeIf { it.isNotEmpty() }?.let {
            runCatching {
                BodyCompositionRules.evaluateCompositionPersonalTrend(
                    BodyCompositionRules.CompositionTrendInput(BodyCompositionRules.CompositionMetricType.BODY_WATER_MASS, it, refDate),
                )
            }.getOrNull()
        }
        val recordedBmr = rows(RecordTypeCode.BASAL_METABOLIC_RATE).maxByOrNull { it.startTimeEpochMs }?.let { row ->
            decode(BasalMetabolicRatePayload.serializer(), row.payloadJson)?.kilocaloriesPerDay
        }
        val bmrEstimate = runCatching {
            BodyCompositionRules.evaluateBmrMifflinStJeor(
                BodyCompositionRules.BmrInput(recordedBmr, weights, heightMeters, refDate, profileCtx),
            )
        }.getOrNull()

        // Clinical (#27–#31)
        val bpReadings = rows(RecordTypeCode.BLOOD_PRESSURE).mapNotNull { row ->
            val p = decode(BloodPressurePayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            ClinicalReferenceRules.BpReading(toLocalDate(row.startTimeEpochMs), p.systolicMmHg, p.diastolicMmHg)
        }
        val bpRef = if (bpReadings.isNotEmpty()) {
            runCatching { ClinicalReferenceRules.evaluateBpReference(ClinicalReferenceRules.BpReferenceInput(bpReadings, refDate)) }.getOrNull()
        } else null

        val spo2Daily = rows(RecordTypeCode.OXYGEN_SATURATION).mapNotNull { row ->
            decode(OxygenSaturationPayload.serializer(), row.payloadJson)?.let { toLocalDate(row.startTimeEpochMs) to it.percentage }
        }
        val spo2Ref = if (spo2Daily.isNotEmpty()) {
            runCatching { ClinicalReferenceRules.evaluateSpo2Reference(ClinicalReferenceRules.Spo2Input(spo2Daily, refDate)) }.getOrNull()
        } else null

        val glucoseReadings = rows(RecordTypeCode.BLOOD_GLUCOSE).mapNotNull { row ->
            val p = decode(BloodGlucosePayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            ClinicalReferenceRules.GlucoseReading(
                date = toLocalDate(row.startTimeEpochMs),
                valueMgDl = p.millimolesPerLiter * 18.0182,
                relationToMeal = mapGlucoseRelation(p.relationToMeal),
                specimenSource = mapSpecimenSource(p.specimenSource),
            )
        }
        val glucoseRef = glucoseReadings.lastOrNull()?.let {
            runCatching { ClinicalReferenceRules.evaluateGlucoseReference(ClinicalReferenceRules.GlucoseReferenceInput(it, profileCtx)) }.getOrNull()
        }
        val cgmReadings = glucoseReadings.filter { it.specimenSource == ClinicalReferenceRules.GlucoseSpecimenSource.INTERSTITIAL_FLUID }
        val cgmTir = if (cgmReadings.isNotEmpty()) {
            val coveredDays = cgmReadings.map { it.date }.distinct().size
            val density = (coveredDays / 14.0).coerceIn(0.0, 1.0)
            runCatching { ClinicalReferenceRules.evaluateCgmTir(ClinicalReferenceRules.CgmTirInput(cgmReadings, refDate, density)) }.getOrNull()
        } else null

        val bodyTempSamples = rows(RecordTypeCode.BODY_TEMPERATURE).mapNotNull { row ->
            val p = decode(BodyTemperaturePayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            ClinicalReferenceRules.BodyTempSample(toLocalDate(row.startTimeEpochMs), p.celsius, mapBodyTempLocation(p.measurementLocation))
        }
        val bodyTempRef = if (bodyTempSamples.isNotEmpty()) {
            runCatching { ClinicalReferenceRules.evaluateBodyTempReference(ClinicalReferenceRules.BodyTempInput(bodyTempSamples, refDate)) }.getOrNull()
        } else null

        // Single batched heart_rate_minutes fetch covering sleep waterfall, nocturnal dip, and 42d TRIMP.
        val hrGranted = granted(RecordTypeCode.HEART_RATE)
        val latestHrRest = rhrDaily.maxByOrNull { it.first }?.second
        val resolvedHrMax = hrMaxEstimate?.payload?.hrMaxBpm
        val needsHrForWorkouts = exRows.isNotEmpty() &&
            latestHrRest != null &&
            resolvedHrMax != null &&
            resolvedHrMax > latestHrRest
        val collapsedHrMinutes: List<CachedHeartRateMinute> = if (hrGranted && (latestSleep != null || needsHrForWorkouts)) {
            val baseHrStartMin = refDate.minusDays(42).atStartOfDay(zoneId).toEpochSecond() / 60L
            val baseHrEndMin = refDate.plusDays(1).atStartOfDay(zoneId).toEpochSecond() / 60L
            val sleepMinStart = sleepSessions.take(30).minOfOrNull { it.startTime.epochSecond / 60L }
            val sleepMaxEnd = sleepSessions.take(30).maxOfOrNull {
                maxOf(
                    it.endTime.epochSecond / 60L,
                    toLocalDate(it.endTime.toEpochMilli()).plusDays(1).atStartOfDay(zoneId).toEpochSecond() / 60L,
                )
            }
            val exMinStart = exRows.minOfOrNull { it.startTimeEpochMs / 60_000L }
            val exMaxEnd = exRows.maxOfOrNull { it.endTimeEpochMs / 60_000L }
            val hrStartMin = listOfNotNull(baseHrStartMin, sleepMinStart, exMinStart).minOrNull() ?: baseHrStartMin
            val hrEndMin = listOfNotNull(baseHrEndMin, sleepMaxEnd, exMaxEnd).maxOrNull() ?: baseHrEndMin
            runCatching {
                TimeSeriesLoader.collapseHeartRateMinutes(
                    healthCacheRepository.getHeartRateMinutes(hrStartMin, hrEndMin),
                )
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        // Overnight waterfall points (best-effort)
        val latestSleepHrPoints = latestSleep?.let { s ->
            val startMin = s.startTime.epochSecond / 60L
            val endMin = s.endTime.epochSecond / 60L
            sliceByEpochMinute(collapsedHrMinutes, startMin, endMin).map { it.avgBpm.toInt() }
        }.orEmpty()

        // Epic 12: Overnight HR Dip (sleep vs awake HR over last 30 nights)
        val nocturnalHrDip = if (hrGranted && sleepSessions.isNotEmpty()) {
            runCatching {
                val dipSamples = sleepSessions.take(30).mapNotNull { s ->
                    val sDate = toLocalDate(s.endTime.toEpochMilli())
                    val sStartMin = s.startTime.epochSecond / 60L
                    val sEndMin = s.endTime.epochSecond / 60L
                    val sleepHr = sliceByEpochMinute(collapsedHrMinutes, sStartMin, sEndMin)
                    val dayStartMin = sDate.atStartOfDay(zoneId).toEpochSecond() / 60L
                    val dayEndMin = sDate.plusDays(1).atStartOfDay(zoneId).toEpochSecond() / 60L
                    val awakeHr = sliceByEpochMinute(collapsedHrMinutes, dayStartMin, dayEndMin)
                        .filter { it.epochMinute !in sStartMin..sEndMin }
                    ExtendedOpenScienceRules.DailyHrDipSample(
                        dateIso = sDate.toString(),
                        sleepAvgBpm = sleepHr.takeIf { it.isNotEmpty() }?.map { it.avgBpm }?.average(),
                        awakeAvgBpm = awakeHr.takeIf { it.isNotEmpty() }?.map { it.avgBpm }?.average(),
                        sleepSampleMinutes = sleepHr.size,
                        awakeSampleMinutes = awakeHr.size,
                    )
                }
                ExtendedOpenScienceRules.evaluateNocturnalHrDip(
                    ExtendedOpenScienceRules.NocturnalHrDipInput(dipSamples),
                )
            }.getOrNull()
        } else null

        // Epic 12: Banister TRIMP -> CTL/ATL/TSB & Foster weekly monotony/strain
        val dailyTrimpByDate = mutableMapOf<LocalDate, Double>()
        val dailySrpeByDate = mutableMapOf<LocalDate, Double>()
        if (exRows.isNotEmpty()) {
            for (row in exRows) {
                val d = toLocalDate(row.startTimeEpochMs)
                val p = decode(ExerciseSessionPayload.serializer(), row.payloadJson)
                val durMin = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L) / 60_000.0
                val rpe = p?.rateOfPerceivedExertion?.takeIf { it in 0f..10f }?.toDouble()
                if (rpe != null) {
                    dailySrpeByDate[d] = (dailySrpeByDate[d] ?: 0.0) + (durMin * rpe)
                }
                if (hrGranted && latestHrRest != null && resolvedHrMax != null && resolvedHrMax > latestHrRest) {
                    val hrMins = sliceByEpochMinute(
                        collapsedHrMinutes,
                        row.startTimeEpochMs / 60_000L,
                        row.endTimeEpochMs / 60_000L,
                    )
                    if (hrMins.isNotEmpty()) {
                        val trimpEval = ExtendedOpenScienceRules.evaluateBanisterTrimp(
                            ExtendedOpenScienceRules.BanisterTrimpInput(
                                workoutId = row.recordId,
                                segments = hrMins.map { ExtendedOpenScienceRules.HrDurationSegment(1.0, it.avgBpm) },
                                hrRestBpm = latestHrRest,
                                hrMaxBpm = resolvedHrMax,
                                biologicalSex = profile.biologicalSex,
                            ),
                        )
                        if (trimpEval is InsightEvaluation.Computed) {
                            dailyTrimpByDate[d] = (dailyTrimpByDate[d] ?: 0.0) + trimpEval.payload.trimp
                        }
                    }
                }
            }
        }
        val fitnessFatigue = if (dailyTrimpByDate.isNotEmpty()) {
            val loads = (41 downTo 0).map { offset ->
                val d = refDate.minusDays(offset.toLong())
                ExtendedOpenScienceRules.DailyLoadEntry(d.toString(), dailyTrimpByDate[d] ?: 0.0)
            }
            runCatching {
                ExtendedOpenScienceRules.evaluateFitnessFatigueForm(
                    ExtendedOpenScienceRules.FitnessFatigueInput(loads),
                )
            }.getOrNull()
        } else null

        val fosterSourceMap = if (dailySrpeByDate.isNotEmpty()) dailySrpeByDate else dailyTrimpByDate
        val fosterTag = if (dailySrpeByDate.isNotEmpty()) "sRPE" else "Banister TRIMP"
        val fosterMonotony = if (fosterSourceMap.isNotEmpty()) {
            val loads7 = (6 downTo 0).map { offset -> fosterSourceMap[refDate.minusDays(offset.toLong())] ?: 0.0 }
            runCatching {
                ExtendedOpenScienceRules.evaluateFosterMonotonyStrain(
                    ExtendedOpenScienceRules.FosterMonotonyInput(loads7, sourceTag = fosterTag),
                )
            }.getOrNull()
        } else null

        val hasSyncedVo2 = vo2Samples.isNotEmpty()
        val latestMidpointHour = latestSleep?.let { s ->
            val midMs = (s.startTime.toEpochMilli() + s.endTime.toEpochMilli()) / 2L
            val zdt = Instant.ofEpochMilli(midMs).atZone(zoneId)
            zdt.hour + (zdt.minute / 60.0)
        }
        val latestSleepDurMin = latestSleep?.let { s ->
            (s.endTime.toEpochMilli() - s.startTime.toEpochMilli()).coerceAtLeast(0L) / 60_000.0
        }

        val baseSnapshot = Epic2InsightSnapshot(
            referenceDate = refDate,
            mvpaWeekly = mvpaWeekly,
            stepsDaily = stepsDaily,
            activeEnergy = activeEnergy,
            sleepDuration = sleepDuration,
            sleepEfficiency = sleepEfficiency,
            sleepStages = sleepStages,
            sleepRegularity = sleepRegularity,
            mindfulnessWeekly = mindfulnessWeekly,
            latestSleepSession = latestSleep,
            hrvBaseline = hrvBaseline,
            rhrBaseline = rhrBaseline,
            skinTempBaseline = skinTempBaseline,
            respRateBaseline = respRateBaseline,
            recoverySummary = recoverySummary,
            vo2Max = vo2Max,
            rhrCardioRef = rhrCardioRef,
            hrMaxEstimate = hrMaxEstimate,
            weeklyVolume = weeklyVolume,
            strengthDays = strengthDays,
            weightTrend = weightTrend,
            bmiRef = bmiRef,
            bodyFatRef = bodyFatRef,
            leanTrend = leanTrend,
            boneTrend = boneTrend,
            waterTrend = waterTrend,
            bmrEstimate = bmrEstimate,
            bpRef = bpRef,
            spo2Ref = spo2Ref,
            glucoseRef = glucoseRef,
            cgmTir = cgmTir,
            bodyTempRef = bodyTempRef,
            latestSleepHrPoints = latestSleepHrPoints,
            latestSleepHrvPoints = latestSleepHrvPoints,
            recentDailySteps = recentDailySteps,
            recentWeeklyWorkoutMinutes = recentWeeklyWorkoutMinutes,
            recentWeightPointsKg = weights.takeLast(12).map { it.second },
            nocturnalHrDip = nocturnalHrDip,
            fitnessFatigue = fitnessFatigue,
            fosterMonotony = fosterMonotony,
            latestSleepMidpointHourLocal = latestMidpointHour,
            latestSleepDurationMinutes = sleepDuration?.payload?.durationMinutes?.toDouble() ?: latestSleepDurMin,
            latestSleepEfficiencyPct = sleepEfficiency?.payload?.efficiencyPct,
            sleepRegularityMidpointSdMin = sleepRegularity?.payload?.midpointSdMin,
            latestRhrBpm = latestHrRest,
            hasSyncedVo2Max = hasSyncedVo2,
        )
        return recomputeRoughEstimatesOnly(baseSnapshot, profile)
    }

    /**
     * Recomputes strictly opt-in rough aerobic estimates (HUNT fitness age, Uth VO2max ratio)
     * purely in memory from an already-evaluated [Epic2InsightSnapshot] with zero DB reads.
     */
    fun recomputeRoughEstimatesOnly(
        base: Epic2InsightSnapshot,
        profile: LocalUserProfile,
    ): Epic2InsightSnapshot {
        val latestHrRest = base.latestRhrBpm
        val resolvedHrMax = base.hrMaxEstimate?.payload?.hrMaxBpm
        val huntFitnessAge = if (profile.showRoughEstimates) {
            runCatching {
                ExtendedOpenScienceRules.evaluateHuntFitnessAge(
                    ExtendedOpenScienceRules.HuntFitnessAgeInput(
                        ageYears = profile.ageYears,
                        biologicalSex = profile.biologicalSex,
                        waistCircumferenceCm = profile.waistCircumferenceCm,
                        rhrBpm = latestHrRest,
                        huntActivityIndex = profile.huntActivityIndex,
                    ),
                )
            }.getOrNull()
        } else null
        val uthVo2MaxRatio = if (profile.showRoughEstimates) {
            runCatching {
                ExtendedOpenScienceRules.evaluateUthVo2MaxRatio(
                    ExtendedOpenScienceRules.UthVo2MaxInput(
                        hrMaxBpm = resolvedHrMax,
                        hrRestBpm = latestHrRest,
                        hrMaxIsEstimated = profile.measuredHrMaxBpm == null,
                        hasSyncedVo2Max = base.hasSyncedVo2Max,
                    ),
                )
            }.getOrNull()
        } else null
        return base.copy(
            huntFitnessAge = huntFitnessAge,
            uthVo2MaxRatio = uthVo2MaxRatio,
        )
    }

    private fun sliceByEpochMinute(
        sorted: List<CachedHeartRateMinute>,
        startMin: Long,
        endMin: Long,
    ): List<CachedHeartRateMinute> {
        if (sorted.isEmpty() || endMin < startMin) return emptyList()
        var lo = 0
        var hi = sorted.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (sorted[mid].epochMinute < startMin) lo = mid + 1 else hi = mid
        }
        val from = lo
        lo = from
        hi = sorted.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (sorted[mid].epochMinute <= endMin) lo = mid + 1 else hi = mid
        }
        return if (from < lo) sorted.subList(from, lo) else emptyList()
    }

    private fun toLocalDate(epochMs: Long): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()

    private fun <T> decode(serializer: KSerializer<T>, rawJson: String): T? =
        runCatching { RecordPayloadCodec.decode(serializer, rawJson) }.getOrNull()

    private fun mapSleepStage(code: Int): SleepRules.SleepStageType = when (code) {
        1 -> SleepRules.SleepStageType.AWAKE
        2 -> SleepRules.SleepStageType.SLEEPING
        3 -> SleepRules.SleepStageType.OUT_OF_BED
        4 -> SleepRules.SleepStageType.LIGHT
        5 -> SleepRules.SleepStageType.DEEP
        6 -> SleepRules.SleepStageType.REM
        7 -> SleepRules.SleepStageType.AWAKE_IN_BED
        else -> SleepRules.SleepStageType.UNKNOWN
    }

    private fun mapSkinTempLocation(code: Int): RecoveryRules.SkinTempLocation = when (code) {
        1 -> RecoveryRules.SkinTempLocation.FINGER
        2 -> RecoveryRules.SkinTempLocation.TOE
        3 -> RecoveryRules.SkinTempLocation.WRIST
        else -> RecoveryRules.SkinTempLocation.UNKNOWN
    }

    private fun mapVo2Method(code: Int): CardioRules.Vo2MaxMethod = when (code) {
        1 -> CardioRules.Vo2MaxMethod.METABOLIC_CART
        2 -> CardioRules.Vo2MaxMethod.HEART_RATE_RATIO
        3 -> CardioRules.Vo2MaxMethod.COOPER_TEST
        4 -> CardioRules.Vo2MaxMethod.MULTISTAGE_FITNESS_TEST
        5 -> CardioRules.Vo2MaxMethod.ROCKPORT_FITNESS_TEST
        else -> CardioRules.Vo2MaxMethod.OTHER
    }

    private fun mapGlucoseRelation(code: Int): ClinicalReferenceRules.GlucoseRelationToMeal = when (code) {
        1 -> ClinicalReferenceRules.GlucoseRelationToMeal.GENERAL
        2 -> ClinicalReferenceRules.GlucoseRelationToMeal.FASTING
        3 -> ClinicalReferenceRules.GlucoseRelationToMeal.BEFORE_MEAL
        4 -> ClinicalReferenceRules.GlucoseRelationToMeal.AFTER_MEAL
        else -> ClinicalReferenceRules.GlucoseRelationToMeal.UNKNOWN
    }

    private fun mapSpecimenSource(code: Int): ClinicalReferenceRules.GlucoseSpecimenSource = when (code) {
        1 -> ClinicalReferenceRules.GlucoseSpecimenSource.INTERSTITIAL_FLUID
        2 -> ClinicalReferenceRules.GlucoseSpecimenSource.CAPILLARY_BLOOD
        3 -> ClinicalReferenceRules.GlucoseSpecimenSource.PLASMA
        4 -> ClinicalReferenceRules.GlucoseSpecimenSource.SERUM
        5 -> ClinicalReferenceRules.GlucoseSpecimenSource.TEARS
        6 -> ClinicalReferenceRules.GlucoseSpecimenSource.WHOLE_BLOOD
        else -> ClinicalReferenceRules.GlucoseSpecimenSource.UNKNOWN
    }

    private fun mapBodyTempLocation(code: Int): ClinicalReferenceRules.BodyTempLocation = when (code) {
        1 -> ClinicalReferenceRules.BodyTempLocation.AXILLARY
        3 -> ClinicalReferenceRules.BodyTempLocation.FOREHEAD
        4 -> ClinicalReferenceRules.BodyTempLocation.ORAL
        5 -> ClinicalReferenceRules.BodyTempLocation.RECTAL
        8 -> ClinicalReferenceRules.BodyTempLocation.TYMPANIC
        9 -> ClinicalReferenceRules.BodyTempLocation.WRIST
        else -> ClinicalReferenceRules.BodyTempLocation.OTHER
    }

    companion object {
        fun isStrengthExercise(exerciseType: Int): Boolean =
            exerciseType in setOf(10, 13, 70, 71, 80, 81) // Boot camp, calisthenics, strength/weightlifting codes
    }
}
