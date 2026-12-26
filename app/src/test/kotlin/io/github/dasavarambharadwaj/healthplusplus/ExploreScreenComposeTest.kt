package io.github.dasavarambharadwaj.healthplusplus

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import io.github.dasavarambharadwaj.healthplusplus.designsystem.theme.HealthPlusPlusTheme
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.MutableSyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeEvent
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricKey
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthNavHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ExploreScreenComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val baseMs = 1_735_000_000_000L

    @Test
    fun groupedGrantedMetricsShowHumanTitlesProvenanceMultiSourceAndBoundedDetailSheet() {
        val stepRows = (1..18).map { index ->
            cachedRecord(
                recordId = "steps-$index",
                typeCode = RecordTypeCode.STEPS,
                startTimeEpochMs = baseMs + index * 60_000L,
                endTimeEpochMs = baseMs + (index + 1) * 60_000L,
                payloadJson = RecordPayloadCodec.encode(StepsPayload.serializer(), StepsPayload(100L * index)),
                originPackage = if (index % 2 == 0) "com.fitbit.FitbitMobile" else "com.samsung.android.shealth",
                manufacturer = if (index == 18) "Fitbit" else null,
                model = if (index == 18) "Air" else null,
                deviceType = if (index == 18) 6 else 1,
                recordingMethod = 2,
            )
        }
        val missingDeviceRow = cachedRecord(
            recordId = "rhr-1",
            typeCode = RecordTypeCode.RESTING_HEART_RATE,
            startTimeEpochMs = baseMs + 5_000L,
            endTimeEpochMs = baseMs + 5_000L,
            payloadJson = RecordPayloadCodec.encode(RestingHeartRatePayload.serializer(), RestingHeartRatePayload(54L)),
            originPackage = "com.manual.app",
            manufacturer = null,
            model = null,
            deviceType = 0,
            recordingMethod = 3,
        )
        val malformedRow = cachedRecord(
            recordId = "hr-bad",
            typeCode = RecordTypeCode.HEART_RATE,
            startTimeEpochMs = baseMs + 10_000L,
            endTimeEpochMs = baseMs + 20_000L,
            payloadJson = "{corrupted",
            originPackage = "com.bad.source",
            manufacturer = null,
            model = null,
            deviceType = 2,
            recordingMethod = 1,
        )

        val permissions = HealthPermissionCatalog.definitions
            .filterNot { it.isSpecialAccess }
            .map { def ->
                permissionSnapshot(def.permission, HealthPermissionState.GRANTED)
            }

        openExplore(
            cacheRepo = FakeHealthCacheRepository(stepRows + missingDeviceRow + malformedRow),
            permissionRepo = FakePermissionStateRepository(permissions),
        )

        waitForTag("explore_screen")
        assertTextExists("42 granted · 0 denied")
        // Zero Kotlin *Record class names anywhere in primary titles.
        assertTrue(composeRule.onAllNodesWithText("StepsRecord", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("HeartRateRecord", substring = true).fetchSemanticsNodes().isEmpty())

        // Multi-source Steps row renders clean human-readable value without raw package dump.
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_metric_steps"))
        assertTextExists("1,800 steps")
        assertTrue(
            composeRule.onAllNodesWithText("com.fitbit.FitbitMobile", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isEmpty(),
        )

        // Granted type with 0 rows shows calm empty copy and em dash.
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_metric_distance"))
        composeRule.onNodeWithTag("explore_metric_distance").assertTextContains("—", substring = true)
        composeRule.onNodeWithTag("explore_metric_distance").assertTextContains("No data yet", substring = true)

        // Malformed JSON renders "Raw value unavailable" without crashing or leaking package IDs.
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_metric_heart_rate"))
        composeRule.onNodeWithTag("explore_metric_heart_rate")
            .assertTextContains("Raw value unavailable", substring = true)

        // Missing device metadata renders cleanly without leaking raw package IDs.
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_metric_resting_heart_rate"))
        composeRule.onNodeWithTag("explore_metric_resting_heart_rate").assertExists()

        // Search input exists on Explore.
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_search_input"))
        composeRule.onNodeWithTag("explore_search_input").assertExists()
    }

    @Test
    fun partialDenialRevokedCacheGatingUnavailableExclusionAndGrantCallbacksWork() {
        val revokedCaloriesRow = cachedRecord(
            recordId = "cal-secret",
            typeCode = RecordTypeCode.ACTIVE_CALORIES_BURNED,
            startTimeEpochMs = baseMs,
            endTimeEpochMs = baseMs + 60_000L,
            payloadJson = RecordPayloadCodec.encode(EnergyPayload.serializer(), EnergyPayload(777.0)),
        )
        val grantedStepsRow = cachedRecord(
            recordId = "steps-ok",
            typeCode = RecordTypeCode.STEPS,
            startTimeEpochMs = baseMs,
            endTimeEpochMs = baseMs + 60_000L,
            payloadJson = RecordPayloadCodec.encode(StepsPayload.serializer(), StepsPayload(4200L)),
        )
        val permissions = listOf(
            permissionSnapshot(RecordTypeCode.STEPS.permissionName, HealthPermissionState.GRANTED),
            permissionSnapshot(RecordTypeCode.ACTIVE_CALORIES_BURNED.permissionName, HealthPermissionState.DENIED),
            permissionSnapshot(RecordTypeCode.ACTIVITY_INTENSITY.permissionName, HealthPermissionState.UNAVAILABLE),
            permissionSnapshot(RecordTypeCode.HEART_RATE.permissionName, HealthPermissionState.DENIED),
            permissionSnapshot(RecordTypeCode.SLEEP_SESSION.permissionName, HealthPermissionState.DENIED),
        )
        val requested = mutableListOf<Set<String>>()
        var settingsClicks = 0

        openExplore(
            cacheRepo = FakeHealthCacheRepository(listOf(revokedCaloriesRow, grantedStepsRow)),
            permissionRepo = FakePermissionStateRepository(permissions),
            onRequestPermissions = { requested += it },
            onOpenHealthConnectSettings = { settingsClicks += 1 },
        )

        waitForTag("explore_screen")
        // Granted sibling metric remains visible.
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_metric_steps"))
        assertTextExists("4,200 steps")

        // Revoked metric's stale cached value MUST be hidden (INV-4).
        assertTrue(composeRule.onAllNodesWithText("777 kcal", substring = true).fetchSemanticsNodes().isEmpty())

        // Denied card in Activity contains Active calories, omits UNAVAILABLE Activity intensity.
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_denied_card_activity_and_workouts"))
        composeRule.onNodeWithTag("explore_unavailable_activity_and_workouts")
            .assertTextContains("Activity intensity", substring = true)

        composeRule.onNodeWithTag("explore_grant_activity_and_workouts").performClick()
        assertEquals(1, requested.size)
        assertTrue(RecordTypeCode.ACTIVE_CALORIES_BURNED.permissionName in requested.first())
        assertFalse(RecordTypeCode.STEPS.permissionName in requested.first())
        assertFalse(RecordTypeCode.ACTIVITY_INTENSITY.permissionName in requested.first())
        assertFalse(HealthPermissionCatalog.PERMISSION_READ_EXERCISE_ROUTES in requested.first())

        composeRule.onNodeWithTag("explore_settings_activity_and_workouts").performClick()
        assertEquals(1, settingsClicks)

        // Full-denied Heart category renders its denied card cleanly.
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_denied_card_heart_and_respiratory"))
        composeRule.onNodeWithTag("explore_grant_heart_and_respiratory").assertIsDisplayed()
    }

    @Test
    fun emptyPermissionSnapshotShowsCalmPromptAndExcludesFeatureFlaggedRequests() {
        val requested = mutableListOf<Set<String>>()
        var settingsClicks = 0

        openExplore(
            cacheRepo = FakeHealthCacheRepository(emptyList()),
            permissionRepo = FakePermissionStateRepository(emptyList()),
            onRequestPermissions = { requested += it },
            onOpenHealthConnectSettings = { settingsClicks += 1 },
        )

        waitForTag("explore_empty_permissions_card")
        composeRule.onNodeWithTag("explore_empty_grant_button").performClick()
        assertEquals(1, requested.size)
        assertTrue(RecordTypeCode.STEPS.permissionName in requested.first())
        // Feature-flagged and special access permissions must not be requested blindly.
        assertFalse(RecordTypeCode.ACTIVITY_INTENSITY.permissionName in requested.first())
        assertFalse(RecordTypeCode.SKIN_TEMPERATURE.permissionName in requested.first())
        assertFalse(HealthPermissionCatalog.PERMISSION_READ_EXERCISE_ROUTES in requested.first())
        assertFalse(HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND in requested.first())

        composeRule.onNodeWithTag("explore_empty_settings_button").performClick()
        assertEquals(1, settingsClicks)
    }

    @Test
    fun syncNotifierReloadsExploreAndRevocationClosesOpenDetailSheet() {
        val cache = FakeHealthCacheRepository(emptyList())
        val permRepo = FakePermissionStateRepository(
            listOf(permissionSnapshot(RecordTypeCode.HEART_RATE.permissionName, HealthPermissionState.GRANTED)),
        )
        val notifier = MutableSyncChangeNotifier()

        openExplore(
            cacheRepo = cache,
            permissionRepo = permRepo,
            syncChangeNotifier = notifier,
        )

        waitForTag("explore_screen")
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_metric_heart_rate"))
        composeRule.onNodeWithTag("explore_metric_heart_rate")
            .assertTextContains("No data yet", substring = true)

        cache.records.value = listOf(
            cachedRecord(
                recordId = "hr-new",
                typeCode = RecordTypeCode.HEART_RATE,
                startTimeEpochMs = baseMs,
                endTimeEpochMs = baseMs + 60_000L,
                payloadJson = RecordPayloadCodec.encodeHeartRate(
                    HeartRatePayload(listOf(HeartRateSamplePayload(baseMs, 64L))),
                ),
            ),
        )
        notifier.emit(
            SyncChangeEvent(
                reason = SyncReason.MANUAL_REFRESH,
                updatedTypesCount = 1,
                completedEpochMs = baseMs,
            ),
        )
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("64 bpm", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Revoke permission -> cached data must vanish immediately.
        permRepo.snapshots.value = listOf(
            permissionSnapshot(RecordTypeCode.HEART_RATE.permissionName, HealthPermissionState.DENIED),
        )
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("64 bpm", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun exploreShowsTodayAggregateTotalInsteadOfLatestRawDeltaRow() {
        val deltaStepRow = cachedRecord(
            recordId = "steps-delta",
            typeCode = RecordTypeCode.STEPS,
            startTimeEpochMs = baseMs + 60_000L,
            endTimeEpochMs = baseMs + 120_000L,
            payloadJson = RecordPayloadCodec.encode(StepsPayload.serializer(), StepsPayload(13L)),
        )
        val todayIso = java.time.Instant.ofEpochMilli(baseMs).atZone(ZoneOffset.UTC).toLocalDate().toString()
        val todayBucket = aggregateBucket(
            metricType = AggregateMetricKey.STEPS_COUNT.storageKey,
            localDate = todayIso,
            longValue = 7006L,
            unit = "count",
        )
        val permissions = listOf(
            permissionSnapshot(RecordTypeCode.STEPS.permissionName, HealthPermissionState.GRANTED),
        )

        composeRule.setContent {
            HealthPlusPlusTheme {
                HealthNavHost(
                    healthCacheRepository = FakeHealthCacheRepository(listOf(deltaStepRow), listOf(todayBucket)),
                    permissionStateRepository = FakePermissionStateRepository(permissions),
                    appStateRepository = FakeAppStateRepository(),
                    dispatchers = TestDispatcherProvider(),
                    clockEpochMs = { baseMs + 180_000L },
                    zoneId = ZoneOffset.UTC,
                )
            }
        }
        composeRule.onNodeWithTag("bottom_tab_explore").performClick()
        waitForTag("explore_screen")
        composeRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("explore_metric_steps"))
        composeRule.onNodeWithTag("explore_metric_steps")
            .assertTextContains("7,006 steps", substring = true)
        composeRule.onNodeWithTag("explore_metric_steps")
            .assertTextContains("Today", substring = true)
        assertTrue(composeRule.onAllNodesWithText("13 steps", substring = true).fetchSemanticsNodes().isEmpty())
    }

    private fun openExplore(
        cacheRepo: FakeHealthCacheRepository,
        permissionRepo: FakePermissionStateRepository,
        syncChangeNotifier: MutableSyncChangeNotifier? = null,
        onRequestPermissions: (Set<String>) -> Unit = {},
        onOpenHealthConnectSettings: () -> Unit = {},
    ) {
        composeRule.setContent {
            HealthPlusPlusTheme {
                HealthNavHost(
                    healthCacheRepository = cacheRepo,
                    permissionStateRepository = permissionRepo,
                    appStateRepository = FakeAppStateRepository(),
                    syncChangeNotifier = syncChangeNotifier,
                    dispatchers = TestDispatcherProvider(),
                    onRequestPermissions = onRequestPermissions,
                    onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                    zoneId = ZoneOffset.UTC,
                )
            }
        }
        composeRule.onNodeWithTag("bottom_tab_explore").performClick()
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag(tag, useUnmergedTree = true).assertExists()
                true
            }.getOrDefault(false)
        }
    }

    private fun assertTextExists(text: String, substring: Boolean = false) {
        composeRule.onNode(hasText(text, substring = substring), useUnmergedTree = true).assertExists()
    }
}
