package io.github.dasavarambharadwaj.healthplusplus.healthdata

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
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
    fun bothDatabasesExportSeparateVersion1SchemasAndRunOnRealSqlite() {
        val cacheSchema = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HealthCacheDatabase/1.json",
        )
        val stateSchema = loadSchema(
            "schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.state.AppStateDatabase/1.json",
        )

        assertEquals(1, cacheSchema.database.version)
        assertEquals(1, stateSchema.database.version)

        val cacheTables = cacheSchema.database.entities.map(EntityDef::tableName).toSet()
        val stateTables = stateSchema.database.entities.map(EntityDef::tableName).toSet()

        assertEquals(
            setOf("record_entries", "type_state", "change_tokens", "aggregate_buckets", "heart_rate_minutes"),
            cacheTables,
        )
        assertEquals(
            setOf("user_settings", "pinned_slots", "routine_targets", "insight_outputs", "permission_snapshot"),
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
