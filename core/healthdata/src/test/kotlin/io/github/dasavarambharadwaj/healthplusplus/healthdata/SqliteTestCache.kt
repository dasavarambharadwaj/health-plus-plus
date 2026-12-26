package io.github.dasavarambharadwaj.healthplusplus.healthdata

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ChangeTokenDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ChangeTokenEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateMinuteDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateMinuteEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ProvenanceCountTuple
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.TypeStateDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.TypeStateEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.CacheTransactionRunner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.Closeable
import java.io.File

/**
 * Real SQLite (`BundledSQLiteDriver`) backing the KSP-exported `HealthCacheDatabase/2.json` schema
 * for JVM unit tests covering `INSERT OR IGNORE`, overlapping range queries, provenance `GROUP BY`,
 * range deletes, and transaction atomicity.
 */
class SqliteTestCache : Closeable {

    @Serializable
    private data class ExportedRoomSchema(val database: DatabaseDef)

    @Serializable
    private data class DatabaseDef(val entities: List<EntityDef>)

    @Serializable
    private data class EntityDef(
        val tableName: String,
        val createSql: String,
        val indices: List<IndexDef> = emptyList(),
    )

    @Serializable
    private data class IndexDef(val createSql: String)

    val connection: SQLiteConnection = BundledSQLiteDriver().open(":memory:")
    private val recordFlowTick = MutableStateFlow(0)
    private val typeStateFlowTick = MutableStateFlow(0)

    init {
        val schemaFile = locateSchemaFile(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HealthCacheDatabase/2.json",
        )
        val schema = schemaJson.decodeFromString(ExportedRoomSchema.serializer(), schemaFile.readText())
        for (entity in schema.database.entities) {
            connection.execSQL(entity.createSql.replace("\${TABLE_NAME}", entity.tableName))
            for (index in entity.indices) {
                connection.execSQL(index.createSql.replace("\${TABLE_NAME}", entity.tableName))
            }
        }
    }

    override fun close() {
        connection.close()
    }

    val transactionRunner = object : CacheTransactionRunner {
        override suspend fun <T> runInTransaction(block: suspend () -> T): T {
            connection.execSQL("BEGIN IMMEDIATE")
            return try {
                val result = block()
                connection.execSQL("COMMIT")
                result
            } catch (t: Throwable) {
                connection.execSQL("ROLLBACK")
                throw t
            }
        }
    }

    val recordEntryDao: RecordEntryDao = object : RecordEntryDao {
        override suspend fun replaceAll(entries: List<RecordEntryEntity>) {
            for (entry in entries) {
                val stmt = connection.prepare(
                    """
                    INSERT OR REPLACE INTO record_entries (
                        record_id, type_code, data_origin_package, recording_method,
                        device_manufacturer, device_model, device_type,
                        start_time_epoch_ms, end_time_epoch_ms,
                        start_zone_offset_seconds, end_zone_offset_seconds,
                        last_modified_epoch_ms, payload_version, payload_json
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                )
                try {
                    bindRecord(stmt, entry)
                    stmt.step()
                } finally {
                    stmt.close()
                }
            }
            recordFlowTick.value += 1
        }

        override suspend fun insertIgnore(entries: List<RecordEntryEntity>): List<Long> {
            val results = mutableListOf<Long>()
            for (entry in entries) {
                val stmt = connection.prepare(
                    """
                    INSERT OR IGNORE INTO record_entries (
                        record_id, type_code, data_origin_package, recording_method,
                        device_manufacturer, device_model, device_type,
                        start_time_epoch_ms, end_time_epoch_ms,
                        start_zone_offset_seconds, end_zone_offset_seconds,
                        last_modified_epoch_ms, payload_version, payload_json
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                )
                try {
                    bindRecord(stmt, entry)
                    stmt.step()
                } finally {
                    stmt.close()
                }
                val changes = querySingleLong("SELECT changes()")
                results.add(if (changes > 0L) querySingleLong("SELECT last_insert_rowid()") else -1L)
            }
            recordFlowTick.value += 1
            return results
        }

        override fun observeCountByType(typeCode: Int): Flow<Int> =
            recordFlowTick.map { querySingleLong("SELECT COUNT(*) FROM record_entries WHERE type_code = $typeCode").toInt() }

        override suspend fun countByType(typeCode: Int): Int {
            val stmt = connection.prepare("SELECT COUNT(*) FROM record_entries WHERE type_code = ?")
            return try {
                stmt.bindLong(1, typeCode.toLong())
                if (stmt.step()) stmt.getLong(0).toInt() else 0
            } finally {
                stmt.close()
            }
        }

        override suspend fun findByIds(recordIds: List<String>): List<RecordEntryEntity> {
            if (recordIds.isEmpty()) return emptyList()
            val placeholders = recordIds.joinToString(",") { "?" }
            val stmt = connection.prepare("SELECT * FROM record_entries WHERE record_id IN ($placeholders)")
            return try {
                recordIds.forEachIndexed { index, id -> stmt.bindText(index + 1, id) }
                readRecords(stmt)
            } finally {
                stmt.close()
            }
        }

        override suspend fun findByTypeInRange(
            typeCode: Int,
            startEpochMs: Long,
            endEpochMs: Long,
        ): List<RecordEntryEntity> {
            val stmt = connection.prepare(
                "SELECT * FROM record_entries WHERE type_code = ? AND start_time_epoch_ms >= ? AND start_time_epoch_ms <= ? ORDER BY start_time_epoch_ms ASC",
            )
            return try {
                stmt.bindLong(1, typeCode.toLong())
                stmt.bindLong(2, startEpochMs)
                stmt.bindLong(3, endEpochMs)
                readRecords(stmt)
            } finally {
                stmt.close()
            }
        }

        override suspend fun findOverlappingByType(
            typeCode: Int,
            startEpochMs: Long,
            endEpochMs: Long,
        ): List<RecordEntryEntity> {
            val stmt = connection.prepare(
                "SELECT * FROM record_entries WHERE type_code = ? AND start_time_epoch_ms <= ? AND end_time_epoch_ms >= ? ORDER BY start_time_epoch_ms ASC",
            )
            return try {
                stmt.bindLong(1, typeCode.toLong())
                stmt.bindLong(2, endEpochMs)
                stmt.bindLong(3, startEpochMs)
                readRecords(stmt)
            } finally {
                stmt.close()
            }
        }

        override suspend fun findByTypeOrderedDesc(typeCode: Int): List<RecordEntryEntity> {
            val stmt = connection.prepare(
                "SELECT * FROM record_entries WHERE type_code = ? ORDER BY start_time_epoch_ms DESC",
            )
            return try {
                stmt.bindLong(1, typeCode.toLong())
                readRecords(stmt)
            } finally {
                stmt.close()
            }
        }

        override suspend fun findLatestPerType(): List<RecordEntryEntity> {
            val stmt = connection.prepare(
                "SELECT r.* FROM record_entries r " +
                    "INNER JOIN (" +
                    "SELECT t.type_code, t.max_start, MAX(r2.record_id) AS max_record_id " +
                    "FROM (" +
                    "SELECT type_code, MAX(start_time_epoch_ms) AS max_start " +
                    "FROM record_entries " +
                    "GROUP BY type_code" +
                    ") t " +
                    "INNER JOIN record_entries r2 " +
                    "ON r2.type_code = t.type_code " +
                    "AND r2.start_time_epoch_ms = t.max_start " +
                    "GROUP BY t.type_code, t.max_start" +
                    ") latest " +
                    "ON r.type_code = latest.type_code " +
                    "AND r.start_time_epoch_ms = latest.max_start " +
                    "AND r.record_id = latest.max_record_id " +
                    "ORDER BY r.type_code ASC",
            )
            return try {
                readRecords(stmt)
            } finally {
                stmt.close()
            }
        }

        override suspend fun findRecentByType(typeCode: Int, limit: Int): List<RecordEntryEntity> {
            val stmt = connection.prepare(
                "SELECT * FROM record_entries WHERE type_code = ? ORDER BY start_time_epoch_ms DESC, record_id DESC LIMIT ?",
            )
            return try {
                stmt.bindLong(1, typeCode.toLong())
                stmt.bindLong(2, limit.toLong())
                readRecords(stmt)
            } finally {
                stmt.close()
            }
        }

        override suspend fun getProvenanceCounts(): List<ProvenanceCountTuple> {
            val stmt = connection.prepare(
                "SELECT type_code, data_origin_package, device_manufacturer, device_model, device_type, recording_method, COUNT(*) " +
                    "FROM record_entries " +
                    "GROUP BY type_code, data_origin_package, device_manufacturer, device_model, device_type, recording_method " +
                    "ORDER BY type_code ASC, COUNT(*) DESC",
            )
            return try {
                val out = mutableListOf<ProvenanceCountTuple>()
                while (stmt.step()) {
                    out.add(
                        ProvenanceCountTuple(
                            typeCode = stmt.getLong(0).toInt(),
                            dataOriginPackage = stmt.getText(1),
                            deviceManufacturer = if (stmt.isNull(2)) null else stmt.getText(2),
                            deviceModel = if (stmt.isNull(3)) null else stmt.getText(3),
                            deviceType = if (stmt.isNull(4)) null else stmt.getLong(4).toInt(),
                            recordingMethod = stmt.getLong(5).toInt(),
                            recordCount = stmt.getLong(6).toInt(),
                        ),
                    )
                }
                out
            } finally {
                stmt.close()
            }
        }

        override suspend fun deleteById(recordId: String): Int {
            val stmt = connection.prepare("DELETE FROM record_entries WHERE record_id = ?")
            try {
                stmt.bindText(1, recordId)
                stmt.step()
            } finally {
                stmt.close()
            }
            recordFlowTick.value += 1
            return querySingleLong("SELECT changes()").toInt()
        }

        override suspend fun deleteByIds(recordIds: List<String>): Int {
            if (recordIds.isEmpty()) return 0
            val placeholders = recordIds.joinToString(",") { "?" }
            val stmt = connection.prepare("DELETE FROM record_entries WHERE record_id IN ($placeholders)")
            try {
                recordIds.forEachIndexed { index, id -> stmt.bindText(index + 1, id) }
                stmt.step()
            } finally {
                stmt.close()
            }
            recordFlowTick.value += 1
            return querySingleLong("SELECT changes()").toInt()
        }
    }

    val typeStateDao: TypeStateDao = object : TypeStateDao {
        override suspend fun replace(state: TypeStateEntity) {
            val stmt = connection.prepare(
                "INSERT OR REPLACE INTO type_state (type_code, permission_area, backfilled_from_epoch_ms, last_sync_epoch_ms, record_count, last_error_code) VALUES (?, ?, ?, ?, ?, ?)",
            )
            try {
                stmt.bindLong(1, state.typeCode.toLong())
                stmt.bindText(2, state.permissionArea)
                bindNullableLong(stmt, 3, state.backfilledFromEpochMs)
                bindNullableLong(stmt, 4, state.lastSyncEpochMs)
                stmt.bindLong(5, state.recordCount.toLong())
                bindNullableText(stmt, 6, state.lastErrorCode)
                stmt.step()
            } finally {
                stmt.close()
            }
            typeStateFlowTick.value += 1
        }

        override suspend fun getAll(): List<TypeStateEntity> {
            val stmt = connection.prepare("SELECT * FROM type_state ORDER BY type_code ASC")
            return try {
                val out = mutableListOf<TypeStateEntity>()
                while (stmt.step()) {
                    out.add(readTypeState(stmt))
                }
                out
            } finally {
                stmt.close()
            }
        }

        override fun observeAll(): Flow<List<TypeStateEntity>> =
            typeStateFlowTick.map { getAll() }

        override suspend fun findByType(typeCode: Int): TypeStateEntity? {
            val stmt = connection.prepare("SELECT * FROM type_state WHERE type_code = ? LIMIT 1")
            return try {
                stmt.bindLong(1, typeCode.toLong())
                if (stmt.step()) readTypeState(stmt) else null
            } finally {
                stmt.close()
            }
        }
    }

    val changeTokenDao: ChangeTokenDao = object : ChangeTokenDao {
        override suspend fun replace(token: ChangeTokenEntity) {
            val stmt = connection.prepare(
                "INSERT OR REPLACE INTO change_tokens (permission_area, token, acquired_epoch_ms, last_used_epoch_ms) VALUES (?, ?, ?, ?)",
            )
            try {
                stmt.bindText(1, token.permissionArea)
                stmt.bindText(2, token.token)
                stmt.bindLong(3, token.acquiredEpochMs)
                stmt.bindLong(4, token.lastUsedEpochMs)
                stmt.step()
            } finally {
                stmt.close()
            }
        }

        override suspend fun findByArea(permissionArea: String): ChangeTokenEntity? {
            val stmt = connection.prepare("SELECT * FROM change_tokens WHERE permission_area = ? LIMIT 1")
            return try {
                stmt.bindText(1, permissionArea)
                if (stmt.step()) {
                    ChangeTokenEntity(
                        permissionArea = stmt.getText(0),
                        token = stmt.getText(1),
                        acquiredEpochMs = stmt.getLong(2),
                        lastUsedEpochMs = stmt.getLong(3),
                    )
                } else {
                    null
                }
            } finally {
                stmt.close()
            }
        }

        override suspend fun deleteByArea(permissionArea: String): Int {
            val stmt = connection.prepare("DELETE FROM change_tokens WHERE permission_area = ?")
            try {
                stmt.bindText(1, permissionArea)
                stmt.step()
            } finally {
                stmt.close()
            }
            return querySingleLong("SELECT changes()").toInt()
        }
    }

    val aggregateBucketDao: AggregateBucketDao = object : AggregateBucketDao {
        override suspend fun replace(bucket: AggregateBucketEntity) {
            val stmt = connection.prepare(
                "INSERT OR REPLACE INTO aggregate_buckets (bucket_key, metric_type, local_date, value_json, computed_epoch_ms, expires_epoch_ms) VALUES (?, ?, ?, ?, ?, ?)",
            )
            try {
                stmt.bindText(1, bucket.bucketKey)
                stmt.bindText(2, bucket.metricType)
                stmt.bindText(3, bucket.localDate)
                stmt.bindText(4, bucket.valueJson)
                stmt.bindLong(5, bucket.computedEpochMs)
                stmt.bindLong(6, bucket.expiresEpochMs)
                stmt.step()
            } finally {
                stmt.close()
            }
        }

        override suspend fun find(metricType: String, localDate: String): AggregateBucketEntity? {
            val stmt = connection.prepare(
                "SELECT * FROM aggregate_buckets WHERE metric_type = ? AND local_date = ? LIMIT 1",
            )
            return try {
                stmt.bindText(1, metricType)
                stmt.bindText(2, localDate)
                if (stmt.step()) readBucket(stmt) else null
            } finally {
                stmt.close()
            }
        }

        override suspend fun findInDateRange(
            metricType: String,
            startDate: String,
            endDate: String,
        ): List<AggregateBucketEntity> {
            val stmt = connection.prepare(
                "SELECT * FROM aggregate_buckets " +
                    "WHERE metric_type = ? AND local_date >= ? AND local_date <= ? " +
                    "ORDER BY local_date ASC",
            )
            return try {
                stmt.bindText(1, metricType)
                stmt.bindText(2, startDate)
                stmt.bindText(3, endDate)
                val out = mutableListOf<AggregateBucketEntity>()
                while (stmt.step()) out.add(readBucket(stmt))
                out
            } finally {
                stmt.close()
            }
        }

        override suspend fun getAll(): List<AggregateBucketEntity> {
            val stmt = connection.prepare(
                "SELECT * FROM aggregate_buckets ORDER BY metric_type ASC, local_date ASC",
            )
            return try {
                val out = mutableListOf<AggregateBucketEntity>()
                while (stmt.step()) out.add(readBucket(stmt))
                out
            } finally {
                stmt.close()
            }
        }

        override suspend fun delete(metricType: String, localDate: String): Int {
            val stmt = connection.prepare(
                "DELETE FROM aggregate_buckets WHERE local_date = ? AND metric_type = ?",
            )
            try {
                stmt.bindText(1, localDate)
                stmt.bindText(2, metricType)
                stmt.step()
            } finally {
                stmt.close()
            }
            return querySingleLong("SELECT changes()").toInt()
        }

        override suspend fun markExpired(metricType: String, localDate: String): Int {
            val stmt = connection.prepare(
                "UPDATE aggregate_buckets SET expires_epoch_ms = 0 WHERE metric_type = ? AND local_date = ?",
            )
            try {
                stmt.bindText(1, metricType)
                stmt.bindText(2, localDate)
                stmt.step()
            } finally {
                stmt.close()
            }
            return querySingleLong("SELECT changes()").toInt()
        }

        override suspend fun markExpiredFromDate(metricType: String, fromLocalDate: String): Int {
            val stmt = connection.prepare(
                "UPDATE aggregate_buckets SET expires_epoch_ms = 0 WHERE metric_type = ? AND local_date >= ?",
            )
            try {
                stmt.bindText(1, metricType)
                stmt.bindText(2, fromLocalDate)
                stmt.step()
            } finally {
                stmt.close()
            }
            return querySingleLong("SELECT changes()").toInt()
        }

        override suspend fun markExpiredByMetric(metricType: String): Int {
            val stmt = connection.prepare(
                "UPDATE aggregate_buckets SET expires_epoch_ms = 0 WHERE metric_type = ?",
            )
            try {
                stmt.bindText(1, metricType)
                stmt.step()
            } finally {
                stmt.close()
            }
            return querySingleLong("SELECT changes()").toInt()
        }
    }

    val heartRateMinuteDao: HeartRateMinuteDao = object : HeartRateMinuteDao {
        override suspend fun replaceAll(minutes: List<HeartRateMinuteEntity>) {
            for (m in minutes) {
                val stmt = connection.prepare(
                    "INSERT OR REPLACE INTO heart_rate_minutes (epoch_minute, data_origin_package, min_bpm, max_bpm, avg_bpm, sample_count) VALUES (?, ?, ?, ?, ?, ?)",
                )
                try {
                    stmt.bindLong(1, m.epochMinute)
                    stmt.bindText(2, m.dataOriginPackage)
                    stmt.bindLong(3, m.minBpm.toLong())
                    stmt.bindLong(4, m.maxBpm.toLong())
                    stmt.bindDouble(5, m.avgBpm)
                    stmt.bindLong(6, m.sampleCount.toLong())
                    stmt.step()
                } finally {
                    stmt.close()
                }
            }
        }

        override suspend fun findInRange(startMinute: Long, endMinute: Long): List<HeartRateMinuteEntity> {
            val stmt = connection.prepare(
                "SELECT * FROM heart_rate_minutes WHERE epoch_minute >= ? AND epoch_minute <= ? ORDER BY epoch_minute ASC, data_origin_package ASC",
            )
            return try {
                stmt.bindLong(1, startMinute)
                stmt.bindLong(2, endMinute)
                val out = mutableListOf<HeartRateMinuteEntity>()
                while (stmt.step()) {
                    out.add(
                        HeartRateMinuteEntity(
                            epochMinute = stmt.getLong(0),
                            dataOriginPackage = stmt.getText(1),
                            minBpm = stmt.getLong(2).toInt(),
                            maxBpm = stmt.getLong(3).toInt(),
                            avgBpm = stmt.getDouble(4),
                            sampleCount = stmt.getLong(5).toInt(),
                        ),
                    )
                }
                out
            } finally {
                stmt.close()
            }
        }

        override suspend fun deleteInRange(startMinute: Long, endMinute: Long): Int {
            val stmt = connection.prepare(
                "DELETE FROM heart_rate_minutes WHERE epoch_minute >= ? AND epoch_minute <= ?",
            )
            try {
                stmt.bindLong(1, startMinute)
                stmt.bindLong(2, endMinute)
                stmt.step()
            } finally {
                stmt.close()
            }
            return querySingleLong("SELECT changes()").toInt()
        }
    }

    private fun querySingleLong(sql: String): Long {
        val stmt = connection.prepare(sql)
        return try {
            if (stmt.step()) stmt.getLong(0) else 0L
        } finally {
            stmt.close()
        }
    }

    private fun bindRecord(stmt: SQLiteStatement, e: RecordEntryEntity) {
        stmt.bindText(1, e.recordId)
        stmt.bindLong(2, e.typeCode.toLong())
        stmt.bindText(3, e.dataOriginPackage)
        stmt.bindLong(4, e.recordingMethod.toLong())
        bindNullableText(stmt, 5, e.deviceManufacturer)
        bindNullableText(stmt, 6, e.deviceModel)
        bindNullableLong(stmt, 7, e.deviceType?.toLong())
        stmt.bindLong(8, e.startTimeEpochMs)
        stmt.bindLong(9, e.endTimeEpochMs)
        bindNullableLong(stmt, 10, e.startZoneOffsetSeconds?.toLong())
        bindNullableLong(stmt, 11, e.endZoneOffsetSeconds?.toLong())
        stmt.bindLong(12, e.lastModifiedEpochMs)
        stmt.bindLong(13, e.payloadVersion.toLong())
        stmt.bindText(14, e.payloadJson)
    }

    private fun readRecords(stmt: SQLiteStatement): List<RecordEntryEntity> {
        val out = mutableListOf<RecordEntryEntity>()
        while (stmt.step()) {
            out.add(
                RecordEntryEntity(
                    recordId = stmt.getText(0),
                    typeCode = stmt.getLong(1).toInt(),
                    dataOriginPackage = stmt.getText(2),
                    recordingMethod = stmt.getLong(3).toInt(),
                    deviceManufacturer = if (stmt.isNull(4)) null else stmt.getText(4),
                    deviceModel = if (stmt.isNull(5)) null else stmt.getText(5),
                    deviceType = if (stmt.isNull(6)) null else stmt.getLong(6).toInt(),
                    startTimeEpochMs = stmt.getLong(7),
                    endTimeEpochMs = stmt.getLong(8),
                    startZoneOffsetSeconds = if (stmt.isNull(9)) null else stmt.getLong(9).toInt(),
                    endZoneOffsetSeconds = if (stmt.isNull(10)) null else stmt.getLong(10).toInt(),
                    lastModifiedEpochMs = stmt.getLong(11),
                    payloadVersion = stmt.getLong(12).toInt(),
                    payloadJson = stmt.getText(13),
                ),
            )
        }
        return out
    }

    private fun readTypeState(stmt: SQLiteStatement): TypeStateEntity = TypeStateEntity(
        typeCode = stmt.getLong(0).toInt(),
        permissionArea = stmt.getText(1),
        backfilledFromEpochMs = if (stmt.isNull(2)) null else stmt.getLong(2),
        lastSyncEpochMs = if (stmt.isNull(3)) null else stmt.getLong(3),
        recordCount = stmt.getLong(4).toInt(),
        lastErrorCode = if (stmt.isNull(5)) null else stmt.getText(5),
    )

    private fun readBucket(stmt: SQLiteStatement): AggregateBucketEntity = AggregateBucketEntity(
        bucketKey = stmt.getText(0),
        metricType = stmt.getText(1),
        localDate = stmt.getText(2),
        valueJson = stmt.getText(3),
        computedEpochMs = stmt.getLong(4),
        expiresEpochMs = stmt.getLong(5),
    )

    private fun bindNullableText(stmt: SQLiteStatement, index: Int, value: String?) {
        if (value == null) stmt.bindNull(index) else stmt.bindText(index, value)
    }

    private fun bindNullableLong(stmt: SQLiteStatement, index: Int, value: Long?) {
        if (value == null) stmt.bindNull(index) else stmt.bindLong(index, value)
    }

    private fun locateSchemaFile(relativePath: String): File {
        val candidates = listOf(File("."), File("core/healthdata"))
        val root = candidates.firstOrNull { File(it, "src/main/AndroidManifest.xml").exists() }
            ?: error("Could not locate core/healthdata directory from ${File(".").absolutePath}")
        return File(root, relativePath)
    }

    private companion object {
        val schemaJson = Json { ignoreUnknownKeys = true }
    }
}
