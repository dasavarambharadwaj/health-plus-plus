package io.github.dasavarambharadwaj.healthplusplus.healthdata.repository

import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardPersistedState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardStateStore
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncLastOutcome
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncStateStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/**
 * Persists guard counters, backoff state, per-area granted-type snapshots, sweep timestamps, and
 * privacy-safe last sync outcomes inside `app_state.db` (`user_settings`) without bumping either
 * Room schema beyond v1 (`AD-3`, `E01-REQ-11b`, `E01-REQ-13b`, `E01-REQ-14`).
 */
class AppStateSyncStore(
    private val appStateRepository: AppStateRepository,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) : GuardStateStore, SyncStateStore {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    override suspend fun load(): GuardPersistedState? {
        val raw = appStateRepository.getSetting(KEY_SYNC_GUARD_STATE) ?: return null
        return try {
            json.decodeFromString(GuardPersistedState.serializer(), raw)
        } catch (_: Throwable) {
            null
        }
    }

    override suspend fun save(state: GuardPersistedState) {
        val encoded = json.encodeToString(GuardPersistedState.serializer(), state)
        appStateRepository.setSetting(
            key = KEY_SYNC_GUARD_STATE,
            value = encoded,
            updatedEpochMs = clockEpochMs(),
        )
    }

    override suspend fun getTokenTypes(permissionArea: String): Set<RecordTypeCode>? {
        val raw = appStateRepository.getSetting(tokenTypesKey(permissionArea)) ?: return null
        if (raw.isBlank()) return emptySet()
        return raw.split(',')
            .mapNotNull { token -> token.trim().toIntOrNull()?.let(RecordTypeCode::fromCode) }
            .toSet()
    }

    override suspend fun setTokenTypes(
        permissionArea: String,
        types: Set<RecordTypeCode>,
        updatedEpochMs: Long,
    ) {
        val serialized = types
            .map(RecordTypeCode::code)
            .sorted()
            .joinToString(",")
        appStateRepository.setSetting(
            key = tokenTypesKey(permissionArea),
            value = serialized,
            updatedEpochMs = updatedEpochMs,
        )
    }

    override suspend fun getLastSweepEpochMs(): Long? =
        appStateRepository.getSetting(KEY_UNLOGGED_IMPORT_SWEEP_LAST_EPOCH_MS)?.toLongOrNull()

    override suspend fun setLastSweepEpochMs(epochMs: Long) {
        appStateRepository.setSetting(
            key = KEY_UNLOGGED_IMPORT_SWEEP_LAST_EPOCH_MS,
            value = epochMs.toString(),
            updatedEpochMs = epochMs,
        )
    }

    override suspend fun getLastOutcome(): SyncLastOutcome? {
        val raw = appStateRepository.getSetting(KEY_SYNC_LAST_OUTCOME) ?: return null
        return decodeOutcome(raw)
    }

    override suspend fun setLastOutcome(outcome: SyncLastOutcome, updatedEpochMs: Long) {
        val encoded = json.encodeToString(SyncLastOutcome.serializer(), outcome)
        appStateRepository.setSetting(
            key = KEY_SYNC_LAST_OUTCOME,
            value = encoded,
            updatedEpochMs = updatedEpochMs,
        )
    }

    override fun observeLastOutcome(): Flow<SyncLastOutcome?> =
        appStateRepository.observeSetting(KEY_SYNC_LAST_OUTCOME).map { raw ->
            raw?.let(::decodeOutcome)
        }

    private fun decodeOutcome(raw: String): SyncLastOutcome? = try {
        json.decodeFromString(SyncLastOutcome.serializer(), raw)
    } catch (_: Throwable) {
        null
    }

    companion object {
        const val KEY_SYNC_GUARD_STATE = "sync_guard_state"
        const val KEY_TOKEN_TYPES_PREFIX = "sync_token_types:"
        const val KEY_UNLOGGED_IMPORT_SWEEP_LAST_EPOCH_MS = "unlogged_import_sweep_last_epoch_ms"
        const val KEY_SYNC_LAST_OUTCOME = "sync_last_outcome"

        fun tokenTypesKey(permissionArea: String): String =
            "$KEY_TOKEN_TYPES_PREFIX$permissionArea"
    }
}
