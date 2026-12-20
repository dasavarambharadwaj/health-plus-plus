package io.github.dasavarambharadwaj.healthplusplus.healthdata.client

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ActivityIntensityRecord
import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.BoneMassRecord
import androidx.health.connect.client.records.CervicalMucusRecord
import androidx.health.connect.client.records.CyclingPedalingCadenceRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.IntermenstrualBleedingRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.MindfulnessSessionRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.OvulationTestRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.PlannedExerciseSessionRecord
import androidx.health.connect.client.records.PowerRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SexualActivityRecord
import androidx.health.connect.client.records.SkinTemperatureRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsCadenceRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.WheelchairPushesRecord
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

/**
 * Read-only Health Connect permission & capability gateway exposed outside `:core:healthdata`.
 * Keeps `HealthConnectClient` strictly internal (`INV-2`, `AD-2`) and exposes zero write APIs.
 */
interface HealthPermissionGateway {
    fun checkAvailability(): HealthConnectAvailability

    suspend fun probeFeatures(): Map<HealthFeatureFlag, Boolean>

    suspend fun getGrantedPermissions(): HealthDataResult<Set<String>>

    suspend fun loadPermissionEntries(): HealthDataResult<List<PermissionEntry>>

    fun createPermissionRequestContract(): ActivityResultContract<Set<String>, Set<String>>

    fun createHealthConnectSettingsIntent(): Intent
}

fun createHealthPermissionGateway(
    context: Context,
    dispatchers: DispatcherProvider,
    guard: HealthConnectGuard = HealthConnectGuard(),
): HealthPermissionGateway = DefaultHealthConnectPermissionGateway(
    context = context.applicationContext,
    dispatchers = dispatchers,
    guard = guard,
)

internal class DefaultHealthConnectPermissionGateway(
    private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val guard: HealthConnectGuard,
) : HealthPermissionGateway {

    override fun checkAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context, HEALTH_CONNECT_PROVIDER_PACKAGE)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED
            else -> HealthConnectAvailability.SDK_UNAVAILABLE
        }
    }

    override suspend fun probeFeatures(): Map<HealthFeatureFlag, Boolean> =
        withContext(dispatchers.io) {
            if (checkAvailability() != HealthConnectAvailability.AVAILABLE) {
                return@withContext HealthFeatureFlag.entries.associateWith { false }
            }
            val result = guard.execute(GuardOperation.PROBE_FEATURES) {
                val client = HealthConnectClient.getOrCreate(context)
                buildMap {
                    for (flag in HealthFeatureFlag.entries) {
                        val sdkConstant = flag.toSdkFeatureConstant()
                        val available = try {
                            client.features.getFeatureStatus(sdkConstant) ==
                                HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (t: Throwable) {
                            if (guard.isRateLimitError(t)) {
                                throw t
                            }
                            false
                        }
                        put(flag, available)
                    }
                }
            }
            when (result) {
                is HealthDataResult.Success -> result.value
                is HealthDataResult.Failure -> HealthFeatureFlag.entries.associateWith { false }
            }
        }

    override suspend fun getGrantedPermissions(): HealthDataResult<Set<String>> =
        withContext(dispatchers.io) {
            when (checkAvailability()) {
                HealthConnectAvailability.SDK_UNAVAILABLE ->
                    return@withContext HealthDataResult.Failure(HealthDataError.SdkUnavailable)
                HealthConnectAvailability.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    return@withContext HealthDataResult.Failure(HealthDataError.UpdateRequired)
                HealthConnectAvailability.AVAILABLE -> Unit
            }
            guard.execute(GuardOperation.GET_GRANTED_PERMISSIONS) {
                val client = HealthConnectClient.getOrCreate(context)
                client.permissionController.getGrantedPermissions()
            }
        }

    override suspend fun loadPermissionEntries(): HealthDataResult<List<PermissionEntry>> =
        withContext(dispatchers.io) {
            val availability = checkAvailability()
            if (availability == HealthConnectAvailability.SDK_UNAVAILABLE) {
                return@withContext HealthDataResult.Failure(HealthDataError.SdkUnavailable)
            }
            if (availability == HealthConnectAvailability.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
                return@withContext HealthDataResult.Failure(HealthDataError.UpdateRequired)
            }
            val features = probeFeatures()
            when (val grantedResult = getGrantedPermissions()) {
                is HealthDataResult.Failure -> grantedResult
                is HealthDataResult.Success -> HealthDataResult.Success(
                    HealthPermissionCatalog.resolveAllStates(
                        grantedPermissions = grantedResult.value,
                        featureAvailability = features,
                    ),
                )
            }
        }

    override fun createPermissionRequestContract(): ActivityResultContract<Set<String>, Set<String>> =
        PermissionController.createRequestPermissionResultContract()

    override fun createHealthConnectSettingsIntent(): Intent =
        Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    private fun HealthFeatureFlag.toSdkFeatureConstant(): Int = when (this) {
        HealthFeatureFlag.READ_HEALTH_DATA_IN_BACKGROUND ->
            HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND
        HealthFeatureFlag.READ_HEALTH_DATA_HISTORY ->
            HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY
        HealthFeatureFlag.SKIN_TEMPERATURE ->
            HealthConnectFeatures.FEATURE_SKIN_TEMPERATURE
        HealthFeatureFlag.PLANNED_EXERCISE ->
            HealthConnectFeatures.FEATURE_PLANNED_EXERCISE
        HealthFeatureFlag.MINDFULNESS_SESSION ->
            HealthConnectFeatures.FEATURE_MINDFULNESS_SESSION
        HealthFeatureFlag.ACTIVITY_INTENSITY ->
            HealthConnectFeatures.FEATURE_ACTIVITY_INTENSITY
    }

    internal companion object {
        const val HEALTH_CONNECT_PROVIDER_PACKAGE = "com.google.android.apps.healthdata"

        /**
         * Compile-time check bridging all 42 concrete record classes and 3 special read permissions
         * through the official `HealthPermission` API (zero write permissions).
         */
        fun sdkReadPermissionSet(): Set<String> = linkedSetOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(StepsCadenceRecord::class),
            HealthPermission.getReadPermission(DistanceRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(ElevationGainedRecord::class),
            HealthPermission.getReadPermission(FloorsClimbedRecord::class),
            HealthPermission.getReadPermission(SpeedRecord::class),
            HealthPermission.getReadPermission(PowerRecord::class),
            HealthPermission.getReadPermission(CyclingPedalingCadenceRecord::class),
            HealthPermission.getReadPermission(WheelchairPushesRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            HealthPermission.getReadPermission(PlannedExerciseSessionRecord::class),
            HealthPermission.getReadPermission(ActivityIntensityRecord::class),
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(RestingHeartRateRecord::class),
            HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
            HealthPermission.getReadPermission(Vo2MaxRecord::class),
            HealthPermission.getReadPermission(RespiratoryRateRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            HealthPermission.getReadPermission(MindfulnessSessionRecord::class),
            HealthPermission.getReadPermission(WeightRecord::class),
            HealthPermission.getReadPermission(HeightRecord::class),
            HealthPermission.getReadPermission(BodyFatRecord::class),
            HealthPermission.getReadPermission(LeanBodyMassRecord::class),
            HealthPermission.getReadPermission(BoneMassRecord::class),
            HealthPermission.getReadPermission(BodyWaterMassRecord::class),
            HealthPermission.getReadPermission(BasalMetabolicRateRecord::class),
            HealthPermission.getReadPermission(BloodPressureRecord::class),
            HealthPermission.getReadPermission(OxygenSaturationRecord::class),
            HealthPermission.getReadPermission(BloodGlucoseRecord::class),
            HealthPermission.getReadPermission(BodyTemperatureRecord::class),
            HealthPermission.getReadPermission(SkinTemperatureRecord::class),
            HealthPermission.getReadPermission(HydrationRecord::class),
            HealthPermission.getReadPermission(NutritionRecord::class),
            HealthPermission.getReadPermission(MenstruationPeriodRecord::class),
            HealthPermission.getReadPermission(MenstruationFlowRecord::class),
            HealthPermission.getReadPermission(BasalBodyTemperatureRecord::class),
            HealthPermission.getReadPermission(OvulationTestRecord::class),
            HealthPermission.getReadPermission(CervicalMucusRecord::class),
            HealthPermission.getReadPermission(IntermenstrualBleedingRecord::class),
            HealthPermission.getReadPermission(SexualActivityRecord::class),
            HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND,
            HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY,
            HealthPermission.PERMISSION_READ_EXERCISE_ROUTES,
        )
    }
}
