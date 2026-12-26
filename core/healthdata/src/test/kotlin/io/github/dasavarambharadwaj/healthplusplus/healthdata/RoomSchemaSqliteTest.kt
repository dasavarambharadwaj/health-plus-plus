package io.github.dasavarambharadwaj.healthplusplus.healthdata

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.MIGRATION_1_2 as CACHE_MIGRATION_1_2
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DefaultDispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoomHealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.MIGRATION_1_2
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.MIGRATION_2_3
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Verifies exported Room v1 schemas (`health_cache.db` and `app_state.db`) against real SQLite
 * via `sqlite-bundled-jvm` + `BundledSQLiteDriver` (`E01-REQ-06`, `E01-REQ-06b`, `E01-REQ-15`)
 * and enforces SQLite <=3.22 compatibility across exported DDL and DAO sources.
 */
class RoomSchemaSqliteTest {

    @Serializable
    private data class ExportedRoomSchema(
        val formatVersion: Int,
        val database: DatabaseDef,
    )

    @Serializable
    private data class DatabaseDef(
        val version: Int,
        val identityHash: String,
        val entities: List<EntityDef>,
        val setupQueries: List<String> = emptyList(),
    )

    @Serializable
    private data class EntityDef(
        val tableName: String,
        val createSql: String,
        val indices: List<IndexDef> = emptyList(),
    )

    @Serializable
    private data class IndexDef(
        val name: String,
        val unique: Boolean,
        val createSql: String,
    )

    private val json = Json { ignoreUnknownKeys = true }

    private fun moduleRoot(): File {
        val candidates = listOf(File("."), File("core/healthdata"))
        return candidates.firstOrNull { File(it, "src/main/AndroidManifest.xml").exists() }
            ?: error("Could not locate core/healthdata directory from ${File(".").absolutePath}")
    }

    private fun loadSchema(relativePath: String): ExportedRoomSchema {
        val file = File(moduleRoot(), relativePath)
        assertTrue(
            "Expected KSP-exported Room schema file at ${file.path}. Run Gradle compilation first.",
            file.exists(),
        )
        return json.decodeFromString(ExportedRoomSchema.serializer(), file.readText())
    }

    private fun loadIntoInMemorySqlite(schema: ExportedRoomSchema, assertions: (androidx.sqlite.SQLiteConnection) -> Unit) {
        val connection = BundledSQLiteDriver().open(":memory:")
        try {
            connection.execSQL("PRAGMA foreign_keys = ON")
            for (entity in schema.database.entities) {
                val sql = entity.createSql.replace("\${TABLE_NAME}", entity.tableName)
                assertSqlite322Safe(sql, entity.tableName)
                connection.execSQL(sql)
                for (index in entity.indices) {
                    val indexSql = index.createSql.replace("\${TABLE_NAME}", entity.tableName)
                    assertSqlite322Safe(indexSql, index.name)
                    connection.execSQL(indexSql)
                }
            }
            for (setup in schema.database.setupQueries) {
                assertSqlite322Safe(setup, "setupQuery")
                connection.execSQL(setup)
            }
            assertions(connection)
        } finally {
            connection.close()
        }
    }

    @Test
    fun bothDatabasesExportSeparateSchemasAndRunOnRealSqlite() {
        val cacheSchema = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HealthCacheDatabase/2.json",
        )
        val stateSchema = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.state.AppStateDatabase/3.json",
        )

        assertEquals(2, cacheSchema.database.version)
        assertEquals(3, stateSchema.database.version)

        val cacheTables = cacheSchema.database.entities.map(EntityDef::tableName).toSet()
        val stateTables = stateSchema.database.entities.map(EntityDef::tableName).toSet()

        assertEquals(
            setOf("record_entries", "type_state", "change_tokens", "aggregate_buckets", "heart_rate_minutes"),
            cacheTables,
        )
        assertEquals(
            setOf(
                "user_settings",
                "pinned_slots",
                "routine_targets",
                "insight_outputs",
                "permission_snapshot",
                "ru_sated_checkins",
            ),
            stateTables,
        )
        assertTrue(
            "health_cache.db and app_state.db tables must not overlap",
            cacheTables.intersect(stateTables).isEmpty(),
        )

        loadIntoInMemorySqlite(cacheSchema) { conn ->
            conn.execSQL(
                """
                INSERT OR REPLACE INTO record_entries (
                    record_id, type_code, data_origin_package, recording_method,
                    device_manufacturer, device_model, device_type,
                    start_time_epoch_ms, end_time_epoch_ms,
                    start_zone_offset_seconds, end_zone_offset_seconds,
                    last_modified_epoch_ms, payload_version, payload_json
                ) VALUES (
                    'rec-1', 1, 'com.example.fit', 2,
                    'Example', 'Band', 6,
                    1000, 2000, 0, 0, 2500, 1, '{"count":120}'
                )
                """.trimIndent(),
            )
            // Verify index usage on (type_code, start_time_epoch_ms)
            val planStmt = conn.prepare(
                "EXPLAIN QUERY PLAN SELECT * FROM record_entries WHERE type_code = 1 AND start_time_epoch_ms >= 500",
            )
            val planDetails = try {
                buildString {
                    while (planStmt.step()) {
                        append(planStmt.getText(3)).append(' ')
                    }
                }
            } finally {
                planStmt.close()
            }
            assertTrue("Expected index usage in query plan: $planDetails", planDetails.contains("idx_record_entries_type_start"))

            val overlapPlanStmt = conn.prepare(
                "EXPLAIN QUERY PLAN SELECT * FROM record_entries " +
                    "WHERE type_code = 1 AND start_time_epoch_ms <= 2500 AND end_time_epoch_ms >= 500",
            )
            val overlapPlanDetails = try {
                buildString {
                    while (overlapPlanStmt.step()) {
                        append(overlapPlanStmt.getText(3)).append(' ')
                    }
                }
            } finally {
                overlapPlanStmt.close()
            }
            assertTrue(
                "Expected composite overlap index usage in query plan: $overlapPlanDetails",
                overlapPlanDetails.contains("idx_record_entries_type_end_start"),
            )

            val bucketPlanStmt = conn.prepare(
                "EXPLAIN QUERY PLAN SELECT * FROM aggregate_buckets " +
                    "WHERE metric_type = 'STEPS_COUNT' AND local_date >= '2026-11-20' AND local_date <= '2026-12-26' " +
                    "ORDER BY local_date ASC",
            )
            val bucketPlanDetails = try {
                buildString {
                    while (bucketPlanStmt.step()) {
                        append(bucketPlanStmt.getText(3)).append(' ')
                    }
                }
            } finally {
                bucketPlanStmt.close()
            }
            assertTrue(
                "Expected aggregate bucket index usage in query plan: $bucketPlanDetails",
                bucketPlanDetails.contains("idx_aggregate_buckets_metric_date"),
            )

            conn.execSQL("DELETE FROM record_entries WHERE record_id = 'rec-1'")
            val countStmt = conn.prepare("SELECT COUNT(*) FROM record_entries")
            val count = try {
                assertTrue(countStmt.step())
                countStmt.getLong(0)
            } finally {
                countStmt.close()
            }
            assertEquals(0L, count)

            // Verify S2 SQLite <=3.22 queries (INSERT OR IGNORE, provenance GROUP BY, overlap, range deletes).
            conn.execSQL(
                """
                INSERT OR IGNORE INTO record_entries (
                    record_id, type_code, data_origin_package, recording_method,
                    device_manufacturer, device_model, device_type,
                    start_time_epoch_ms, end_time_epoch_ms,
                    start_zone_offset_seconds, end_zone_offset_seconds,
                    last_modified_epoch_ms, payload_version, payload_json
                ) VALUES (
                    'rec-2', 1, 'com.example.fit', 2,
                    'Example', 'Band', 6,
                    1000, 2000, 0, 0, 2500, 1, '{"count":50}'
                )
                """.trimIndent(),
            )
            conn.execSQL(
                """
                INSERT OR IGNORE INTO record_entries (
                    record_id, type_code, data_origin_package, recording_method,
                    device_manufacturer, device_model, device_type,
                    start_time_epoch_ms, end_time_epoch_ms,
                    start_zone_offset_seconds, end_zone_offset_seconds,
                    last_modified_epoch_ms, payload_version, payload_json
                ) VALUES (
                    'rec-2', 1, 'com.example.fit', 2,
                    'Example', 'Band', 6,
                    1000, 2000, 0, 0, 3000, 1, '{"count":999}'
                )
                """.trimIndent(),
            )
            val provStmt = conn.prepare(
                "SELECT type_code, data_origin_package, COUNT(*) FROM record_entries " +
                    "GROUP BY type_code, data_origin_package, device_manufacturer, device_model, device_type, recording_method",
            )
            try {
                assertTrue(provStmt.step())
                assertEquals(1L, provStmt.getLong(0))
                assertEquals("com.example.fit", provStmt.getText(1))
                assertEquals(1L, provStmt.getLong(2))
            } finally {
                provStmt.close()
            }
            conn.execSQL(
                "INSERT OR REPLACE INTO aggregate_buckets (bucket_key, metric_type, local_date, value_json, computed_epoch_ms, expires_epoch_ms) " +
                    "VALUES ('TOTAL_CALORIES_KCAL:2026-12-18', 'TOTAL_CALORIES_KCAL', '2026-12-18', '{}', 1, 2)",
            )
            conn.execSQL(
                "UPDATE aggregate_buckets SET expires_epoch_ms = 0 " +
                    "WHERE metric_type = 'TOTAL_CALORIES_KCAL' AND local_date >= '2026-12-18'",
            )
            conn.execSQL(
                "UPDATE aggregate_buckets SET expires_epoch_ms = 0 WHERE metric_type = 'TOTAL_CALORIES_KCAL'",
            )
            conn.execSQL(
                "DELETE FROM aggregate_buckets WHERE local_date = '2026-12-18' AND metric_type = 'TOTAL_CALORIES_KCAL'",
            )
            conn.execSQL(
                "INSERT OR REPLACE INTO heart_rate_minutes (epoch_minute, data_origin_package, min_bpm, max_bpm, avg_bpm, sample_count) " +
                    "VALUES (100, 'com.example.fit', 60, 70, 65.0, 60)",
            )
            conn.execSQL("DELETE FROM heart_rate_minutes WHERE epoch_minute >= 99 AND epoch_minute <= 101")
        }

        loadIntoInMemorySqlite(stateSchema) { conn ->
            conn.execSQL(
                "INSERT OR REPLACE INTO user_settings (setting_key, setting_value, updated_epoch_ms) " +
                    "VALUES ('onboarding_completed', 'true', 100)",
            )
            conn.execSQL(
                "INSERT OR REPLACE INTO permission_snapshot (permission_name, permission_group, state, is_special_access, updated_epoch_ms) " +
                    "VALUES ('android.permission.health.READ_STEPS', 'ACTIVITY_AND_WORKOUTS', 'GRANTED', 0, 100)",
            )
            val stmt = conn.prepare("SELECT setting_value FROM user_settings WHERE setting_key = 'onboarding_completed'")
            val value = try {
                assertTrue(stmt.step())
                stmt.getText(0)
            } finally {
                stmt.close()
            }
            assertEquals("true", value)
        }
    }

    @Test
    fun cacheSchemaV1MigratesToV2PreservingAllRowsOnRealSqlite() {
        val cacheV1 = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HealthCacheDatabase/1.json",
        )
        val cacheV2 = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HealthCacheDatabase/2.json",
        )
        assertEquals(1, cacheV1.database.version)
        assertEquals(2, cacheV2.database.version)

        val expectedIndexNames = mutableSetOf<String>()
        loadIntoInMemorySqlite(cacheV2) { conn ->
            expectedIndexNames.addAll(readIndexNames(conn, "record_entries"))
        }

        loadIntoInMemorySqlite(cacheV1) { conn ->
            conn.execSQL(
                """
                INSERT INTO record_entries (
                    record_id, type_code, data_origin_package, recording_method,
                    device_manufacturer, device_model, device_type,
                    start_time_epoch_ms, end_time_epoch_ms,
                    start_zone_offset_seconds, end_zone_offset_seconds,
                    last_modified_epoch_ms, payload_version, payload_json
                ) VALUES (
                    'rec-v1', 1, 'com.example.fit', 2,
                    'Example', 'Band', 6,
                    1000, 5000, 0, 0, 5500, 1, '{"count":250}'
                )
                """.trimIndent(),
            )
            conn.execSQL(
                "INSERT INTO type_state (type_code, permission_area, backfilled_from_epoch_ms, last_sync_epoch_ms, record_count, last_error_code) " +
                    "VALUES (1, 'ACTIVITY', 1000, 5500, 1, NULL)",
            )
            conn.execSQL(
                "INSERT INTO change_tokens (permission_area, token, acquired_epoch_ms, last_used_epoch_ms) " +
                    "VALUES ('ACTIVITY', 'tok-123', 1000, 5500)",
            )
            conn.execSQL(
                "INSERT INTO aggregate_buckets (bucket_key, metric_type, local_date, value_json, computed_epoch_ms, expires_epoch_ms) " +
                    "VALUES ('STEPS_COUNT:2026-12-20', 'STEPS_COUNT', '2026-12-20', '{\"longValue\":250}', 1000, 999999)",
            )
            conn.execSQL(
                "INSERT INTO heart_rate_minutes (epoch_minute, data_origin_package, min_bpm, max_bpm, avg_bpm, sample_count) " +
                    "VALUES (1000, 'com.example.fit', 58, 64, 61.0, 4)",
            )

            CACHE_MIGRATION_1_2.migrate(conn)

            val migratedIndexNames = readIndexNames(conn, "record_entries")
            assertEquals(expectedIndexNames, migratedIndexNames)
            assertTrue(
                "Expected idx_record_entries_type_end_start after v1->v2 migration, got $migratedIndexNames",
                "idx_record_entries_type_end_start" in migratedIndexNames,
            )

            val indexInfoStmt = conn.prepare("PRAGMA index_info(idx_record_entries_type_end_start)")
            val indexColumns = try {
                buildList {
                    while (indexInfoStmt.step()) add(indexInfoStmt.getText(2))
                }
            } finally {
                indexInfoStmt.close()
            }
            assertEquals(
                listOf("type_code", "end_time_epoch_ms", "start_time_epoch_ms"),
                indexColumns,
            )

            assertEquals("rec-v1", querySingleText(conn, "SELECT record_id FROM record_entries"))
            assertEquals("tok-123", querySingleText(conn, "SELECT token FROM change_tokens"))
            assertEquals("1", querySingleText(conn, "SELECT CAST(record_count AS TEXT) FROM type_state"))
            assertEquals("2026-12-20", querySingleText(conn, "SELECT local_date FROM aggregate_buckets"))
            assertEquals("61.0", querySingleText(conn, "SELECT CAST(avg_bpm AS TEXT) FROM heart_rate_minutes"))

            val planStmt = conn.prepare(
                "EXPLAIN QUERY PLAN SELECT * FROM record_entries " +
                    "WHERE type_code = 1 AND start_time_epoch_ms <= 6000 AND end_time_epoch_ms >= 500",
            )
            val planDetails = try {
                buildString {
                    while (planStmt.step()) append(planStmt.getText(3)).append(' ')
                }
            } finally {
                planStmt.close()
            }
            assertTrue(
                "Expected composite overlap index usage after migration: $planDetails",
                planDetails.contains("idx_record_entries_type_end_start"),
            )
        }
    }

    @Test
    fun roomHealthCacheRepositoryBatchesAggregateBucketsInRange() = runTest {
        SqliteTestCache().use { cache ->
            var findCount = 0
            var findInRangeCount = 0
            val spyDao = object : AggregateBucketDao by cache.aggregateBucketDao {
                override suspend fun find(metricType: String, localDate: String): AggregateBucketEntity? {
                    findCount += 1
                    return cache.aggregateBucketDao.find(metricType, localDate)
                }

                override suspend fun findInDateRange(
                    metricType: String,
                    startDate: String,
                    endDate: String,
                ): List<AggregateBucketEntity> {
                    findInRangeCount += 1
                    return cache.aggregateBucketDao.findInDateRange(metricType, startDate, endDate)
                }
            }
            val rows = listOf(
                AggregateBucketEntity("STEPS_COUNT:2026-11-19", "STEPS_COUNT", "2026-11-19", "{\"longValue\":100}", 1L, 99L),
                AggregateBucketEntity("STEPS_COUNT:2026-12-26", "STEPS_COUNT", "2026-12-26", "{\"longValue\":400}", 1L, 99L),
                AggregateBucketEntity("STEPS_COUNT:2026-11-20", "STEPS_COUNT", "2026-11-20", "{\"longValue\":200}", 1L, 99L),
                AggregateBucketEntity("STEPS_COUNT:2026-12-01", "STEPS_COUNT", "2026-12-01", "{\"longValue\":300}", 1L, 99L),
                AggregateBucketEntity("STEPS_COUNT:2026-12-27", "STEPS_COUNT", "2026-12-27", "{\"longValue\":500}", 1L, 99L),
                AggregateBucketEntity("ACTIVE_CALORIES_KCAL:2026-12-01", "ACTIVE_CALORIES_KCAL", "2026-12-01", "{\"doubleValue\":350.0}", 1L, 99L),
            )
            rows.forEach { cache.aggregateBucketDao.replace(it) }

            val repo = RoomHealthCacheRepository(
                recordEntryDao = cache.recordEntryDao,
                typeStateDao = cache.typeStateDao,
                aggregateBucketDao = spyDao,
                heartRateMinuteDao = cache.heartRateMinuteDao,
                dispatchers = DefaultDispatcherProvider(),
            )
            val result = repo.getAggregateBucketsInRange("STEPS_COUNT", "2026-11-20", "2026-12-26")
            assertEquals(listOf("2026-11-20", "2026-12-01", "2026-12-26"), result.map { it.localDate })
            assertEquals(1, findInRangeCount)
            assertEquals(0, findCount)

            val emptyResult = repo.getAggregateBucketsInRange("STEPS_COUNT", "2026-12-30", "2026-12-01")
            assertTrue(emptyResult.isEmpty())
            val noneResult = repo.getAggregateBucketsInRange("STEPS_COUNT", "2025-01-01", "2025-01-31")
            assertTrue(noneResult.isEmpty())
        }
    }

    @Test
    fun stateSchemaV2MigratesToV3PreservingAllRowsOnRealSqlite() {
        val stateV2 = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.state.AppStateDatabase/2.json",
        )
        val stateV3 = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.state.AppStateDatabase/3.json",
        )
        assertEquals(2, stateV2.database.version)
        assertEquals(3, stateV3.database.version)

        val expectedColumnInfo = mutableMapOf<String, List<ColumnInfo>>()
        loadIntoInMemorySqlite(stateV3) { conn ->
            for (entity in stateV3.database.entities) {
                expectedColumnInfo[entity.tableName] = readColumnInfo(conn, entity.tableName)
            }
        }

        loadIntoInMemorySqlite(stateV2) { conn ->
            conn.execSQL(
                "INSERT INTO user_settings (setting_key, setting_value, updated_epoch_ms) " +
                    "VALUES ('onboarding_completed', 'true', 100)",
            )
            conn.execSQL(
                "INSERT INTO routine_targets (target_id, metric_key, label, target_value, unit, enabled, updated_epoch_ms, scheduled_minute_of_day) " +
                    "VALUES ('rt-bed', 'sleep', 'Bedtime', 1.0, 'routine', 1, 110, 1380)",
            )

            MIGRATION_2_3.migrate(conn)

            for (entity in stateV3.database.entities) {
                assertEquals(
                    "Migrated schema columns differ from app_state.db v3 for ${entity.tableName}",
                    expectedColumnInfo.getValue(entity.tableName),
                    readColumnInfo(conn, entity.tableName),
                )
            }
            assertEquals(
                "true",
                querySingleText(conn, "SELECT setting_value FROM user_settings WHERE setting_key = 'onboarding_completed'"),
            )
            conn.execSQL(
                "INSERT INTO ru_sated_checkins (local_date_iso, satisfaction_rating, alertness_rating, updated_epoch_ms) " +
                    "VALUES ('2026-12-26', 2, 1, 200)",
            )
            assertEquals(
                "2|1",
                querySingleText(
                    conn,
                    "SELECT satisfaction_rating || '|' || alertness_rating FROM ru_sated_checkins WHERE local_date_iso = '2026-12-26'",
                ),
            )
        }
    }

    @Test
    fun stateSchemaV1MigratesToV2PreservingAllRowsOnRealSqlite() {
        val stateV1 = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.state.AppStateDatabase/1.json",
        )
        val stateV2 = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.state.AppStateDatabase/2.json",
        )
        assertEquals(1, stateV1.database.version)
        assertEquals(2, stateV2.database.version)

        val expectedColumnInfo = mutableMapOf<String, List<ColumnInfo>>()
        loadIntoInMemorySqlite(stateV2) { conn ->
            for (entity in stateV2.database.entities) {
                expectedColumnInfo[entity.tableName] = readColumnInfo(conn, entity.tableName)
            }
        }
        assertTrue(
            "v2 routine_targets must expose nullable scheduled_minute_of_day",
            expectedColumnInfo.getValue("routine_targets").any {
                it.name == "scheduled_minute_of_day" && it.type == "INTEGER" && it.notNull == 0
            },
        )

        loadIntoInMemorySqlite(stateV1) { conn ->
            conn.execSQL(
                "INSERT INTO user_settings (setting_key, setting_value, updated_epoch_ms) " +
                    "VALUES ('onboarding_completed', 'true', 100)",
            )
            conn.execSQL(
                "INSERT INTO pinned_slots (slot_index, metric_key, page_index, updated_epoch_ms) " +
                    "VALUES (0, 'steps', 0, 100), (1, 'sleep', 0, 101), (2, 'burn', 0, 102)",
            )
            conn.execSQL(
                "INSERT INTO routine_targets (target_id, metric_key, label, target_value, unit, enabled, updated_epoch_ms) " +
                    "VALUES ('rt-walk', 'steps', 'Morning walk', 7500.0, 'count', 1, 110)",
            )
            conn.execSQL(
                "INSERT INTO insight_outputs (output_key, rule_id, period_date, serialized_payload, citation_ids_csv, computed_epoch_ms) " +
                    "VALUES ('out-1', 'rule-1', '2026-12-19', '{\"value\":1}', 'cite-a,cite-b', 120)",
            )
            conn.execSQL(
                "INSERT INTO permission_snapshot (permission_name, permission_group, state, is_special_access, updated_epoch_ms) " +
                    "VALUES ('android.permission.health.READ_STEPS', 'ACTIVITY_AND_WORKOUTS', 'GRANTED', 0, 130)",
            )

            MIGRATION_1_2.migrate(conn)

            for (entity in stateV2.database.entities) {
                assertEquals(
                    "Migrated schema columns differ from app_state.db v2 for ${entity.tableName}",
                    expectedColumnInfo.getValue(entity.tableName),
                    readColumnInfo(conn, entity.tableName),
                )
            }

            assertEquals(
                "true",
                querySingleText(conn, "SELECT setting_value FROM user_settings WHERE setting_key = 'onboarding_completed'"),
            )
            assertEquals(
                listOf("steps", "sleep", "burn"),
                queryAllText(conn, "SELECT metric_key FROM pinned_slots ORDER BY slot_index"),
            )
            val routineStmt = conn.prepare(
                "SELECT metric_key, label, target_value, unit, enabled, scheduled_minute_of_day " +
                    "FROM routine_targets WHERE target_id = 'rt-walk'",
            )
            try {
                assertTrue(routineStmt.step())
                assertEquals("steps", routineStmt.getText(0))
                assertEquals("Morning walk", routineStmt.getText(1))
                assertEquals(7500.0, routineStmt.getDouble(2), 0.0001)
                assertEquals("count", routineStmt.getText(3))
                assertEquals(1L, routineStmt.getLong(4))
                assertTrue(
                    "Existing v1 routine_targets rows must keep NULL scheduled_minute_of_day after migration",
                    routineStmt.isNull(5),
                )
            } finally {
                routineStmt.close()
            }
            assertEquals(
                "cite-a,cite-b|rule-1",
                querySingleText(
                    conn,
                    "SELECT citation_ids_csv || '|' || rule_id FROM insight_outputs WHERE output_key = 'out-1'",
                ),
            )
            assertEquals(
                listOf("GRANTED"),
                queryAllText(
                    conn,
                    "SELECT state FROM permission_snapshot " +
                        "WHERE permission_name = 'android.permission.health.READ_STEPS'",
                ),
            )

            conn.execSQL(
                "UPDATE routine_targets SET scheduled_minute_of_day = 420 WHERE target_id = 'rt-walk'",
            )
            val scheduledStmt = conn.prepare(
                "SELECT scheduled_minute_of_day FROM routine_targets WHERE target_id = 'rt-walk'",
            )
            try {
                assertTrue(scheduledStmt.step())
                assertEquals(420L, scheduledStmt.getLong(0))
            } finally {
                scheduledStmt.close()
            }
        }
    }

    private data class ColumnInfo(
        val name: String,
        val type: String,
        val notNull: Int,
        val defaultValue: String?,
        val primaryKey: Int,
    )

    private fun readIndexNames(
        conn: androidx.sqlite.SQLiteConnection,
        tableName: String,
    ): Set<String> {
        val stmt = conn.prepare("PRAGMA index_list($tableName)")
        return try {
            buildSet {
                while (stmt.step()) add(stmt.getText(1))
            }
        } finally {
            stmt.close()
        }
    }

    private fun readColumnInfo(
        conn: androidx.sqlite.SQLiteConnection,
        tableName: String,
    ): List<ColumnInfo> {
        val stmt = conn.prepare("PRAGMA table_info($tableName)")
        return try {
            buildList {
                while (stmt.step()) {
                    add(
                        ColumnInfo(
                            name = stmt.getText(1),
                            type = stmt.getText(2),
                            notNull = stmt.getLong(3).toInt(),
                            defaultValue = if (stmt.isNull(4)) null else stmt.getText(4),
                            primaryKey = stmt.getLong(5).toInt(),
                        ),
                    )
                }
            }
        } finally {
            stmt.close()
        }
    }

    private fun querySingleText(conn: androidx.sqlite.SQLiteConnection, sql: String): String? {
        val stmt = conn.prepare(sql)
        return try {
            if (stmt.step()) stmt.getText(0) else null
        } finally {
            stmt.close()
        }
    }

    private fun queryAllText(conn: androidx.sqlite.SQLiteConnection, sql: String): List<String> {
        val stmt = conn.prepare(sql)
        return try {
            buildList {
                while (stmt.step()) add(stmt.getText(0))
            }
        } finally {
            stmt.close()
        }
    }

    @Test
    fun daoAndDatabaseSourcesStaySqlite322SafeWithNoDestructiveFallback() {
        val srcRoot = File(moduleRoot(), "src/main/kotlin")
        val dbFiles = srcRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.path.contains("/cache/") || it.path.contains("/state/") }
            .toList()
        assertTrue("Expected cache/ and state/ Kotlin sources", dbFiles.isNotEmpty())

        for (file in dbFiles) {
            val code = stripComments(file.readText())
            assertFalse(
                "fallbackToDestructiveMigration forbidden in ${file.name}",
                code.contains("fallbackToDestructiveMigration"),
            )
            assertSqlite322Safe(code, file.name)
        }
    }

    private fun assertSqlite322Safe(sqlOrCode: String, location: String) {
        val forbiddenPatterns = listOf(
            Regex("""\bRETURNING\b""", RegexOption.IGNORE_CASE),
            Regex("""\bDO\s+UPDATE\b""", RegexOption.IGNORE_CASE),
            Regex("""\bDROP\s+COLUMN\b""", RegexOption.IGNORE_CASE),
            Regex("""\bRENAME\s+COLUMN\b""", RegexOption.IGNORE_CASE),
            Regex("""\bAS\s+MATERIALIZED\b""", RegexOption.IGNORE_CASE),
            Regex("""\bOVER\s*\(""", RegexOption.IGNORE_CASE),
        )
        for (pattern in forbiddenPatterns) {
            assertFalse(
                "SQLite >3.22 syntax (${pattern.pattern}) forbidden in $location",
                pattern.containsMatchIn(sqlOrCode),
            )
        }
    }

    private fun stripComments(source: String): String {
        val out = StringBuilder(source.length)
        var i = 0
        val n = source.length
        while (i < n) {
            when {
                i + 1 < n && source[i] == '/' && source[i + 1] == '*' -> {
                    val end = source.indexOf("*/", startIndex = i + 2)
                    i = if (end == -1) n else end + 2
                }
                i + 1 < n && source[i] == '/' && source[i + 1] == '/' -> {
                    val end = source.indexOf('\n', startIndex = i + 2)
                    if (end == -1) {
                        i = n
                    } else {
                        out.append('\n')
                        i = end + 1
                    }
                }
                i + 2 < n && source[i] == '"' && source[i + 1] == '"' && source[i + 2] == '"' -> {
                    val end = source.indexOf("\"\"\"", startIndex = i + 3)
                    val stop = if (end == -1) n else end + 3
                    out.append(source, i, stop)
                    i = stop
                }
                source[i] == '"' -> {
                    out.append('"')
                    i++
                    while (i < n) {
                        val c = source[i]
                        out.append(c)
                        i++
                        if (c == '\\' && i < n) {
                            out.append(source[i])
                            i++
                        } else if (c == '"') {
                            break
                        }
                    }
                }
                source[i] == '\'' -> {
                    out.append('\'')
                    i++
                    while (i < n) {
                        val c = source[i]
                        out.append(c)
                        i++
                        if (c == '\\' && i < n) {
                            out.append(source[i])
                            i++
                        } else if (c == '\'') {
                            break
                        }
                    }
                }
                else -> {
                    out.append(source[i])
                    i++
                }
            }
        }
        return out.toString()
    }
}
