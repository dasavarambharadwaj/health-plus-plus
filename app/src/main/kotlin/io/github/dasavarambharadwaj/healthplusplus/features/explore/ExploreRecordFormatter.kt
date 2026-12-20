package io.github.dasavarambharadwaj.healthplusplus.features.explore

import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayProvenance
import io.github.dasavarambharadwaj.healthplusplus.features.today.formatDateTime
import io.github.dasavarambharadwaj.healthplusplus.features.today.formatDurationSeconds
import io.github.dasavarambharadwaj.healthplusplus.features.today.formatExerciseDuration
import io.github.dasavarambharadwaj.healthplusplus.features.today.formatQuantity
import io.github.dasavarambharadwaj.healthplusplus.features.today.formatRawNumber
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ActivityIntensityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BasalMetabolicRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodGlucosePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodPressurePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyFatPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CervicalMucusPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CyclingPedalingCadencePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.DistancePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ElevationGainedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EmptyRecordPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.FloorsClimbedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateVariabilityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeightPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HydrationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.MassPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.MenstruationFlowPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.MindfulnessSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.NutritionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.OvulationTestPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.OxygenSaturationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PowerPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RespiratoryRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SexualActivityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SpeedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsCadencePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.Vo2MaxPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.WeightPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.WheelchairPushesPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.ProvenanceSummary
import kotlinx.serialization.KSerializer
import java.time.ZoneId

data class FormattedRecordValue(
    val primary: String,
    val detailLines: List<String> = emptyList(),
)

/**
 * Pure raw formatter for all 42 `RecordTypeCode` payloads and provenance metadata (`E03-REQ-08`,
 * `E03-REQ-08b`, `INV-3`). Reuses [RecordPayloadCodec.json], [TodayProvenance], and
 * `TodayFormatting.kt`. Never computes derived readiness or recovery scores.
 */
object ExploreRecordFormatter {
    const val RAW_VALUE_UNAVAILABLE = "Raw value unavailable"

    fun formatRecord(
        row: CachedRecordRow,
        typeCode: RecordTypeCode,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): FormattedRecordValue {
        val durationMs = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)
        return try {
            when (typeCode) {
                RecordTypeCode.STEPS -> {
                    val p = decode(StepsPayload.serializer(), row.payloadJson)
                    val unit = if (p.count == 1L) "step" else "steps"
                    FormattedRecordValue(
                        primary = "${formatRawNumber(p.count.toDouble(), 0)} $unit",
                        detailLines = listOf("Window: ${formatWindow(row, zoneId)}"),
                    )
                }
                RecordTypeCode.STEPS_CADENCE -> {
                    val p = decode(StepsCadencePayload.serializer(), row.payloadJson)
                    formatSeriesDouble(
                        values = p.samples.map { it.rate },
                        unit = "steps/min",
                        maxFractionDigits = 0,
                        row = row,
                        zoneId = zoneId,
                    )
                }
                RecordTypeCode.DISTANCE -> {
                    val p = decode(DistancePayload.serializer(), row.payloadJson)
                    val text = if (p.meters >= 1000.0) {
                        formatQuantity(p.meters / 1000.0, "km", 2)
                    } else {
                        formatQuantity(p.meters, "m", 0)
                    }
                    FormattedRecordValue(
                        primary = text,
                        detailLines = listOf("Window: ${formatWindow(row, zoneId)}"),
                    )
                }
                RecordTypeCode.ACTIVE_CALORIES_BURNED,
                RecordTypeCode.TOTAL_CALORIES_BURNED,
                -> {
                    val p = decode(EnergyPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(
                        primary = formatQuantity(p.kilocalories, "kcal", 0),
                        detailLines = listOf("Window: ${formatWindow(row, zoneId)}"),
                    )
                }
                RecordTypeCode.ELEVATION_GAINED -> {
                    val p = decode(ElevationGainedPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(
                        primary = formatQuantity(p.meters, "m", 1),
                        detailLines = listOf("Window: ${formatWindow(row, zoneId)}"),
                    )
                }
                RecordTypeCode.FLOORS_CLIMBED -> {
                    val p = decode(FloorsClimbedPayload.serializer(), row.payloadJson)
                    val unit = if (p.floors == 1.0) "floor" else "floors"
                    FormattedRecordValue(
                        primary = formatQuantity(p.floors, unit, 1),
                        detailLines = listOf("Window: ${formatWindow(row, zoneId)}"),
                    )
                }
                RecordTypeCode.SPEED -> {
                    val p = decode(SpeedPayload.serializer(), row.payloadJson)
                    formatSeriesDouble(
                        values = p.samples.map { it.metersPerSecond },
                        unit = "m/s",
                        maxFractionDigits = 2,
                        row = row,
                        zoneId = zoneId,
                    )
                }
                RecordTypeCode.POWER -> {
                    val p = decode(PowerPayload.serializer(), row.payloadJson)
                    formatSeriesDouble(
                        values = p.samples.map { it.watts },
                        unit = "W",
                        maxFractionDigits = 0,
                        row = row,
                        zoneId = zoneId,
                    )
                }
                RecordTypeCode.CYCLING_PEDALING_CADENCE -> {
                    val p = decode(CyclingPedalingCadencePayload.serializer(), row.payloadJson)
                    formatSeriesDouble(
                        values = p.samples.map { it.revolutionsPerMinute },
                        unit = "rpm",
                        maxFractionDigits = 0,
                        row = row,
                        zoneId = zoneId,
                    )
                }
                RecordTypeCode.WHEELCHAIR_PUSHES -> {
                    val p = decode(WheelchairPushesPayload.serializer(), row.payloadJson)
                    val unit = if (p.count == 1L) "push" else "pushes"
                    FormattedRecordValue(
                        primary = "${formatRawNumber(p.count.toDouble(), 0)} $unit",
                        detailLines = listOf("Window: ${formatWindow(row, zoneId)}"),
                    )
                }
                RecordTypeCode.EXERCISE_SESSION -> {
                    val p = decode(ExerciseSessionPayload.serializer(), row.payloadJson)
                    val label = p.title?.takeIf(String::isNotBlank) ?: exerciseTypeLabel(p.exerciseType)
                    val duration = formatExerciseDuration(durationMs)
                    FormattedRecordValue(
                        primary = "$label · $duration",
                        detailLines = buildList {
                            add("Activity: ${exerciseTypeLabel(p.exerciseType)}")
                            add("Window: ${formatWindow(row, zoneId)}")
                            if (p.segments.isNotEmpty()) add("Segments: ${p.segments.size}")
                            if (p.laps.isNotEmpty()) add("Laps: ${p.laps.size}")
                            p.rateOfPerceivedExertion?.let { add("RPE: ${formatRawNumber(it.toDouble(), 1)}") }
                            p.notes?.takeIf(String::isNotBlank)?.let { add("Notes: $it") }
                        },
                    )
                }
                RecordTypeCode.PLANNED_EXERCISE_SESSION -> {
                    val p = decode(PlannedExerciseSessionPayload.serializer(), row.payloadJson)
                    val label = p.title?.takeIf(String::isNotBlank) ?: exerciseTypeLabel(p.exerciseType)
                    val summary = when {
                        p.blocks.isNotEmpty() -> {
                            val blockWord = if (p.blocks.size == 1) "block" else "blocks"
                            "$label · ${p.blocks.size} $blockWord"
                        }
                        durationMs > 0L -> "$label · ${formatExerciseDuration(durationMs)}"
                        else -> label
                    }
                    FormattedRecordValue(
                        primary = summary,
                        detailLines = buildList {
                            add("Activity: ${exerciseTypeLabel(p.exerciseType)}")
                            add("Window: ${formatWindow(row, zoneId)}")
                            add("Blocks: ${p.blocks.size}")
                            add("Explicit time: ${if (p.hasExplicitTime) "Yes" else "No"}")
                            p.notes?.takeIf(String::isNotBlank)?.let { add("Notes: $it") }
                        },
                    )
                }
                RecordTypeCode.ACTIVITY_INTENSITY -> {
                    val p = decode(ActivityIntensityPayload.serializer(), row.payloadJson)
                    val label = activityIntensityLabel(p.activityIntensityType)
                    FormattedRecordValue(
                        primary = "$label · ${formatExerciseDuration(durationMs)}",
                        detailLines = listOf("Window: ${formatWindow(row, zoneId)}"),
                    )
                }
                RecordTypeCode.HEART_RATE -> {
                    val p = decode(HeartRatePayload.serializer(), row.payloadJson)
                    if (p.samples.isEmpty()) {
                        FormattedRecordValue(primary = "0 samples")
                    } else {
                        val min = p.samples.minOf { it.beatsPerMinute }
                        val max = p.samples.maxOf { it.beatsPerMinute }
                        val avg = p.samples.map { it.beatsPerMinute }.average()
                        val primary = if (min == max) "$min bpm" else "$min–$max bpm"
                        FormattedRecordValue(
                            primary = primary,
                            detailLines = listOf(
                                "Average: ${formatQuantity(avg, "bpm", 0)} · Samples: ${p.samples.size}",
                                "Window: ${formatWindow(row, zoneId)}",
                            ),
                        )
                    }
                }
                RecordTypeCode.RESTING_HEART_RATE -> {
                    val p = decode(RestingHeartRatePayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = "${p.beatsPerMinute} bpm")
                }
                RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD -> {
                    val p = decode(HeartRateVariabilityPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = formatQuantity(p.rmssdMillis, "ms", 1))
                }
                RecordTypeCode.VO2_MAX -> {
                    val p = decode(Vo2MaxPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(
                        primary = formatQuantity(p.vo2MlPerMinKg, "mL/kg/min", 1),
                        detailLines = listOf("Method: ${vo2MaxMethodLabel(p.measurementMethod)}"),
                    )
                }
                RecordTypeCode.RESPIRATORY_RATE -> {
                    val p = decode(RespiratoryRatePayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = formatQuantity(p.breathsPerMinute, "br/min", 1))
                }
                RecordTypeCode.SLEEP_SESSION -> {
                    val p = decode(SleepSessionPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(
                        primary = formatDurationSeconds(durationMs / 1000L),
                        detailLines = buildList {
                            p.title?.takeIf(String::isNotBlank)?.let { add("Title: $it") }
                            add("Window: ${formatWindow(row, zoneId)}")
                            if (p.stages.isNotEmpty()) add("Stages: ${p.stages.size}")
                            p.notes?.takeIf(String::isNotBlank)?.let { add("Notes: $it") }
                        },
                    )
                }
                RecordTypeCode.MINDFULNESS_SESSION -> {
                    val p = decode(MindfulnessSessionPayload.serializer(), row.payloadJson)
                    val label = p.title?.takeIf(String::isNotBlank)
                        ?: mindfulnessTypeLabel(p.mindfulnessSessionType)
                    FormattedRecordValue(
                        primary = "$label · ${formatExerciseDuration(durationMs)}",
                        detailLines = buildList {
                            add("Type: ${mindfulnessTypeLabel(p.mindfulnessSessionType)}")
                            add("Window: ${formatWindow(row, zoneId)}")
                            p.notes?.takeIf(String::isNotBlank)?.let { add("Notes: $it") }
                        },
                    )
                }
                RecordTypeCode.WEIGHT -> {
                    val p = decode(WeightPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = formatQuantity(p.kilograms, "kg", 1))
                }
                RecordTypeCode.HEIGHT -> {
                    val p = decode(HeightPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = formatQuantity(p.meters, "m", 2))
                }
                RecordTypeCode.BODY_FAT -> {
                    val p = decode(BodyFatPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = formatQuantity(p.percentage, "%", 1))
                }
                RecordTypeCode.LEAN_BODY_MASS -> {
                    val p = decode(MassPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = formatQuantity(p.kilograms, "kg", 1))
                }
                RecordTypeCode.BONE_MASS -> {
                    val p = decode(MassPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = formatQuantity(p.kilograms, "kg", 2))
                }
                RecordTypeCode.BODY_WATER_MASS -> {
                    val p = decode(MassPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = formatQuantity(p.kilograms, "kg", 1))
                }
                RecordTypeCode.BASAL_METABOLIC_RATE -> {
                    val p = decode(BasalMetabolicRatePayload.serializer(), row.payloadJson)
                    FormattedRecordValue(
                        primary = formatQuantity(p.kilocaloriesPerDay, "kcal/day", 0),
                        detailLines = listOf("Power: ${formatQuantity(p.watts, "W", 1)}"),
                    )
                }
                RecordTypeCode.BLOOD_PRESSURE -> {
                    val p = decode(BloodPressurePayload.serializer(), row.payloadJson)
                    val sys = formatRawNumber(p.systolicMmHg, 0)
                    val dia = formatRawNumber(p.diastolicMmHg, 0)
                    FormattedRecordValue(
                        primary = "$sys/$dia mmHg",
                        detailLines = listOfNotNull(
                            bodyPositionLabel(p.bodyPosition)?.let { "Position: $it" },
                            bloodPressureLocationLabel(p.measurementLocation)?.let { "Location: $it" },
                        ),
                    )
                }
                RecordTypeCode.OXYGEN_SATURATION -> {
                    val p = decode(OxygenSaturationPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = formatQuantity(p.percentage, "%", 1))
                }
                RecordTypeCode.BLOOD_GLUCOSE -> {
                    val p = decode(BloodGlucosePayload.serializer(), row.payloadJson)
                    FormattedRecordValue(
                        primary = formatQuantity(p.millimolesPerLiter, "mmol/L", 1),
                        detailLines = listOfNotNull(
                            specimenSourceLabel(p.specimenSource)?.let { "Specimen: $it" },
                            mealTypeLabel(p.mealType)?.let { "Meal: $it" },
                            relationToMealLabel(p.relationToMeal)?.let { "Relation: $it" },
                        ),
                    )
                }
                RecordTypeCode.BODY_TEMPERATURE -> {
                    val p = decode(BodyTemperaturePayload.serializer(), row.payloadJson)
                    FormattedRecordValue(
                        primary = formatQuantity(p.celsius, "°C", 1),
                        detailLines = listOfNotNull(
                            bodyTemperatureLocationLabel(p.measurementLocation)?.let { "Location: $it" },
                        ),
                    )
                }
                RecordTypeCode.SKIN_TEMPERATURE -> {
                    val p = decode(SkinTemperaturePayload.serializer(), row.payloadJson)
                    val baseline = p.baselineCelsius
                    val primary = when {
                        p.deltas.isNotEmpty() -> formatSignedCelsiusDelta(p.deltas.map { it.deltaCelsius }.average())
                        baseline != null -> "${formatQuantity(baseline, "°C", 1)} baseline"
                        else -> "No deltas"
                    }
                    FormattedRecordValue(
                        primary = primary,
                        detailLines = buildList {
                            baseline?.let { add("Baseline: ${formatQuantity(it, "°C", 1)}") }
                            if (p.deltas.isNotEmpty()) add("Deltas: ${p.deltas.size}")
                            skinTemperatureLocationLabel(p.measurementLocation)?.let { add("Location: $it") }
                            add("Window: ${formatWindow(row, zoneId)}")
                        },
                    )
                }
                RecordTypeCode.HYDRATION -> {
                    val p = decode(HydrationPayload.serializer(), row.payloadJson)
                    val primary = if (p.liters >= 1.0) {
                        formatQuantity(p.liters, "L", 2)
                    } else {
                        formatQuantity(p.liters * 1000.0, "mL", 0)
                    }
                    FormattedRecordValue(
                        primary = primary,
                        detailLines = listOf("Window: ${formatWindow(row, zoneId)}"),
                    )
                }
                RecordTypeCode.NUTRITION -> {
                    val p = decode(NutritionPayload.serializer(), row.payloadJson)
                    val parts = buildList {
                        p.name?.takeIf(String::isNotBlank)?.let { add(it) }
                        p.energyKilocalories?.let { add(formatQuantity(it, "kcal", 0)) }
                        p.proteinGrams?.let { add("${formatQuantity(it, "g", 1)} protein") }
                    }
                    val mealLabel = mealTypeLabel(p.mealType)
                    val primary = when {
                        parts.isNotEmpty() -> parts.joinToString(" · ")
                        mealLabel != null -> mealLabel
                        else -> "Meal logged"
                    }
                    FormattedRecordValue(
                        primary = primary,
                        detailLines = buildNutritionDetails(p, row, zoneId),
                    )
                }
                RecordTypeCode.MENSTRUATION_PERIOD -> {
                    decode(EmptyRecordPayload.serializer(), row.payloadJson)
                    val primary = if (durationMs > 0L) {
                        formatPeriodDuration(durationMs)
                    } else {
                        "Logged"
                    }
                    FormattedRecordValue(
                        primary = primary,
                        detailLines = listOf("Window: ${formatWindow(row, zoneId)}"),
                    )
                }
                RecordTypeCode.MENSTRUATION_FLOW -> {
                    val p = decode(MenstruationFlowPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = menstruationFlowLabel(p.flow))
                }
                RecordTypeCode.BASAL_BODY_TEMPERATURE -> {
                    val p = decode(BodyTemperaturePayload.serializer(), row.payloadJson)
                    FormattedRecordValue(
                        primary = formatQuantity(p.celsius, "°C", 2),
                        detailLines = listOfNotNull(
                            bodyTemperatureLocationLabel(p.measurementLocation)?.let { "Location: $it" },
                        ),
                    )
                }
                RecordTypeCode.OVULATION_TEST -> {
                    val p = decode(OvulationTestPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = ovulationResultLabel(p.result))
                }
                RecordTypeCode.CERVICAL_MUCUS -> {
                    val p = decode(CervicalMucusPayload.serializer(), row.payloadJson)
                    val appearance = cervicalMucusAppearanceLabel(p.appearance)
                    val sensation = cervicalMucusSensationLabel(p.sensation)
                    val primary = listOfNotNull(appearance, sensation)
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString(" · ")
                        ?: "Unknown"
                    FormattedRecordValue(primary = primary)
                }
                RecordTypeCode.INTERMENSTRUAL_BLEEDING -> {
                    decode(EmptyRecordPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = "Logged")
                }
                RecordTypeCode.SEXUAL_ACTIVITY -> {
                    val p = decode(SexualActivityPayload.serializer(), row.payloadJson)
                    FormattedRecordValue(primary = sexualActivityLabel(p.protectionUsed))
                }
            }
        } catch (_: Exception) {
            FormattedRecordValue(
                primary = RAW_VALUE_UNAVAILABLE,
                detailLines = listOf(RAW_VALUE_UNAVAILABLE),
            )
        }
    }

    /**
     * Uses [TodayProvenance.deviceLabel] when manufacturer/model are present, falling back to
     * [formatDeviceTypeLabel] when both are null or blank. Returns `null` when no device metadata
     * is available so callers can omit the device segment cleanly.
     */
    fun formatDeviceLabel(
        manufacturer: String?,
        model: String?,
        deviceType: Int?,
    ): String? {
        val base = TodayProvenance(
            dataOriginPackage = "",
            deviceManufacturer = manufacturer,
            deviceModel = model,
        ).deviceLabel
        return base ?: formatDeviceTypeLabel(deviceType)
    }

    fun formatDeviceTypeLabel(deviceType: Int?): String? = when (deviceType) {
        1 -> "Watch"
        2 -> "Phone"
        3 -> "Scale"
        4 -> "Ring"
        5 -> "Head-mounted display"
        6 -> "Fitness band"
        7 -> "Chest strap"
        8 -> "Smart display"
        9 -> "Medical device"
        10 -> "Glasses"
        11 -> "Hearable"
        12 -> "Fitness machine"
        13 -> "Fitness equipment"
        14 -> "Portable computer"
        15 -> "Meter"
        else -> null
    }

    fun formatRecordingMethodLabel(recordingMethod: Int): String =
        TodayProvenance(
            dataOriginPackage = "",
            recordingMethod = recordingMethod,
        ).recordingMethodLabel

    fun formatProvenanceSummary(
        originPackage: String,
        manufacturer: String?,
        model: String?,
        deviceType: Int?,
        recordingMethod: Int,
    ): String {
        val device = formatDeviceLabel(manufacturer, model, deviceType)
        val method = formatRecordingMethodLabel(recordingMethod)
        return listOfNotNull(
            originPackage.takeIf(String::isNotBlank),
            device,
            method,
        ).joinToString(" · ")
    }

    fun toProvenanceItem(summary: ProvenanceSummary): ExploreProvenanceItemUi =
        ExploreProvenanceItemUi(
            originPackage = summary.dataOriginPackage,
            deviceLabel = formatDeviceLabel(
                manufacturer = summary.deviceManufacturer,
                model = summary.deviceModel,
                deviceType = summary.deviceType,
            ),
            recordingMethodLabel = formatRecordingMethodLabel(summary.recordingMethod),
            recordCount = summary.recordCount,
        )

    private fun formatSeriesDouble(
        values: List<Double>,
        unit: String,
        maxFractionDigits: Int,
        row: CachedRecordRow,
        zoneId: ZoneId,
    ): FormattedRecordValue {
        if (values.isEmpty()) return FormattedRecordValue(primary = "0 samples")
        val avg = values.average()
        val min = values.min()
        val max = values.max()
        return FormattedRecordValue(
            primary = formatQuantity(avg, unit, maxFractionDigits),
            detailLines = listOf(
                "Range: ${formatRawNumber(min, maxFractionDigits)}–${formatQuantity(max, unit, maxFractionDigits)} · Samples: ${values.size}",
                "Window: ${formatWindow(row, zoneId)}",
            ),
        )
    }

    private fun formatWindow(row: CachedRecordRow, zoneId: ZoneId): String {
        val start = formatDateTime(row.startTimeEpochMs, zoneId)
        return if (row.endTimeEpochMs > row.startTimeEpochMs) {
            "$start – ${formatDateTime(row.endTimeEpochMs, zoneId)}"
        } else {
            start
        }
    }

    private fun formatSignedCelsiusDelta(delta: Double): String {
        val base = formatQuantity(kotlin.math.abs(delta), "°C", 1)
        return when {
            delta > 0.0 -> "+$base"
            delta < 0.0 -> "-$base"
            else -> formatQuantity(0.0, "°C", 1)
        }
    }

    private fun formatPeriodDuration(durationMs: Long): String {
        val totalHours = durationMs / 3_600_000L
        return if (totalHours >= 24L) {
            val days = totalHours / 24L
            val unit = if (days == 1L) "day" else "days"
            "$days $unit"
        } else {
            formatDurationSeconds(durationMs / 1000L)
        }
    }

    private fun buildNutritionDetails(
        p: NutritionPayload,
        row: CachedRecordRow,
        zoneId: ZoneId,
    ): List<String> = buildList {
        mealTypeLabel(p.mealType)?.let { add("Meal: $it") }
        p.energyKilocalories?.let { add("Energy: ${formatQuantity(it, "kcal", 0)}") }
        p.energyFromFatKilocalories?.let { add("Energy from fat: ${formatQuantity(it, "kcal", 0)}") }
        p.proteinGrams?.let { add("Protein: ${formatQuantity(it, "g", 1)}") }
        p.totalCarbohydrateGrams?.let { add("Carbohydrates: ${formatQuantity(it, "g", 1)}") }
        p.dietaryFiberGrams?.let { add("Fiber: ${formatQuantity(it, "g", 1)}") }
        p.sugarGrams?.let { add("Sugar: ${formatQuantity(it, "g", 1)}") }
        p.totalFatGrams?.let { add("Total fat: ${formatQuantity(it, "g", 1)}") }
        p.saturatedFatGrams?.let { add("Saturated fat: ${formatQuantity(it, "g", 1)}") }
        p.unsaturatedFatGrams?.let { add("Unsaturated fat: ${formatQuantity(it, "g", 1)}") }
        p.monounsaturatedFatGrams?.let { add("Monounsaturated fat: ${formatQuantity(it, "g", 1)}") }
        p.polyunsaturatedFatGrams?.let { add("Polyunsaturated fat: ${formatQuantity(it, "g", 1)}") }
        p.transFatGrams?.let { add("Trans fat: ${formatQuantity(it, "g", 1)}") }
        p.cholesterolGrams?.let { add("Cholesterol: ${formatQuantity(it * 1000.0, "mg", 0)}") }
        p.sodiumGrams?.let { add("Sodium: ${formatQuantity(it * 1000.0, "mg", 0)}") }
        p.potassiumGrams?.let { add("Potassium: ${formatQuantity(it * 1000.0, "mg", 0)}") }
        p.caffeineGrams?.let { add("Caffeine: ${formatQuantity(it * 1000.0, "mg", 0)}") }
        val micronutrients = listOf(
            "Biotin" to p.biotinGrams,
            "Calcium" to p.calciumGrams,
            "Chloride" to p.chlorideGrams,
            "Chromium" to p.chromiumGrams,
            "Copper" to p.copperGrams,
            "Folate" to p.folateGrams,
            "Folic acid" to p.folicAcidGrams,
            "Iodine" to p.iodineGrams,
            "Iron" to p.ironGrams,
            "Magnesium" to p.magnesiumGrams,
            "Manganese" to p.manganeseGrams,
            "Molybdenum" to p.molybdenumGrams,
            "Niacin" to p.niacinGrams,
            "Pantothenic acid" to p.pantothenicAcidGrams,
            "Phosphorus" to p.phosphorusGrams,
            "Riboflavin" to p.riboflavinGrams,
            "Selenium" to p.seleniumGrams,
            "Thiamin" to p.thiaminGrams,
            "Vitamin A" to p.vitaminAGrams,
            "Vitamin B6" to p.vitaminB6Grams,
            "Vitamin B12" to p.vitaminB12Grams,
            "Vitamin C" to p.vitaminCGrams,
            "Vitamin D" to p.vitaminDGrams,
            "Vitamin E" to p.vitaminEGrams,
            "Vitamin K" to p.vitaminKGrams,
            "Zinc" to p.zincGrams,
        )
        micronutrients.forEach { (label, grams) ->
            if (grams != null) {
                val mg = grams * 1000.0
                val formatted = if (mg >= 1.0) {
                    formatQuantity(mg, "mg", 1)
                } else {
                    formatQuantity(mg * 1000.0, "mcg", 1)
                }
                add("$label: $formatted")
            }
        }
        add("Window: ${formatWindow(row, zoneId)}")
    }

    private fun <T> decode(serializer: KSerializer<T>, rawJson: String): T =
        RecordPayloadCodec.json.decodeFromString(serializer, rawJson)

    private fun activityIntensityLabel(type: Int): String = when (type) {
        0 -> "Moderate"
        1 -> "Vigorous"
        else -> "Intensity $type"
    }

    private fun mindfulnessTypeLabel(type: Int): String = when (type) {
        1 -> "Meditation"
        2 -> "Breathing"
        3 -> "Music"
        4 -> "Movement"
        5 -> "Unguided"
        else -> "Mindfulness"
    }

    private fun vo2MaxMethodLabel(method: Int): String = when (method) {
        1 -> "Metabolic cart"
        2 -> "Heart rate ratio"
        3 -> "Cooper test"
        4 -> "Multistage fitness test"
        5 -> "Rockport fitness test"
        else -> "Other"
    }

    private fun bodyPositionLabel(position: Int): String? = when (position) {
        1 -> "Standing"
        2 -> "Sitting"
        3 -> "Lying down"
        4 -> "Reclining"
        else -> null
    }

    private fun bloodPressureLocationLabel(location: Int): String? = when (location) {
        1 -> "Left wrist"
        2 -> "Right wrist"
        3 -> "Left upper arm"
        4 -> "Right upper arm"
        else -> null
    }

    private fun specimenSourceLabel(source: Int): String? = when (source) {
        1 -> "Interstitial fluid"
        2 -> "Capillary blood"
        3 -> "Plasma"
        4 -> "Serum"
        5 -> "Tears"
        6 -> "Whole blood"
        else -> null
    }

    private fun mealTypeLabel(mealType: Int): String? = when (mealType) {
        1 -> "Breakfast"
        2 -> "Lunch"
        3 -> "Dinner"
        4 -> "Snack"
        else -> null
    }

    private fun relationToMealLabel(relation: Int): String? = when (relation) {
        1 -> "General"
        2 -> "Fasting"
        3 -> "Before meal"
        4 -> "After meal"
        else -> null
    }

    private fun bodyTemperatureLocationLabel(location: Int): String? = when (location) {
        1 -> "Armpit"
        2 -> "Finger"
        3 -> "Forehead"
        4 -> "Mouth"
        5 -> "Rectum"
        6 -> "Temporal artery"
        7 -> "Toe"
        8 -> "Ear"
        9 -> "Wrist"
        10 -> "Vagina"
        else -> null
    }

    private fun skinTemperatureLocationLabel(location: Int): String? = when (location) {
        1 -> "Finger"
        2 -> "Toe"
        3 -> "Wrist"
        else -> null
    }

    private fun menstruationFlowLabel(flow: Int): String = when (flow) {
        1 -> "Light"
        2 -> "Medium"
        3 -> "Heavy"
        else -> "Unknown flow"
    }

    private fun ovulationResultLabel(result: Int): String = when (result) {
        1 -> "Positive"
        2 -> "High"
        3 -> "Negative"
        else -> "Inconclusive"
    }

    private fun cervicalMucusAppearanceLabel(appearance: Int): String? = when (appearance) {
        1 -> "Dry"
        2 -> "Sticky"
        3 -> "Creamy"
        4 -> "Watery"
        5 -> "Egg white"
        6 -> "Unusual"
        else -> null
    }

    private fun cervicalMucusSensationLabel(sensation: Int): String? = when (sensation) {
        1 -> "Light"
        2 -> "Medium"
        3 -> "Heavy"
        else -> null
    }

    private fun sexualActivityLabel(protectionUsed: Int): String = when (protectionUsed) {
        1 -> "Protected"
        2 -> "Unprotected"
        else -> "Protection unknown"
    }

    private fun exerciseTypeLabel(exerciseType: Int): String = when (exerciseType) {
        2 -> "Badminton"
        4 -> "Baseball"
        5 -> "Basketball"
        8 -> "Biking"
        9 -> "Stationary biking"
        10 -> "Boot camp"
        11 -> "Boxing"
        13 -> "Calisthenics"
        14 -> "Cricket"
        16 -> "Dancing"
        25 -> "Elliptical"
        26 -> "Exercise class"
        27 -> "Fencing"
        28 -> "American football"
        29 -> "Australian football"
        31 -> "Frisbee disc"
        32 -> "Golf"
        33 -> "Guided breathing"
        34 -> "Gymnastics"
        35 -> "Handball"
        36 -> "HIIT"
        37 -> "Hiking"
        38 -> "Ice hockey"
        39 -> "Ice skating"
        44 -> "Martial arts"
        46 -> "Paddling"
        47 -> "Paragliding"
        48 -> "Pilates"
        50 -> "Racquetball"
        51 -> "Rock climbing"
        52 -> "Roller hockey"
        53 -> "Rowing"
        54 -> "Rowing machine"
        55 -> "Rugby"
        56 -> "Running"
        57 -> "Treadmill running"
        58 -> "Sailing"
        59 -> "Scuba diving"
        60 -> "Skating"
        61 -> "Skiing"
        62 -> "Snowboarding"
        63 -> "Snowshoeing"
        64 -> "Soccer"
        65 -> "Softball"
        66 -> "Squash"
        68 -> "Stair climbing"
        69 -> "Stair climbing machine"
        70 -> "Strength training"
        71 -> "Stretching"
        72 -> "Surfing"
        73 -> "Open-water swimming"
        74 -> "Pool swimming"
        75 -> "Table tennis"
        76 -> "Tennis"
        78 -> "Volleyball"
        79 -> "Walking"
        80 -> "Water polo"
        81 -> "Weightlifting"
        82 -> "Wheelchair"
        83 -> "Yoga"
        else -> "Workout"
    }
}
