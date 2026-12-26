package io.github.dasavarambharadwaj.healthplusplus.features.you

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.insights.observeLocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.insights.saveLocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoutineTarget
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeMode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemePreference
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeSeed
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BiologicalSex
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.ZoneId

data class YouUiState(
    val themePreference: StoredThemePreference = StoredThemePreference(),
    val profile: LocalUserProfile = LocalUserProfile(),
    val grantedCount: Int = 0,
    val totalCatalogCount: Int = RecordTypeCode.entries.size,
    val unlockedRuleCount: Int = LocalUserProfile().unlockedRuleCount(),
    val totalRuleCount: Int = LocalUserProfile.TOTAL_RULES,
    val connectedSources: List<String> = emptyList(),
    val stepsTarget: Int = 7000,
    val bedtimeHour: Int = 23,
    val strengthDaysTarget: Int = 2,
    val exportStatusMessage: String? = null,
)

/**
 * State holder for the interactive **`V2` You Hub** (`E10`): provenance chips, live permission &
 * `E02` rule-unlock rings, dynamic/seed/AMOLED theme controls, optional local profile, routine
 * targets wired into `Today's Track`, and offline JSON/CSV cache export (`INV-1`).
 */
class YouViewModel(
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val appStateRepository: AppStateRepository,
    private val dispatchers: DispatcherProvider,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val sources = MutableStateFlow<List<String>>(emptyList())
    private val exportStatus = MutableStateFlow<String?>(null)
    private val pendingTheme = MutableStateFlow<StoredThemePreference?>(null)
    private val pendingProfile = MutableStateFlow<LocalUserProfile?>(null)

    private val targetsFlow = appStateRepository.observeRoutineTargets()

    val uiState: StateFlow<YouUiState> = combine(
        combine(appStateRepository.observeThemePreference(), pendingTheme) { persisted, pending ->
            pending ?: persisted
        },
        combine(appStateRepository.observeLocalUserProfile(), pendingProfile) { persisted, pending ->
            pending ?: persisted
        },
        permissionStateRepository.observeSnapshots(),
        targetsFlow,
        combine(sources, exportStatus) { s, m -> s to m },
    ) { theme, profile, snapshots, targets, (srcList, status) ->
        val granted = snapshots.count { it.state == HealthPermissionState.GRANTED }
        val steps = targets.firstOrNull { it.targetId == TARGET_ID_STEPS }?.targetValue?.toInt() ?: 7000
        val bedMin = targets.firstOrNull { it.targetId == TARGET_ID_BEDTIME }?.scheduledMinuteOfDay ?: (23 * 60)
        val strength = targets.firstOrNull { it.targetId == TARGET_ID_STRENGTH }?.targetValue?.toInt() ?: 2
        YouUiState(
            themePreference = theme,
            profile = profile,
            grantedCount = granted,
            totalCatalogCount = RecordTypeCode.entries.size,
            unlockedRuleCount = profile.unlockedRuleCount(),
            totalRuleCount = LocalUserProfile.TOTAL_RULES,
            connectedSources = srcList,
            stepsTarget = steps,
            bedtimeHour = (bedMin / 60).coerceIn(0, 23),
            strengthDaysTarget = strength.coerceIn(1, 7),
            exportStatusMessage = status,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = YouUiState(),
    )

    init {
        viewModelScope.launch {
            val loaded = withContext(dispatchers.io) {
                runCatching {
                    healthCacheRepository.getProvenanceSummaries()
                        .map { it.dataOriginPackage }
                        .filter(String::isNotBlank)
                        .distinct()
                        .sorted()
                }.getOrDefault(emptyList())
            }
            sources.value = loaded
        }
    }

    fun setThemeSeed(seed: StoredThemeSeed) {
        updateTheme { it.copy(seed = seed, useDynamicColor = false) }
    }

    fun setDynamicColor(enabled: Boolean) {
        updateTheme { it.copy(useDynamicColor = enabled) }
    }

    fun setThemeMode(mode: StoredThemeMode) {
        updateTheme { it.copy(mode = mode) }
    }

    private fun updateTheme(transform: (StoredThemePreference) -> StoredThemePreference) {
        val base = pendingTheme.value ?: uiState.value.themePreference
        val next = transform(base)
        pendingTheme.value = next
        viewModelScope.launch {
            appStateRepository.setThemePreference(next, clockEpochMs())
            if (pendingTheme.value == next) pendingTheme.value = null
        }
    }

    fun adjustAge(delta: Int) {
        val current = uiState.value.profile.ageYears ?: 30
        val next = (current + delta).coerceIn(13, 100)
        saveProfile { it.copy(ageYears = next) }
    }

    fun setBiologicalSex(sex: BiologicalSex?) {
        saveProfile { it.copy(biologicalSex = sex) }
    }

    fun setDiabetesContext(enabled: Boolean) {
        saveProfile { it.copy(diabetesContext = enabled) }
    }

    fun setShowRoughEstimates(enabled: Boolean) {
        saveProfile { it.copy(showRoughEstimates = enabled) }
    }

    fun adjustWaistCm(delta: Double) {
        val current = uiState.value.profile.waistCircumferenceCm ?: 85.0
        val next = (current + delta).coerceIn(40.0, 200.0)
        saveProfile { it.copy(waistCircumferenceCm = next) }
    }

    fun adjustHuntActivityIndex(delta: Double) {
        val current = uiState.value.profile.huntActivityIndex ?: 10.0
        val next = (current + delta).coerceIn(0.0, 45.0)
        saveProfile { it.copy(huntActivityIndex = next) }
    }

    fun saveProfile(transform: (LocalUserProfile) -> LocalUserProfile) {
        val base = pendingProfile.value ?: uiState.value.profile
        val next = transform(base)
        pendingProfile.value = next
        viewModelScope.launch {
            appStateRepository.saveLocalUserProfile(next, clockEpochMs())
            if (pendingProfile.value == next) pendingProfile.value = null
        }
    }

    fun adjustStepsTarget(delta: Int) {
        val next = (uiState.value.stepsTarget + delta).coerceIn(2000, 25_000)
        viewModelScope.launch {
            appStateRepository.upsertRoutineTarget(
                RoutineTarget(
                    targetId = TARGET_ID_STEPS,
                    metricKey = TodayMetricCatalog.KEY_STEPS,
                    label = "Daily steps target",
                    targetValue = next.toDouble(),
                    unit = "steps",
                    enabled = true,
                ),
                clockEpochMs(),
            )
        }
    }

    fun adjustBedtimeHour(delta: Int) {
        val next = ((uiState.value.bedtimeHour + delta) % 24 + 24) % 24
        viewModelScope.launch {
            appStateRepository.upsertRoutineTarget(
                RoutineTarget(
                    targetId = TARGET_ID_BEDTIME,
                    metricKey = TodayMetricCatalog.KEY_SLEEP,
                    label = "Target bedtime",
                    targetValue = 1.0,
                    unit = "routine",
                    enabled = true,
                    scheduledMinuteOfDay = next * 60,
                ),
                clockEpochMs(),
            )
        }
    }

    fun setExportStatus(message: String?) {
        exportStatus.value = message
    }

    suspend fun buildExportJson(): String = withContext(dispatchers.io) {
        val perms = runCatching {
            permissionStateRepository.getSnapshots().associate { it.permissionName to it.state }
        }.getOrDefault(emptyMap())
        val allRows = RecordTypeCode.entries
            .filter { perms[it.permissionName] == HealthPermissionState.GRANTED }
            .flatMap { type ->
                runCatching { healthCacheRepository.getRecentRecords(type, 500) }.getOrDefault(emptyList())
            }
            .sortedByDescending { it.startTimeEpochMs }
        val state = uiState.value
        val json = Json { prettyPrint = true }
        val obj = buildJsonObject {
            put("exportedAtIso", Instant.ofEpochMilli(clockEpochMs()).toString())
            put("networkUsed", false)
            put("grantedPermissions", state.grantedCount)
            put("unlockedRules", state.unlockedRuleCount)
            put("stepsTarget", state.stepsTarget)
            put("bedtimeHour", state.bedtimeHour)
            put("recordCount", allRows.size)
            put("records", buildJsonArray {
                allRows.forEach { row ->
                    add(buildJsonObject {
                        put("recordId", row.recordId)
                        put("typeCode", row.typeCode)
                        put("origin", row.dataOriginPackage)
                        put("startEpochMs", row.startTimeEpochMs)
                        put("endEpochMs", row.endTimeEpochMs)
                        put("payloadJson", row.payloadJson)
                    })
                }
            })
        }
        json.encodeToString(obj)
    }

    suspend fun buildExportCsv(): String = withContext(dispatchers.io) {
        val perms = runCatching {
            permissionStateRepository.getSnapshots().associate { it.permissionName to it.state }
        }.getOrDefault(emptyMap())
        val allRows = RecordTypeCode.entries
            .filter { perms[it.permissionName] == HealthPermissionState.GRANTED }
            .flatMap { type ->
                runCatching { healthCacheRepository.getRecentRecords(type, 500) }.getOrDefault(emptyList())
            }
            .sortedByDescending { it.startTimeEpochMs }
        fun esc(s: String): String = "\"${s.replace("\"", "\"\"")}\""
        buildString {
            appendLine("recordId,typeCode,origin,localDate,startEpochMs,endEpochMs,payloadJson")
            allRows.forEach { row ->
                val date = Instant.ofEpochMilli(row.startTimeEpochMs).atZone(zoneId).toLocalDate()
                appendLine("${esc(row.recordId)},${row.typeCode},${esc(row.dataOriginPackage)},$date,${row.startTimeEpochMs},${row.endTimeEpochMs},${esc(row.payloadJson)}")
            }
        }
    }

    companion object {
        const val TARGET_ID_STEPS = "routine_steps_goal"
        const val TARGET_ID_BEDTIME = "routine_bedtime"
        const val TARGET_ID_STRENGTH = "routine_strength_days"

        fun factory(
            healthCacheRepository: HealthCacheRepository,
            permissionStateRepository: PermissionStateRepository,
            appStateRepository: AppStateRepository,
            dispatchers: DispatcherProvider,
            clockEpochMs: () -> Long = System::currentTimeMillis,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                YouViewModel(
                    healthCacheRepository = healthCacheRepository,
                    permissionStateRepository = permissionStateRepository,
                    appStateRepository = appStateRepository,
                    dispatchers = dispatchers,
                    clockEpochMs = clockEpochMs,
                    zoneId = zoneId,
                ) as T
        }
    }
}
