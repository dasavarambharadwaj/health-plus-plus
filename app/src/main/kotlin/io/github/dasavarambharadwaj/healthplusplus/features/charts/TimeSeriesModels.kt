package io.github.dasavarambharadwaj.healthplusplus.features.charts

import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import java.time.LocalDate

enum class TimeRangePreset(
    val shortLabel: String,
    val longLabel: String,
    val daySpan: Long,
) {
    DAY("D", "Day", 1),
    WEEK("W", "Week", 7),
    MONTH("M", "Month", 30),
    THREE_MONTHS("3M", "3 months", 90),
    YEAR("Y", "Year", 365),
}

enum class SeriesKind(
    val title: String,
    val shortTitle: String,
    val unit: String,
    val recordType: RecordTypeCode,
    val isAdditive: Boolean,
    val defaultRanges: List<TimeRangePreset> = listOf(
        TimeRangePreset.WEEK,
        TimeRangePreset.MONTH,
        TimeRangePreset.THREE_MONTHS,
        TimeRangePreset.YEAR,
    ),
    val decimals: Int = 0,
    val citationTitle: String = "",
    val citationInstitution: String = "",
    val citationUrl: String = "",
    val citationSummary: String = "",
) {
    RESPIRATORY_RATE(
        title = "Breathing rate",
        shortTitle = "Breathing rate (BR)",
        unit = "brpm",
        recordType = RecordTypeCode.RESPIRATORY_RATE,
        isAdditive = false,
        decimals = 0,
        citationTitle = "Respiratory Rate Personal Baseline",
        citationInstitution = "ATS / StatPearls",
        citationUrl = "https://www.ncbi.nlm.nih.gov/books/NBK537306/",
        citationSummary = "Healthy adult resting respiratory rate is typically 12–20 breaths/min. Compares daily average against your rolling personal range. Educational only; not diagnostic.",
    ),
    SPO2(
        title = "Blood oxygen",
        shortTitle = "Blood oxygen (SpO2)",
        unit = "%",
        recordType = RecordTypeCode.OXYGEN_SATURATION,
        isAdditive = false,
        decimals = 0,
        citationTitle = "Pulse Oximetry Reference Band",
        citationInstitution = "FDA / ATS",
        citationUrl = "https://www.fda.gov/medical-devices/safety-communications/pulse-oximeter-accuracy-and-limitations-fda-safety-communication",
        citationSummary = "Consumer wearables report peripheral oxygen saturation estimates that can vary with skin perfusion, fit, and movement. Not a medical diagnosis.",
    ),
    RESTING_HR(
        title = "Resting heart rate",
        shortTitle = "Resting heart rate (RHR)",
        unit = "bpm",
        recordType = RecordTypeCode.RESTING_HEART_RATE,
        isAdditive = false,
        decimals = 0,
        citationTitle = "Resting Heart Rate Baseline",
        citationInstitution = "AHA",
        citationUrl = "https://www.heart.org/en/healthy-living/fitness/fitness-basics/target-heart-rates",
        citationSummary = "Adult resting heart rate typically ranges 60–100 bpm (often lower in endurance-trained adults). Compared against your personal 30d rolling band.",
    ),
    HRV(
        title = "Heart rate variability",
        shortTitle = "Heart rate variability (HRV)",
        unit = "ms",
        recordType = RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD,
        isAdditive = false,
        decimals = 0,
        citationTitle = "RMSSD HRV Personal Range",
        citationInstitution = "Shaffer & Ginsberg (2017)",
        citationUrl = "https://doi.org/10.3389/fpubh.2017.00258",
        citationSummary = "Overnight RMSSD reflects short-term beat-to-beat variation relative to your own baseline — not an absolute population score.",
    ),
    SKIN_TEMP(
        title = "Skin temp variation",
        shortTitle = "Skin temperature variation",
        unit = "°C",
        recordType = RecordTypeCode.SKIN_TEMPERATURE,
        isAdditive = false,
        decimals = 1,
        citationTitle = "Skin Temperature Variation",
        citationInstitution = "Health Connect / Personal Baseline",
        citationUrl = "https://developer.android.com/health-and-fitness/guides/health-connect",
        citationSummary = "Wrist/finger skin temperature delta relative to your device's baseline. Distinct from core oral/tympanic body temperature.",
    ),
    STEPS(
        title = "Steps",
        shortTitle = "Steps",
        unit = "steps",
        recordType = RecordTypeCode.STEPS,
        isAdditive = true,
        decimals = 0,
        citationTitle = "Daily Step Count Dose-Response",
        citationInstitution = "Paluch et al., Lancet Public Health (2022)",
        citationUrl = "https://doi.org/10.1016/S2468-2667(21)00302-9",
        citationSummary = "Step counts show graded health benefits well below 10,000 steps/day. No single mandatory target is enforced.",
    ),
    DISTANCE(
        title = "Distance",
        shortTitle = "Distance",
        unit = "km",
        recordType = RecordTypeCode.DISTANCE,
        isAdditive = true,
        decimals = 2,
        citationTitle = "Daily Distance",
        citationInstitution = "Health Connect Cache",
        citationUrl = "https://developer.android.com/health-and-fitness/guides/health-connect",
        citationSummary = "Total recorded distance across walking, running, cycling, and other tracked movement.",
    ),
    ACTIVE_CALORIES(
        title = "Active burn",
        shortTitle = "Active calories",
        unit = "kcal",
        recordType = RecordTypeCode.ACTIVE_CALORIES_BURNED,
        isAdditive = true,
        decimals = 0,
        citationTitle = "Active Energy Expenditure",
        citationInstitution = "WHO / Compendium of Physical Activities",
        citationUrl = "https://pacompendium.com/",
        citationSummary = "Estimated active energy expended above resting metabolism from synced wearable sources.",
    ),
    TOTAL_CALORIES(
        title = "Total calories",
        shortTitle = "Total calories burned",
        unit = "kcal",
        recordType = RecordTypeCode.TOTAL_CALORIES_BURNED,
        isAdditive = true,
        decimals = 0,
        citationTitle = "Total Energy Expenditure",
        citationInstitution = "Health Connect Cache",
        citationUrl = "https://developer.android.com/health-and-fitness/guides/health-connect",
        citationSummary = "Combined resting and active daily energy expenditure estimate from connected apps.",
    ),
    FLOORS(
        title = "Floors climbed",
        shortTitle = "Floors",
        unit = "floors",
        recordType = RecordTypeCode.FLOORS_CLIMBED,
        isAdditive = true,
        decimals = 0,
        citationTitle = "Flights / Floors Climbed",
        citationInstitution = "Health Connect Cache",
        citationUrl = "https://developer.android.com/health-and-fitness/guides/health-connect",
        citationSummary = "Barometer-estimated vertical flights climbed.",
    ),
    ELEVATION(
        title = "Elevation gained",
        shortTitle = "Elevation",
        unit = "m",
        recordType = RecordTypeCode.ELEVATION_GAINED,
        isAdditive = true,
        decimals = 0,
        citationTitle = "Elevation Gain",
        citationInstitution = "Health Connect Cache",
        citationUrl = "https://developer.android.com/health-and-fitness/guides/health-connect",
        citationSummary = "Cumulative vertical elevation gain logged during movement.",
    ),
    VO2_MAX(
        title = "VO₂ max",
        shortTitle = "Cardio fitness (VO₂ max)",
        unit = "mL/kg/min",
        recordType = RecordTypeCode.VO2_MAX,
        isAdditive = false,
        decimals = 1,
        citationTitle = "Cardiorespiratory Fitness (VO₂ max)",
        citationInstitution = "AHA Scientific Statement (Ross et al.)",
        citationUrl = "https://doi.org/10.1161/CIR.0000000000000461",
        citationSummary = "Estimated maximal oxygen uptake. Values from consumer wearables are non-clinical estimates; no Fitness Age score is derived.",
    ),
    WEIGHT(
        title = "Weight",
        shortTitle = "Weight",
        unit = "kg",
        recordType = RecordTypeCode.WEIGHT,
        isAdditive = false,
        decimals = 1,
        citationTitle = "Body Weight Trend",
        citationInstitution = "CDC / WHO",
        citationUrl = "https://www.who.int/news-room/fact-sheets/detail/obesity-and-overweight",
        citationSummary = "Tracks body mass over time; multi-day averages reduce daily hydration fluctuations.",
    ),
    BODY_FAT(
        title = "Body fat",
        shortTitle = "Body fat %",
        unit = "%",
        recordType = RecordTypeCode.BODY_FAT,
        isAdditive = false,
        decimals = 1,
        citationTitle = "Body Fat Percentage",
        citationInstitution = "ACE / Consumer BIA Note",
        citationUrl = "https://www.acefitness.org/resources/everyone/blog/112/what-are-the-guidelines-for-percentage-of-body-fat-loss/",
        citationSummary = "Home BIA scales are affected by hydration and meal timing; trends matter more than single readings.",
    ),
    LEAN_MASS(
        title = "Lean body mass",
        shortTitle = "Lean mass",
        unit = "kg",
        recordType = RecordTypeCode.LEAN_BODY_MASS,
        isAdditive = false,
        decimals = 1,
        citationTitle = "Lean Body Mass",
        citationInstitution = "Health Connect Cache",
        citationUrl = "https://developer.android.com/health-and-fitness/guides/health-connect",
        citationSummary = "Estimated non-fat body mass from smart scales or clinical uploads.",
    ),
    BONE_MASS(
        title = "Bone mass",
        shortTitle = "Bone mass",
        unit = "kg",
        recordType = RecordTypeCode.BONE_MASS,
        isAdditive = false,
        decimals = 2,
        citationTitle = "Bone Mass",
        citationInstitution = "Health Connect Cache",
        citationUrl = "https://developer.android.com/health-and-fitness/guides/health-connect",
        citationSummary = "Estimated bone mineral mass reported by compatible body composition scales.",
    ),
    BODY_WATER(
        title = "Body water mass",
        shortTitle = "Body water",
        unit = "kg",
        recordType = RecordTypeCode.BODY_WATER_MASS,
        isAdditive = false,
        decimals = 1,
        citationTitle = "Body Water Mass",
        citationInstitution = "Health Connect Cache",
        citationUrl = "https://developer.android.com/health-and-fitness/guides/health-connect",
        citationSummary = "Total body water estimate; fluctuates naturally with hydration and sodium intake.",
    ),
    BMR(
        title = "Basal metabolic rate",
        shortTitle = "BMR",
        unit = "kcal/d",
        recordType = RecordTypeCode.BASAL_METABOLIC_RATE,
        isAdditive = false,
        decimals = 0,
        citationTitle = "Basal Metabolic Rate",
        citationInstitution = "Mifflin-St Jeor (1990)",
        citationUrl = "https://doi.org/10.1093/ajcn/51.2.241",
        citationSummary = "Estimated daily energy expended at complete rest from connected sources.",
    ),
    BODY_TEMP(
        title = "Body temperature",
        shortTitle = "Body temperature",
        unit = "°C",
        recordType = RecordTypeCode.BODY_TEMPERATURE,
        isAdditive = false,
        decimals = 1,
        citationTitle = "Core / Peripheral Body Temperature",
        citationInstitution = "CDC / StatPearls",
        citationUrl = "https://www.ncbi.nlm.nih.gov/books/NBK538324/",
        citationSummary = "Measurement-site-dependent temperature log (e.g., oral, tympanic, axillary). ≥38.0°C (100.4°F) is a common fever reference; non-diagnostic.",
    ),
    HYDRATION(
        title = "Hydration",
        shortTitle = "Water intake",
        unit = "L",
        recordType = RecordTypeCode.HYDRATION,
        isAdditive = true,
        decimals = 2,
        citationTitle = "Daily Fluid Intake",
        citationInstitution = "NASEM / Health Connect Cache",
        citationUrl = "https://www.nationalacademies.org/our-work/dietary-reference-intakes-for-water-potassium-sodium-chloride-and-sulfate",
        citationSummary = "Read-only total water/fluid logged across Health Connect apps.",
    ),
    MINDFULNESS(
        title = "Mindfulness",
        shortTitle = "Mindfulness",
        unit = "min",
        recordType = RecordTypeCode.MINDFULNESS_SESSION,
        isAdditive = true,
        decimals = 0,
        citationTitle = "Mindfulness Practice Duration",
        citationInstitution = "NCCIH",
        citationUrl = "https://www.nccih.nih.gov/health/meditation-and-mindfulness-what-you-need-to-know",
        citationSummary = "Cumulative recorded meditation, breathing, and mindfulness session minutes.",
    ),
    ;

    companion object {
        val vitalsHubKinds: List<SeriesKind> = listOf(
            RESPIRATORY_RATE,
            SPO2,
            RESTING_HR,
            HRV,
            SKIN_TEMP,
        )

        val activityKinds: List<SeriesKind> = listOf(
            STEPS,
            DISTANCE,
            ACTIVE_CALORIES,
            FLOORS,
            ELEVATION,
            TOTAL_CALORIES,
        )

        val bodyKinds: List<SeriesKind> = listOf(
            WEIGHT,
            BODY_FAT,
            LEAN_MASS,
            BONE_MASS,
            BODY_WATER,
            BMR,
        )

        fun fromName(name: String?): SeriesKind? = entries.firstOrNull { it.name == name }
    }
}

data class PersonalRange(
    val low: Double,
    val high: Double,
)

data class SeriesPoint(
    val epochMs: Long,
    val axisLabel: String,
    val fullDateLabel: String,
    val value: Double?,
    val isToday: Boolean = false,
    val inRange: Boolean = true,
)

data class SeriesBreakdownRow(
    val label: String,
    val valueText: String,
    val epochMs: Long,
)

data class MetricSeriesData(
    val kind: SeriesKind,
    val range: TimeRangePreset,
    val periodOffset: Int,
    val periodLabel: String,
    val heroValueText: String,
    val heroUnitText: String,
    val subtitle: String,
    val personalRange: PersonalRange?,
    val points: List<SeriesPoint>,
    val breakdownRows: List<SeriesBreakdownRow>,
    val hasPermission: Boolean = true,
    val canAdvanceNext: Boolean = false,
    val isLatestFallback: Boolean = false,
)

data class VitalSparkCardData(
    val kind: SeriesKind,
    val latestValueText: String,
    val latestUnitText: String,
    val latestDateLabel: String,
    val hasTodayValue: Boolean,
    val personalRange: PersonalRange?,
    val last7Points: List<SeriesPoint>,
    val hasPermission: Boolean,
)

data class HrSamplePoint(
    val epochMs: Long,
    val bpm: Int,
    val timeLabel: String,
    val zoneIndex: Int, // 0=Below/Light, 1=Moderate, 2=Vigorous, 3=Peak
)

data class HrRangeBar(
    val label: String,
    val fullLabel: String,
    val minBpm: Int?,
    val maxBpm: Int?,
    val avgBpm: Double?,
    val isToday: Boolean = false,
)

data class HrZoneBucket(
    val name: String,
    val zoneIndex: Int,
    val minutes: Int,
    val percent: Int,
    val rangeBpmText: String,
)

data class HeartRatePeriodData(
    val range: TimeRangePreset,
    val periodOffset: Int,
    val periodLabel: String,
    val minBpm: Int?,
    val maxBpm: Int?,
    val avgBpm: Double?,
    val hrMaxUsedBpm: Int,
    val hrMaxSourceLabel: String,
    val daySamples: List<HrSamplePoint>,
    val rangeBars: List<HrRangeBar>,
    val zoneBuckets: List<HrZoneBucket>,
    val sleepWindowStartMs: Long?,
    val sleepWindowEndMs: Long?,
    val canAdvanceNext: Boolean,
    val hasPermission: Boolean,
    val isLatestFallback: Boolean,
)

data class SleepStageBlock(
    val stageCode: Int, // 1/7=Awake, 4=Light, 5=Deep, 6=REM, 2=Asleep
    val startMs: Long,
    val endMs: Long,
)

data class SleepNightData(
    val date: LocalDate,
    val periodLabel: String,
    val startMs: Long,
    val endMs: Long,
    val inBedMinutes: Int,
    val asleepMinutes: Int,
    val efficiencyPct: Int,
    val awakeMinutes: Int,
    val remMinutes: Int,
    val lightMinutes: Int,
    val deepMinutes: Int,
    val blocks: List<SleepStageBlock>,
    val hasStageDetails: Boolean,
    val isLatestFallback: Boolean,
    val avg30DayMinutes: Int?,
    val avg30DayEfficiencyPct: Int?,
    val weeklyBars: List<SeriesPoint>,
    val hasPermission: Boolean,
    val canAdvanceNext: Boolean,
)

data class ExerciseDayPill(
    val date: LocalDate,
    val letter: String,
    val hasExercise: Boolean,
    val isToday: Boolean,
)

data class ExerciseSessionCardData(
    val recordId: String,
    val title: String,
    val groupLabel: String, // Today, Yesterday, Thu, 24 Dec
    val timeLabel: String,
    val durationMinutes: Int,
    val durationLabel: String,
    val distanceKm: Double?,
    val caloriesKcal: Int?,
    val srpeAu: Int?,
    val avgHrBpm: Int?,
    val hasRoute: Boolean,
    val sourcePackage: String,
)

data class ExercisePeriodData(
    val range: TimeRangePreset, // WEEK or MONTH
    val periodOffset: Int,
    val periodLabel: String,
    val exerciseDaysCount: Int,
    val totalDaysInPeriod: Int,
    val totalSessionsCount: Int,
    val totalDurationMinutes: Int,
    val totalDistanceKm: Double,
    val totalCaloriesKcal: Int,
    val dayPills: List<ExerciseDayPill>,
    val sessions: List<ExerciseSessionCardData>,
    val hasPermission: Boolean,
    val canAdvanceNext: Boolean,
)

data class BloodPressurePoint(
    val epochMs: Long,
    val axisLabel: String,
    val dateLabel: String,
    val systolic: Double,
    val diastolic: Double,
)

data class GlucosePoint(
    val epochMs: Long,
    val timeLabel: String,
    val mgDl: Double,
)
