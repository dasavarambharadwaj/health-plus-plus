package io.github.dasavarambharadwaj.healthplusplus.healthdata.state

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * App-owned key/value settings stored separately in `app_state.db` (`E01-REQ-06b`).
 */
@Entity(tableName = "user_settings")
data class UserSettingEntity(
    @PrimaryKey
    @ColumnInfo(name = "setting_key")
    val settingKey: String,
    @ColumnInfo(name = "setting_value")
    val settingValue: String,
    @ColumnInfo(name = "updated_epoch_ms")
    val updatedEpochMs: Long,
)

/**
 * User-pinned carousel slots consumed by `Today` in E03+.
 */
@Entity(
    tableName = "pinned_slots",
    indices = [
        Index(value = ["page_index", "slot_index"], name = "idx_pinned_slots_page_slot"),
    ],
)
data class PinnedSlotEntity(
    @PrimaryKey
    @ColumnInfo(name = "slot_index")
    val slotIndex: Int,
    @ColumnInfo(name = "metric_key")
    val metricKey: String,
    @ColumnInfo(name = "page_index")
    val pageIndex: Int,
    @ColumnInfo(name = "updated_epoch_ms")
    val updatedEpochMs: Long,
)

/**
 * Local user-defined routine targets (e.g., sleep schedule) rendered on `Today's Track`.
 */
@Entity(tableName = "routine_targets")
data class RoutineTargetEntity(
    @PrimaryKey
    @ColumnInfo(name = "target_id")
    val targetId: String,
    @ColumnInfo(name = "metric_key")
    val metricKey: String,
    @ColumnInfo(name = "label")
    val label: String,
    @ColumnInfo(name = "target_value")
    val targetValue: Double,
    @ColumnInfo(name = "unit")
    val unit: String,
    @ColumnInfo(name = "enabled")
    val enabled: Int = 1,
    @ColumnInfo(name = "updated_epoch_ms")
    val updatedEpochMs: Long,
    @ColumnInfo(name = "scheduled_minute_of_day")
    val scheduledMinuteOfDay: Int? = null,
)

/**
 * Plain serialized outputs produced by `:core:insights` rules (populated in E02+).
 */
@Entity(
    tableName = "insight_outputs",
    indices = [
        Index(value = ["rule_id", "period_date"], name = "idx_insight_outputs_rule_date"),
    ],
)
data class InsightOutputEntity(
    @PrimaryKey
    @ColumnInfo(name = "output_key")
    val outputKey: String,
    @ColumnInfo(name = "rule_id")
    val ruleId: String,
    @ColumnInfo(name = "period_date")
    val periodDate: String,
    @ColumnInfo(name = "serialized_payload")
    val serializedPayload: String,
    @ColumnInfo(name = "citation_ids_csv")
    val citationIdsCsv: String,
    @ColumnInfo(name = "computed_epoch_ms")
    val computedEpochMs: Long,
)

/**
 * Last observed Health Connect permission status (`GRANTED`/`DENIED`/`UNAVAILABLE`/`UNKNOWN`)
 * persisted during onboarding and runtime refreshes (`E01-REQ-04c`, `INV-4`).
 */
@Entity(
    tableName = "permission_snapshot",
    indices = [
        Index(value = ["permission_group"], name = "idx_permission_snapshot_group"),
    ],
)
data class PermissionSnapshotEntity(
    @PrimaryKey
    @ColumnInfo(name = "permission_name")
    val permissionName: String,
    @ColumnInfo(name = "permission_group")
    val permissionGroup: String,
    @ColumnInfo(name = "state")
    val state: String,
    @ColumnInfo(name = "is_special_access")
    val isSpecialAccess: Int = 0,
    @ColumnInfo(name = "updated_epoch_ms")
    val updatedEpochMs: Long,
)

/**
 * Daily optional local Ru-SATED subjective self-ratings (`0 = Rarely/Never`, `1 = Sometimes`,
 * `2 = Usually/Always`), persisted strictly in `app_state.db` (`INV-1`, `INV-2`, `E12-REQ-03`).
 */
@Entity(tableName = "ru_sated_checkins")
data class RuSatedCheckInEntity(
    @PrimaryKey
    @ColumnInfo(name = "local_date_iso")
    val localDateIso: String,
    @ColumnInfo(name = "satisfaction_rating")
    val satisfactionRating: Int? = null,
    @ColumnInfo(name = "alertness_rating")
    val alertnessRating: Int? = null,
    @ColumnInfo(name = "updated_epoch_ms")
    val updatedEpochMs: Long,
)
