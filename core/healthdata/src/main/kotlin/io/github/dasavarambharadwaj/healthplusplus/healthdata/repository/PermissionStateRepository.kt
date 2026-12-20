package io.github.dasavarambharadwaj.healthplusplus.healthdata.repository

import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.PermissionEntry
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.PermissionSnapshotDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.PermissionSnapshotEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class PermissionSnapshot(
    val permissionName: String,
    val permissionGroup: String,
    val state: HealthPermissionState,
    val isSpecialAccess: Boolean,
    val updatedEpochMs: Long,
)

/**
 * Persists and streams observed Health Connect permission states (`GRANTED`/`DENIED`/`UNAVAILABLE`)
 * inside `app_state.db` (`INV-4`, `E01-REQ-04c`, `E01-REQ-16`).
 */
interface PermissionStateRepository {
    fun observeSnapshots(): Flow<List<PermissionSnapshot>>

    suspend fun getSnapshots(): List<PermissionSnapshot>

    suspend fun saveEntries(entries: List<PermissionEntry>, updatedEpochMs: Long)
}

class RoomPermissionStateRepository(
    private val permissionSnapshotDao: PermissionSnapshotDao,
    private val dispatchers: DispatcherProvider,
) : PermissionStateRepository {

    override fun observeSnapshots(): Flow<List<PermissionSnapshot>> =
        permissionSnapshotDao.observeAll().map { rows -> rows.map(::toDomain) }

    override suspend fun getSnapshots(): List<PermissionSnapshot> = withContext(dispatchers.io) {
        permissionSnapshotDao.getAll().map(::toDomain)
    }

    override suspend fun saveEntries(entries: List<PermissionEntry>, updatedEpochMs: Long) =
        withContext(dispatchers.io) {
            permissionSnapshotDao.replaceAll(
                entries.map { entry ->
                    PermissionSnapshotEntity(
                        permissionName = entry.definition.permission,
                        permissionGroup = entry.definition.group.name,
                        state = entry.state.name,
                        isSpecialAccess = if (entry.definition.isSpecialAccess) 1 else 0,
                        updatedEpochMs = updatedEpochMs,
                    )
                },
            )
        }

    private fun toDomain(entity: PermissionSnapshotEntity): PermissionSnapshot {
        val state = HealthPermissionState.entries
            .firstOrNull { it.name == entity.state }
            ?: HealthPermissionState.UNKNOWN
        val isKnownSpecial = entity.isSpecialAccess != 0 ||
            entity.permissionName in HealthPermissionCatalog.specialAccessPermissions
        return PermissionSnapshot(
            permissionName = entity.permissionName,
            permissionGroup = entity.permissionGroup,
            state = state,
            isSpecialAccess = isKnownSpecial,
            updatedEpochMs = entity.updatedEpochMs,
        )
    }
}
