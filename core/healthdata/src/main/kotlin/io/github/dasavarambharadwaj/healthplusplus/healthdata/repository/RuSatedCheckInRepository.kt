package io.github.dasavarambharadwaj.healthplusplus.healthdata.repository

import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.RuSatedCheckInDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.RuSatedCheckInEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Daily optional Ru-SATED subjective self-ratings stored locally in `app_state.db` (`INV-1`, `INV-2`).
 * Values use the standard 0..2 scale (`0 = Rarely/Never`, `1 = Sometimes`, `2 = Usually/Always`).
 */
data class RuSatedCheckIn(
    val localDateIso: String,
    val satisfactionRating: Int? = null,
    val alertnessRating: Int? = null,
    val updatedEpochMs: Long = 0L,
)

interface RuSatedCheckInRepository {
    fun observeByDate(dateIso: String): Flow<RuSatedCheckIn?>
    suspend fun findByDate(dateIso: String): RuSatedCheckIn?
    suspend fun upsert(checkIn: RuSatedCheckIn)
}

class RoomRuSatedCheckInRepository(
    private val dao: RuSatedCheckInDao,
    private val dispatchers: DispatcherProvider,
) : RuSatedCheckInRepository {
    override fun observeByDate(dateIso: String): Flow<RuSatedCheckIn?> =
        dao.observeByDate(dateIso).map { it?.toDomain() }

    override suspend fun findByDate(dateIso: String): RuSatedCheckIn? =
        withContext(dispatchers.io) {
            dao.findByDate(dateIso)?.toDomain()
        }

    override suspend fun upsert(checkIn: RuSatedCheckIn) =
        withContext(dispatchers.io) {
            dao.replace(
                RuSatedCheckInEntity(
                    localDateIso = checkIn.localDateIso,
                    satisfactionRating = checkIn.satisfactionRating?.takeIf { it in 0..2 },
                    alertnessRating = checkIn.alertnessRating?.takeIf { it in 0..2 },
                    updatedEpochMs = checkIn.updatedEpochMs,
                ),
            )
        }

    private fun RuSatedCheckInEntity.toDomain() = RuSatedCheckIn(
        localDateIso = localDateIso,
        satisfactionRating = satisfactionRating,
        alertnessRating = alertnessRating,
        updatedEpochMs = updatedEpochMs,
    )
}
