package io.github.dasavarambharadwaj.healthplusplus.healthdata.repository

import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.InsightOutputDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.InsightOutputEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.PinnedSlotDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.PinnedSlotEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.RoutineTargetDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.RoutineTargetEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.UserSettingDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.UserSettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class PinnedSlot(
    val slotIndex: Int,
    val metricKey: String,
    val pageIndex: Int,
)

data class RoutineTarget(
    val targetId: String,
    val metricKey: String,
    val label: String,
    val targetValue: Double,
    val unit: String,
    val enabled: Boolean,
)

data class StoredInsightOutput(
    val outputKey: String,
    val ruleId: String,
    val periodDate: String,
    val serializedPayload: String,
    val citationIds: List<String>,
    val computedEpochMs: Long,
)

/**
 * Repository for app-owned data persisted in `app_state.db` (`E01-REQ-06b`, `E01-REQ-16`),
 * kept strictly separate from rebuildable `health_cache.db`.
 */
interface AppStateRepository {
    fun observeSetting(key: String): Flow<String?>

    suspend fun getSetting(key: String): String?

    suspend fun setSetting(key: String, value: String, updatedEpochMs: Long)

    fun observeHasCompletedOnboarding(): Flow<Boolean>

    suspend fun hasCompletedOnboarding(): Boolean

    suspend fun setOnboardingCompleted(completed: Boolean, updatedEpochMs: Long)

    fun observePinnedSlots(): Flow<List<PinnedSlot>>

    suspend fun replacePinnedSlots(slots: List<PinnedSlot>, updatedEpochMs: Long)

    fun observeRoutineTargets(): Flow<List<RoutineTarget>>

    suspend fun upsertRoutineTarget(target: RoutineTarget, updatedEpochMs: Long)

    fun observeInsightOutputs(ruleId: String): Flow<List<StoredInsightOutput>>

    suspend fun saveInsightOutput(output: StoredInsightOutput)

    companion object {
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}

class RoomAppStateRepository(
    private val userSettingDao: UserSettingDao,
    private val pinnedSlotDao: PinnedSlotDao,
    private val routineTargetDao: RoutineTargetDao,
    private val insightOutputDao: InsightOutputDao,
    private val dispatchers: DispatcherProvider,
) : AppStateRepository {

    override fun observeSetting(key: String): Flow<String?> =
        userSettingDao.observeByKey(key).map { it?.settingValue }

    override suspend fun getSetting(key: String): String? = withContext(dispatchers.io) {
        userSettingDao.findByKey(key)?.settingValue
    }

    override suspend fun setSetting(key: String, value: String, updatedEpochMs: Long) =
        withContext(dispatchers.io) {
            userSettingDao.replace(
                UserSettingEntity(
                    settingKey = key,
                    settingValue = value,
                    updatedEpochMs = updatedEpochMs,
                ),
            )
        }

    override fun observeHasCompletedOnboarding(): Flow<Boolean> =
        observeSetting(AppStateRepository.KEY_ONBOARDING_COMPLETED).map { it == "true" }

    override suspend fun hasCompletedOnboarding(): Boolean =
        getSetting(AppStateRepository.KEY_ONBOARDING_COMPLETED) == "true"

    override suspend fun setOnboardingCompleted(completed: Boolean, updatedEpochMs: Long) =
        setSetting(
            key = AppStateRepository.KEY_ONBOARDING_COMPLETED,
            value = completed.toString(),
            updatedEpochMs = updatedEpochMs,
        )

    override fun observePinnedSlots(): Flow<List<PinnedSlot>> =
        pinnedSlotDao.observeAll().map { rows ->
            rows.map { PinnedSlot(it.slotIndex, it.metricKey, it.pageIndex) }
        }

    override suspend fun replacePinnedSlots(slots: List<PinnedSlot>, updatedEpochMs: Long) =
        withContext(dispatchers.io) {
            pinnedSlotDao.replaceAll(
                slots.map {
                    PinnedSlotEntity(
                        slotIndex = it.slotIndex,
                        metricKey = it.metricKey,
                        pageIndex = it.pageIndex,
                        updatedEpochMs = updatedEpochMs,
                    )
                },
            )
        }

    override fun observeRoutineTargets(): Flow<List<RoutineTarget>> =
        routineTargetDao.observeEnabled().map { rows ->
            rows.map {
                RoutineTarget(
                    targetId = it.targetId,
                    metricKey = it.metricKey,
                    label = it.label,
                    targetValue = it.targetValue,
                    unit = it.unit,
                    enabled = it.enabled != 0,
                )
            }
        }

    override suspend fun upsertRoutineTarget(target: RoutineTarget, updatedEpochMs: Long) =
        withContext(dispatchers.io) {
            routineTargetDao.replace(
                RoutineTargetEntity(
                    targetId = target.targetId,
                    metricKey = target.metricKey,
                    label = target.label,
                    targetValue = target.targetValue,
                    unit = target.unit,
                    enabled = if (target.enabled) 1 else 0,
                    updatedEpochMs = updatedEpochMs,
                ),
            )
        }

    override fun observeInsightOutputs(ruleId: String): Flow<List<StoredInsightOutput>> =
        insightOutputDao.observeByRule(ruleId).map { rows ->
            rows.map {
                StoredInsightOutput(
                    outputKey = it.outputKey,
                    ruleId = it.ruleId,
                    periodDate = it.periodDate,
                    serializedPayload = it.serializedPayload,
                    citationIds = it.citationIdsCsv
                        .split(',')
                        .map(String::trim)
                        .filter(String::isNotEmpty),
                    computedEpochMs = it.computedEpochMs,
                )
            }
        }

    override suspend fun saveInsightOutput(output: StoredInsightOutput) =
        withContext(dispatchers.io) {
            insightOutputDao.replace(
                InsightOutputEntity(
                    outputKey = output.outputKey,
                    ruleId = output.ruleId,
                    periodDate = output.periodDate,
                    serializedPayload = output.serializedPayload,
                    citationIdsCsv = output.citationIds.joinToString(","),
                    computedEpochMs = output.computedEpochMs,
                ),
            )
        }
}
