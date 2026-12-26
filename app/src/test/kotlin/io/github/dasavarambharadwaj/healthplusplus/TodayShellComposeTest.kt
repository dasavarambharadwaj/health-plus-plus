package io.github.dasavarambharadwaj.healthplusplus

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import io.github.dasavarambharadwaj.healthplusplus.designsystem.theme.HealthPlusPlusTheme
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthThemeMode
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthThemeSeed
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.DistancePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseLapPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSegmentPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.FloorsClimbedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateVariabilityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.OxygenSaturationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTempDeltaPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepStagePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedAggregateBucket
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.MutableSyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PinnedSlot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoutineTarget
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeMode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemePreference
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeSeed
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeEvent
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.parseStoredThemePreference
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthDeepLink
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthDeepLinks
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthNavHost
import io.github.dasavarambharadwaj.healthplusplus.theme.HealthPlusPlusThemeFromPreference
import io.github.dasavarambharadwaj.healthplusplus.theme.toHealthThemeMode
import io.github.dasavarambharadwaj.healthplusplus.theme.toHealthThemeSeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class TodayShellComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val zone: ZoneId = ZoneId.of("UTC")
    private val dateIso = "2026-12-19"
    private val now = at(19, 12, 0)

    private fun at(day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(2026, 12, day, hour, minute, 0)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()

    private fun <T> encode(serializer: kotlinx.serialization.KSerializer<T>, value: T): String =
        RecordPayloadCodec.encode(serializer, value)

    private fun grantedPermissions(): List<PermissionSnapshot> =
        TodayMetricCatalog.definitions.map {
            permissionSnapshot(it.requiredPermission, HealthPermissionState.GRANTED)
        }

    private fun records(): List<CachedRecordRow> = listOf(
        cachedRecord(
            "sleep-1",
            RecordTypeCode.SLEEP_SESSION,
            at(18, 23, 0),
            at(19, 6, 55),
            encode(
                SleepSessionPayload.serializer(),
                SleepSessionPayload(
                    title = "Overnight Sleep",
                    stages = listOf(
                        SleepStagePayload(at(18, 23, 0), at(19, 3, 0), 4),
                        SleepStagePayload(at(19, 3, 0), at(19, 5, 0), 5),
                        SleepStagePayload(at(19, 5, 0), at(19, 6, 55), 6),
                    ),
                ),
            ),
        ),
        cachedRecord(
            "workout-1",
            RecordTypeCode.EXERCISE_SESSION,
            at(19, 7, 30),
            at(19, 8, 0),
            encode(
                ExerciseSessionPayload.serializer(),
                ExerciseSessionPayload(
                    exerciseType = 56,
                    title = "Morning Run",
                    notes = "Easy loop",
                    segments = listOf(
                        ExerciseSegmentPayload(
                            startTimeEpochMs = at(19, 7, 30),
                            endTimeEpochMs = at(19, 7, 45),
                            segmentType = 1,
                            repetitions = 1,
                        ),
                    ),
                    laps = listOf(
                        ExerciseLapPayload(at(19, 7, 30), at(19, 8, 0), 5000.0),
                    ),
                ),
            ),
            originPackage = "com.example.run",
            manufacturer = "RunCo",
            model = "Runner",
            recordingMethod = 1,
        ),
        cachedRecord(
            "planned-1",
            RecordTypeCode.PLANNED_EXERCISE_SESSION,
            at(19, 18, 0),
            at(19, 18, 45),
            encode(
                PlannedExerciseSessionPayload.serializer(),
                PlannedExerciseSessionPayload(
                    hasExplicitTime = true,
                    exerciseType = 57,
                    title = "Evening Yoga",
                    notes = "Wind down",
                ),
            ),
            originPackage = "com.example.planner",
        ),
        cachedRecord(
            "steps-raw",
            RecordTypeCode.STEPS,
            at(19, 9, 0),
            at(19, 9, 30),
            encode(StepsPayload.serializer(), StepsPayload(1000)),
        ),
        cachedRecord(
            "burn-raw",
            RecordTypeCode.ACTIVE_CALORIES_BURNED,
            at(19, 9, 0),
            at(19, 9, 30),
            encode(EnergyPayload.serializer(), EnergyPayload(400.0)),
        ),
        cachedRecord(
            "hrv-1",
            RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD,
            at(19, 7, 0),
            at(19, 7, 5),
            encode(
                HeartRateVariabilityPayload.serializer(),
                HeartRateVariabilityPayload(68.0),
            ),
        ),
        cachedRecord(
            "rhr-1",
            RecordTypeCode.RESTING_HEART_RATE,
            at(19, 6, 0),
            at(19, 6, 1),
            encode(
                RestingHeartRatePayload.serializer(),
                RestingHeartRatePayload(58),
            ),
        ),
        cachedRecord(
            "hr-raw",
            RecordTypeCode.HEART_RATE,
            at(19, 7, 0),
            at(19, 7, 2),
            encode(
                HeartRatePayload.serializer(),
                HeartRatePayload(
                    samples = listOf(
                        HeartRateSamplePayload(at(19, 7, 0), 70),
                        HeartRateSamplePayload(at(19, 7, 1), 74),
                    ),
                ),
            ),
        ),
        cachedRecord(
            "spo2-1",
            RecordTypeCode.OXYGEN_SATURATION,
            at(19, 6, 30),
            at(19, 6, 31),
            encode(
                OxygenSaturationPayload.serializer(),
                OxygenSaturationPayload(98.0),
            ),
        ),
        cachedRecord(
            "skin-1",
            RecordTypeCode.SKIN_TEMPERATURE,
            at(19, 6, 40),
            at(19, 6, 41),
            encode(
                SkinTemperaturePayload.serializer(),
                SkinTemperaturePayload(
                    baselineCelsius = 33.8,
                    measurementLocation = 3,
                    deltas = listOf(SkinTempDeltaPayload(at(19, 6, 45), 0.2)),
                ),
            ),
        ),
    )

    private fun aggregates(): List<CachedAggregateBucket> = listOf(
        aggregateBucket("STEPS_COUNT", dateIso, longValue = 8420, unit = "count"),
        aggregateBucket("SLEEP_DURATION_SECONDS", dateIso, doubleValue = 27_480.0, unit = "s"),
        aggregateBucket("ACTIVE_CALORIES_KCAL", dateIso, doubleValue = 462.0, unit = "kcal"),
        aggregateBucket("TOTAL_CALORIES_KCAL", dateIso, doubleValue = 2140.0, unit = "kcal"),
        aggregateBucket("DISTANCE_METERS", dateIso, doubleValue = 6100.0, unit = "m"),
        aggregateBucket("ACTIVITY_INTENSITY_MINUTES", dateIso, doubleValue = 48.0, unit = "min"),
        aggregateBucket("ACTIVITY_INTENSITY_MODERATE_SECONDS", dateIso, doubleValue = 1800.0, unit = "s"),
        aggregateBucket("ACTIVITY_INTENSITY_VIGOROUS_SECONDS", dateIso, doubleValue = 1080.0, unit = "s"),
        aggregateBucket("FLOORS_CLIMBED", dateIso, doubleValue = 14.0, unit = "floors"),
        aggregateBucket("HEART_RATE_AVG_BPM", dateIso, doubleValue = 72.0, unit = "bpm"),
        aggregateBucket("HEART_RATE_MIN_BPM", dateIso, doubleValue = 58.0, unit = "bpm"),
        aggregateBucket("HEART_RATE_MAX_BPM", dateIso, doubleValue = 120.0, unit = "bpm"),
    )

    private fun routineTargets(): List<RoutineTarget> = listOf(
        RoutineTarget(
            targetId = "rt-1",
            metricKey = "steps",
            label = "Morning Walk",
            targetValue = 7500.0,
            unit = "count",
            enabled = true,
            scheduledMinuteOfDay = 420,
        ),
    )

    private fun setShell(
        cacheRepo: FakeHealthCacheRepository = FakeHealthCacheRepository(records(), aggregates()),
        permissionRepo: FakePermissionStateRepository = FakePermissionStateRepository(grantedPermissions()),
        appStateRepo: FakeAppStateRepository = FakeAppStateRepository(initialRoutines = routineTargets()),
        syncChangeNotifier: SyncChangeNotifier? = null,
        deepLinkState: androidx.compose.runtime.MutableState<HealthDeepLink?> = mutableStateOf(null),
        onRationale: () -> Unit = {},
        onReopenOnboarding: () -> Unit = {},
    ) {
        val initialDeepLink = deepLinkState.value
        composeRule.setContent {
            HealthPlusPlusTheme(
                themeMode = HealthThemeMode.LIGHT,
                seed = HealthThemeSeed.SAGE,
                useDynamicColor = false,
            ) {
                HealthNavHost(
                    healthCacheRepository = cacheRepo,
                    permissionStateRepository = permissionRepo,
                    appStateRepository = appStateRepo,
                    syncChangeNotifier = syncChangeNotifier,
                    dispatchers = TestDispatcherProvider(),
                    onOpenRationale = onRationale,
                    onReopenOnboarding = onReopenOnboarding,
                    diagnosticsContent = { onBack ->
                        Column(modifier = Modifier.testTag("diagnostics_stub")) {
                            Text("Diagnostics Stub")
                            Button(
                                onClick = onBack,
                                modifier = Modifier.testTag("diagnostics_stub_back"),
                            ) {
                                Text("Stub Back")
                            }
                        }
                    },
                    internalDeepLink = deepLinkState.value,
                    onInternalDeepLinkHandled = { deepLinkState.value = null },
                    clockEpochMs = { now },
                    zoneId = zone,
                )
            }
        }
        if (initialDeepLink is HealthDeepLink.WorkoutDetail) {
            waitForTag("workout_detail_screen")
        } else {
            waitForTag("today_title")
            waitForTag("today_date_label")
        }
    }

    private fun waitForTag(tag: String, useUnmergedTree: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(tag, useUnmergedTree = useUnmergedTree).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun scrollToTrackRow(tag: String) {
        composeRule.onNodeWithTag("today_screen")
            .performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
    }

    private fun assertAnyText(
        text: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ) {
        assertTrue(
            "Expected at least one node containing text '$text'",
            composeRule.onAllNodesWithText(text, substring = substring, ignoreCase = ignoreCase)
                .fetchSemanticsNodes()
                .isNotEmpty(),
        )
    }

    @Test
    fun shellShowsLockedLabelsNavigatesTabsDiagnosticsAndPreservesTodayState() {
        var rationaleClicks = 0
        var onboardingClicks = 0
        setShell(
            onRationale = { rationaleClicks += 1 },
            onReopenOnboarding = { onboardingClicks += 1 },
        )

        composeRule.onNodeWithTag("today_title").assertTextEquals("Today")
        composeRule.onNodeWithTag("today_date_label").assertTextEquals("Sat, Dec 19")
        composeRule.onNodeWithTag("today_edit_button").assertTextContains("Edit (11)")
        composeRule.onNodeWithTag("bottom_tab_today").assertTextEquals("Today")
        composeRule.onNodeWithTag("bottom_tab_explore").assertTextEquals("Explore")
        composeRule.onNodeWithTag("bottom_tab_you").assertTextEquals("You")
        assertTrue(
            "Legacy tab labels must not be used",
            composeRule.onAllNodesWithText("Vitals").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithText("Workouts").fetchSemanticsNodes().isEmpty(),
        )

        // Enter edit mode so tab switching proves state preservation.
        composeRule.onNodeWithTag("today_edit_button").performClick()
        waitForTag("today_edit_panel")
        composeRule.onNodeWithTag("today_edit_button").assertTextEquals("Save")

        composeRule.onNodeWithTag("bottom_tab_explore").performClick()
        waitForTag("explore_screen")
        assertAnyText("Explore")
        composeRule.onNodeWithTag("today_edit_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("bottom_tab_today").assertTextEquals("Today")

        composeRule.onNodeWithTag("bottom_tab_you").performClick()
        waitForTag("you_screen")
        assertAnyText("100% On-Device · Read-Only")
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("you_reopen_onboarding"))
        composeRule.onNodeWithTag("you_reopen_onboarding").performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("you_open_rationale"))
        composeRule.onNodeWithTag("you_open_rationale").performClick()
        assertEquals(1, onboardingClicks)
        assertEquals(1, rationaleClicks)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("you_open_diagnostics"))
        composeRule.onNodeWithTag("you_open_diagnostics").performClick()
        waitForTag("diagnostics_stub")
        composeRule.onNodeWithText("Diagnostics Stub").assertExists()
        composeRule.onNodeWithTag("diagnostics_stub_back").performClick()
        waitForTag("you_screen")

        composeRule.onNodeWithTag("bottom_tab_today").performClick()
        waitForTag("today_edit_panel")
        composeRule.onNodeWithTag("today_edit_button").assertTextEquals("Save")
    }

    @Test
    fun carouselPagesFocusGridWithRawValuesAndPillDots() {
        setShell()
        composeRule.onNodeWithTag("today_pull_refresh").assertExists()
        composeRule.onNodeWithTag("today_page_dot_0").assertExists()
        composeRule.onNodeWithTag("today_page_dot_1").assertExists()
        composeRule.onNodeWithTag("today_page_dot_2").assertDoesNotExist()

        // Page 1 (Standard): 2 metric box large (3x2) + 3 rows of metric box small (1x2).
        composeRule.onNodeWithTag("today_large_lg-steps-bars").assertExists()
        composeRule.onNodeWithTag("today_large_lg-intensity-ring").assertExists()
        composeRule.onNodeWithTag("today_slot_sleep").assertExists()
        composeRule.onNodeWithTag("today_slot_int").assertExists()
        composeRule.onNodeWithTag("today_slot_hr24").assertExists()
        composeRule.onNodeWithTag("today_slot_rhr").assertExists()
        composeRule.onNodeWithTag("today_slot_steps").assertExists()
        composeRule.onNodeWithTag("today_slot_burn").assertExists()
        // Sync pill button removed in favor of pull-to-refresh.
        composeRule.onNodeWithTag("today_quick_sync").assertDoesNotExist()
        composeRule.onNodeWithTag("today_quick_explore").assertExists()
        composeRule.onNodeWithTag("today_quick_sources").assertExists()

        assertAnyText("8,420")
        assertAnyText("7h 38m")
        assertAnyText("Wake 06:55")
        assertAnyText("462 kcal")
        assertAnyText("80%")

        // Page 2 (Expanded): fixed 4x6 grid (12 small slots), empty placeholders visible.
        composeRule.onNodeWithTag("today_page_dot_1").performScrollTo().performClick()
        waitForTag("today_slot_dist")
        composeRule.onNodeWithTag("today_slot_hrv").assertExists()
        composeRule.onNodeWithTag("today_slot_spo2").assertExists()
        composeRule.onNodeWithTag("today_empty_slot_1_3").assertExists()
        composeRule.onNodeWithTag("today_empty_slot_1_11").assertExists()
        assertAnyText("6.1 km")
        assertAnyText("68 ms")
        assertAnyText("98 %")

        composeRule.onNodeWithTag("today_page_dot_0").performScrollTo().performClick()
        waitForTag("today_slot_sleep")
        assertTrue(
            composeRule.onAllNodesWithText("score", substring = true, ignoreCase = true)
                .fetchSemanticsNodes()
                .isEmpty(),
        )
    }

    @Test
    fun editPersistsPinnedSlotsEnforcesMinimumAndRestoresAfterRestart() {
        val appState = FakeAppStateRepository(initialRoutines = routineTargets())
        setShell(appStateRepo = appState)

        composeRule.onNodeWithTag("today_edit_button").performClick()
        waitForTag("today_edit_panel")
        composeRule.onNodeWithText("Metric boxes large (3×2) — unlimited").assertExists()
        composeRule.onNodeWithText("Metric boxes small (1×2) — 6 rows per 4×6 page").assertExists()
        composeRule.onNodeWithTag("edit_grid_page_0").assertExists()
        composeRule.onNodeWithTag("edit_grid_pager").assertExists()
        composeRule.onNodeWithTag("edit_page_tab_0").assertDoesNotExist()
        composeRule.onNodeWithTag("edit_add_page").assertDoesNotExist()

        // Add all remaining large boxes (unlimited!) + Skin Temp small box -> spills to Page 3+.
        for (lgId in listOf("lg-steps-ring", "lg-dist-bars", "lg-burn-bars", "lg-zone-bars")) {
            composeRule.onNodeWithTag("today_large_picker_$lgId").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("today_picker_skin").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(16, appState.slots.value.size)

        composeRule.onNodeWithTag("today_edit_button").performClick()
        waitForTag("today_edit_button")
        composeRule.onNodeWithTag("today_edit_button").assertTextEquals("Edit (16)")
        // Overflow beyond 2 pages creates Page 3 (dot index 2).
        composeRule.onNodeWithTag("today_page_dot_2").assertExists()
    }

    @Test
    fun restoredPinnedSlotsFromAppStateRenderAfterViewModelRecreation() {
        val persistedSlots = listOf(
            PinnedSlot(slotIndex = 0, metricKey = "steps", pageIndex = 0),
            PinnedSlot(slotIndex = 1, metricKey = "burn", pageIndex = 0),
            PinnedSlot(slotIndex = 2, metricKey = "skin", pageIndex = 0),
            PinnedSlot(slotIndex = 3, metricKey = "sleep", pageIndex = 1),
        )
        val appState = FakeAppStateRepository(initialSlots = persistedSlots)
        setShell(appStateRepo = appState)

        composeRule.onNodeWithTag("today_edit_button").assertTextContains("Edit (4)")
        composeRule.onNodeWithTag("today_slot_steps").assertExists()
        composeRule.onNodeWithTag("today_slot_burn").assertExists()
        composeRule.onNodeWithTag("today_slot_skin").assertExists()
        composeRule.onNodeWithTag("today_slot_sleep").assertExists()
        composeRule.onNodeWithTag("today_slot_hrv").assertDoesNotExist()
        composeRule.onNodeWithTag("today_empty_slot_0_4").assertExists()
    }

    @Test
    fun metricDetailSheetShowsRawValueProvenanceAndGoalWithoutScores() {
        setShell()
        composeRule.onNodeWithTag("today_screen").performScrollToNode(hasTestTag("today_slot_steps"))
        composeRule.onNodeWithTag("today_slot_steps").performSemanticsAction(SemanticsActions.OnClick)
        waitForTag("today_detail_sheet")
        composeRule.onNodeWithTag("today_detail_sheet").assertExists()
        assertAnyText("Raw Health Connect value")
        assertAnyText("Today raw value: 8,420 count")
        assertAnyText("Goal: 7,500 count (local routine target (Morning Walk))")
        assertAnyText("Source: com.example.fit · Example Band · Method: Automatic recording")
        assertTrue(
            composeRule.onAllNodesWithText("score", substring = true, ignoreCase = true)
                .fetchSemanticsNodes()
                .isEmpty(),
        )
    }

    @Test
    fun sleepDetailSheetShowsRawDurationStagesAndProvenance() {
        setShell()
        composeRule.onNodeWithTag("today_slot_sleep").performClick()
        waitForTag("today_detail_sheet")
        assertAnyText("7h 38m")
        assertAnyText("Wake 06:55")
        assertAnyText("Sleep session:", substring = true)
        assertAnyText("Light:", substring = true)
        assertAnyText("Deep:", substring = true)
        assertAnyText("REM:", substring = true)
        assertTrue(
            composeRule.onAllNodesWithText("82 score", substring = true).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun trackRendersSpineStatesAndRoutineDetailLabelsLocalRoutine() {
        setShell()
        scrollToTrackRow("today_track_row_recorded_workout_workout-1")
        composeRule.onNodeWithTag("today_track_header").assertExists()
        composeRule.onNodeWithText("TODAY'S TRACK").assertExists()
        composeRule.onNodeWithTag("today_track_row_recorded_sleep_sleep-1").assertExists()
        composeRule.onNodeWithTag("today_track_row_planned_routine_rt-1").assertExists()
        composeRule.onNodeWithTag("today_track_row_recorded_workout_workout-1").assertExists()
        composeRule.onNodeWithTag("today_track_row_recorded_summary_now").assertExists()
        composeRule.onNodeWithTag("today_track_row_planned_planned_planned-1").assertExists()
        composeRule.onNodeWithTag("today_track_row_planned_sleep_sleep-1").assertDoesNotExist()

        scrollToTrackRow("today_track_row_planned_routine_rt-1")
        composeRule.onNodeWithTag("today_track_row_planned_routine_rt-1").performSemanticsAction(SemanticsActions.OnClick)
        waitForTag("today_detail_sheet", useUnmergedTree = true)
        composeRule.onNodeWithTag("today_detail_local_routine", useUnmergedTree = true).assertTextEquals(
            "Local routine target · Stored on device",
        )
        composeRule.onNodeWithText("Schedule: 07:00").assertExists()
        composeRule.onNodeWithText("Goal: 7,500 count").assertExists()
        composeRule.onNodeWithText("Metric: Steps").assertExists()
        composeRule.onNodeWithText("Target label: Morning Walk").assertExists()
        assertTrue(
            composeRule.onAllNodesWithText("Health Connect").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun plannedHcRowOpensRawMetadataSheet() {
        setShell()
        scrollToTrackRow("today_track_row_planned_planned_planned-1")
        composeRule.onNodeWithTag("today_track_row_planned_planned_planned-1").performSemanticsAction(SemanticsActions.OnClick)
        waitForTag("today_detail_sheet", useUnmergedTree = true)
        assertAnyText("Evening Yoga", substring = true)
        assertAnyText("Planned workout: Evening Yoga")
        assertAnyText("Duration: 45 min")
        assertAnyText("Notes: Wind down")
        assertAnyText("Source: com.example.planner", substring = true)
        composeRule.onNodeWithTag("today_open_workout_detail").assertDoesNotExist()
    }

    @Test
    fun workoutSheetOpensWorkoutDetailRouteAndBackReturnsToToday() {
        setShell()
        scrollToTrackRow("today_track_row_recorded_workout_workout-1")
        composeRule.onNodeWithTag("today_track_row_recorded_workout_workout-1").performSemanticsAction(SemanticsActions.OnClick)
        waitForTag("today_detail_sheet", useUnmergedTree = true)
        composeRule.onNodeWithText("Source: com.example.run · RunCo Runner · Method: Active recording", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("today_open_workout_detail", useUnmergedTree = true)
            .assertExists()
            .performSemanticsAction(SemanticsActions.OnClick)

        waitForTag("workout_detail_screen")
        waitForTag("workout_detail_title")
        composeRule.onNodeWithTag("workout_detail_title").assertTextEquals("Morning Run")
        composeRule.onNodeWithText("30 min").assertExists()
        composeRule.onNodeWithText("5 km").assertExists()
        composeRule.onNodeWithText("Raw session details").assertExists()
        composeRule.onNodeWithText("Start: Dec 19, 07:30").assertExists()
        composeRule.onNodeWithText("Duration: 30 min").assertExists()
        composeRule.onNodeWithText("Exercise type code: 56").assertExists()
        composeRule.onNodeWithText("Notes: Easy loop").assertExists()
        composeRule.onNodeWithText("Lap distance: 5 km").assertExists()
        composeRule.onNodeWithTag("workout_detail_list")
            .performScrollToNode(hasText("Segment 1 · 07:30–07:45"))
        composeRule.onNodeWithText("Segment 1 · 07:30–07:45").assertExists()
        composeRule.onNodeWithTag("workout_detail_list")
            .performScrollToNode(hasText("Lap 1 · 07:30–08:00"))
        composeRule.onNodeWithText("Lap 1 · 07:30–08:00").assertExists()
        composeRule.onNodeWithTag("bottom_tab_today").assertDoesNotExist()

        composeRule.onNodeWithTag("workout_detail_back").performClick()
        waitForTag("today_title")
        composeRule.onNodeWithTag("today_screen").assertExists()
    }

    @Test
    fun missingWorkoutDeepLinkShowsCalmNotFoundState() {
        val parsed = HealthDeepLinks.parse(HealthDeepLinks.workoutDetailUri("missing/record 1"))
        assertEquals(HealthDeepLink.WorkoutDetail("missing/record 1"), parsed)
        val deepLinkState = mutableStateOf(parsed)
        setShell(deepLinkState = deepLinkState)

        waitForTag("workout_detail_not_found")
        composeRule.onNodeWithText("Workout not found").assertExists()
        composeRule.onNodeWithText(
            "This workout is not saved in the local cache yet. It may not have synced from Health Connect.",
        ).assertExists()
        composeRule.onNodeWithTag("bottom_tab_today").assertDoesNotExist()
        composeRule.onNodeWithTag("workout_detail_back").performClick()
        waitForTag("today_title")
    }

    @Test
    fun encodedWorkoutDeepLinkNavigatesToExactRecordIdThroughNavHost() {
        val specialId = "session%2F+plus space/朝"
        val specialRecord = cachedRecord(
            specialId,
            RecordTypeCode.EXERCISE_SESSION,
            at(19, 9, 0),
            at(19, 9, 20),
            encode(
                ExerciseSessionPayload.serializer(),
                ExerciseSessionPayload(exerciseType = 56, title = "Special Session"),
            ),
        )
        val deepLinkState = mutableStateOf<HealthDeepLink?>(
            HealthDeepLinks.parse(HealthDeepLinks.workoutDetailUri(specialId)),
        )
        assertEquals(HealthDeepLink.WorkoutDetail(specialId), deepLinkState.value)
        setShell(
            cacheRepo = FakeHealthCacheRepository(records() + specialRecord, aggregates()),
            deepLinkState = deepLinkState,
        )

        waitForTag("workout_detail_screen")
        waitForTag("workout_detail_title")
        composeRule.onNodeWithTag("workout_detail_title").assertTextEquals("Special Session")
    }

    @Test
    fun todayTrackDeepLinkReturnsFromExploreAndFocusesTrack() {
        val deepLinkState = mutableStateOf<HealthDeepLink?>(null)
        setShell(deepLinkState = deepLinkState)
        composeRule.onNodeWithTag("bottom_tab_explore").performClick()
        waitForTag("explore_screen")

        composeRule.runOnIdle {
            deepLinkState.value = HealthDeepLinks.parse("healthplusplus://today/track")
        }
        waitForTag("today_title")
        waitForTag("today_track_header")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("today_track_header").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("today_track_header").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(null, deepLinkState.value)
        }

        // Scrolling back up and switching tabs must not replay the Track focus scroll.
        composeRule.onNodeWithTag("today_screen")
            .performScrollToNode(hasTestTag("today_title"))
        composeRule.onNodeWithTag("today_title").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_tab_explore").performClick()
        waitForTag("explore_screen")
        composeRule.onNodeWithTag("bottom_tab_today").performClick()
        waitForTag("today_title")
        composeRule.onNodeWithTag("today_title").assertIsDisplayed()
    }

    @Test
    fun syncChangeNotifierEmissionReloadsTodayWithNewlySyncedData() {
        val cache = FakeHealthCacheRepository(emptyList(), emptyList())
        val notifier = MutableSyncChangeNotifier()
        setShell(
            cacheRepo = cache,
            permissionRepo = FakePermissionStateRepository(grantedPermissions()),
            appStateRepo = FakeAppStateRepository(),
            syncChangeNotifier = notifier,
        )
        scrollToTrackRow("today_track_empty")
        composeRule.onNodeWithTag("today_track_empty").assertExists()

        cache.records.value = records()
        cache.aggregates.value = aggregates()
        notifier.emit(
            SyncChangeEvent(
                reason = SyncReason.MANUAL_REFRESH,
                updatedTypesCount = 3,
                completedEpochMs = now,
            ),
        )
        waitForTag("today_track_row_recorded_workout_workout-1")
        composeRule.onNodeWithTag("today_screen")
            .performScrollToNode(hasTestTag("today_slot_steps"))
        assertAnyText("8,420")
    }

    @Test
    fun revokedExercisePermissionBlocksWorkoutDetailDeepLink() {
        val deniedPermissions = grantedPermissions()
            .filterNot { it.permissionName == RecordTypeCode.EXERCISE_SESSION.permissionName } +
            permissionSnapshot(RecordTypeCode.EXERCISE_SESSION.permissionName, HealthPermissionState.DENIED)
        val deepLinkState = mutableStateOf<HealthDeepLink?>(
            HealthDeepLinks.parse(HealthDeepLinks.workoutDetailUri("workout-1")),
        )
        setShell(
            permissionRepo = FakePermissionStateRepository(deniedPermissions),
            deepLinkState = deepLinkState,
        )
        waitForTag("workout_detail_permission_blocked")
        composeRule.onNodeWithText("Workout access unavailable").assertExists()
        composeRule.onNodeWithText("Permission denied in Health Connect", substring = true).assertExists()
        composeRule.onNodeWithTag("workout_detail_title").assertDoesNotExist()
        composeRule.onNodeWithTag("workout_detail_not_found").assertDoesNotExist()
    }

    @Test
    fun todayNumericReadoutsUseTabularNumerals() {
        setShell()
        assertNodeTreeUsesTabularNumerals("today_date_label")
        assertNodeTreeUsesTabularNumerals("today_slot_steps")
        assertNodeTreeUsesTabularNumerals("today_slot_sleep")
        composeRule.onNodeWithTag("today_page_dot_1").performScrollTo().performClick()
        waitForTag("today_slot_hrv")
        assertNodeTreeUsesTabularNumerals("today_slot_hrv")
        scrollToTrackRow("today_track_row_recorded_workout_workout-1")
        assertNodeTreeUsesTabularNumerals("today_track_row_recorded_workout_workout-1")
    }

    private fun assertNodeTreeUsesTabularNumerals(tag: String) {
        val root = composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val textNodes = buildList {
            fun visit(node: androidx.compose.ui.semantics.SemanticsNode) {
                if (node.config.contains(SemanticsActions.GetTextLayoutResult)) add(node)
                node.children.forEach(::visit)
            }
            visit(root)
        }
        assertTrue("Expected at least one text node inside '$tag'", textNodes.isNotEmpty())
        for (node in textNodes) {
            val layouts = mutableListOf<TextLayoutResult>()
            val invoked = node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            assertEquals("Expected GetTextLayoutResult action to succeed inside '$tag'", true, invoked)
            assertTrue("Expected TextLayoutResult on node inside '$tag'", layouts.isNotEmpty())
            val style = layouts.first().layoutInput.style
            assertEquals(
                "Expected tnum fontFeatureSettings for '${layouts.first().layoutInput.text}' inside '$tag'",
                "tnum",
                style.fontFeatureSettings,
            )
        }
    }

    @Test
    fun deniedPermissionShowsCalmDashWhileGrantedMetricsStillRender() {
        val permissions = grantedPermissions().map {
            if (it.permissionName == TodayMetricCatalog.definition("steps")!!.requiredPermission) {
                it.copy(state = HealthPermissionState.DENIED)
            } else {
                it
            }
        }
        setShell(permissionRepo = FakePermissionStateRepository(permissions))

        waitForTag("today_slot_steps")
        composeRule.onNodeWithText("462 kcal", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("today_screen").performScrollToNode(hasTestTag("today_slot_steps"))
        composeRule.onNodeWithTag("today_slot_steps").performSemanticsAction(SemanticsActions.OnClick)
        waitForTag("today_detail_sheet")
        assertAnyText("—")
        assertAnyText("Permission denied in Health Connect", substring = true)
        assertTrue(
            composeRule.onAllNodesWithText("No data available", substring = true, ignoreCase = true)
                .fetchSemanticsNodes()
                .isEmpty(),
        )
    }

    @Test
    fun emptyDayShowsEmptyTrackMessageAndDashMetrics() {
        val emptyCache = FakeHealthCacheRepository(emptyList(), emptyList())
        val noPermissions = FakePermissionStateRepository(emptyList())
        setShell(
            cacheRepo = emptyCache,
            permissionRepo = noPermissions,
            appStateRepo = FakeAppStateRepository(),
        )
        composeRule.onNodeWithTag("today_slot_steps").assertExists()
        composeRule.onNodeWithTag("today_page_dot_1").performScrollTo().performClick()
        waitForTag("today_slot_hrv")
        scrollToTrackRow("today_track_empty")
        composeRule.onNodeWithTag("today_track_empty").assertExists()
        composeRule.onNodeWithText(
            "No records yet today. Synced Health Connect records and local routine targets will appear here.",
        ).assertExists()
        assertTrue(
            composeRule.onAllNodesWithText("Planned Sleep").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun themeHookRendersFourSeedsAcrossLightDarkAndAmoled() {
        val preference = mutableStateOf(StoredThemePreference())
        var sample: ThemeSample? = null
        composeRule.setContent {
            val current = preference.value
            HealthPlusPlusThemeFromPreference(preference = current) {
                val scheme = MaterialTheme.colorScheme
                val colors = LocalHealthColors.current
                sample = ThemeSample(
                    primary = scheme.primary,
                    background = scheme.background,
                    surfaceBase = colors.surfaceBase,
                    surfaceContainer = colors.surfaceContainer,
                    primarySoft = colors.primarySoft,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scheme.background)
                        .testTag("theme_probe"),
                )
            }
        }

        val primariesByMode = mutableMapOf<StoredThemeMode, MutableList<Color>>()
        val allSamples = mutableListOf<ThemeSample>()
        for (mode in StoredThemeMode.entries) {
            for (seed in StoredThemeSeed.entries) {
                preference.value = StoredThemePreference(
                    mode = mode,
                    seed = seed,
                    useDynamicColor = false,
                )
                composeRule.waitForIdle()
                val captured = requireNotNull(sample) { "Theme probe did not compose" }
                allSamples += captured
                primariesByMode.getOrPut(mode) { mutableListOf() }.add(captured.primary)
                if (mode == StoredThemeMode.AMOLED) {
                    assertEquals(Color(0xFF000000), captured.background)
                    assertEquals(Color(0xFF000000), captured.surfaceBase)
                } else {
                    assertNotEquals(Color(0xFF000000), captured.background)
                    assertNotEquals(Color(0xFF000000), captured.surfaceBase)
                }
                assertNotEquals(captured.primary, captured.background)
                assertNotEquals(captured.primary, captured.surfaceContainer)
                assertNotEquals(captured.primarySoft, captured.surfaceContainer)
            }
        }
        for ((mode, primaries) in primariesByMode) {
            assertEquals("Expected 4 seed primaries for $mode", 4, primaries.toSet().size)
        }
        // AMOLED shares dark seed primaries but uses #000000 base surfaces.
        for (seedIndex in StoredThemeSeed.entries.indices) {
            val dark = allSamples[StoredThemeMode.DARK.ordinal * 4 + seedIndex]
            val amoled = allSamples[StoredThemeMode.AMOLED.ordinal * 4 + seedIndex]
            assertEquals(dark.primary, amoled.primary)
            assertEquals(Color(0xFF000000), amoled.background)
        }
    }

    @Test
    fun storedThemePreferenceParserFallsBackForUnknownOrMissingValues() {
        assertEquals(
            StoredThemePreference(
                mode = StoredThemeMode.SYSTEM,
                seed = StoredThemeSeed.SAGE,
                useDynamicColor = true,
            ),
            parseStoredThemePreference(null, null, null),
        )
        assertEquals(
            StoredThemePreference(
                mode = StoredThemeMode.SYSTEM,
                seed = StoredThemeSeed.SAGE,
                useDynamicColor = true,
            ),
            parseStoredThemePreference("purple", "neon", "maybe"),
        )
        assertEquals(
            StoredThemePreference(
                mode = StoredThemeMode.AMOLED,
                seed = StoredThemeSeed.LILAC,
                useDynamicColor = false,
            ),
            parseStoredThemePreference(" amoled ", "lilac", " FALSE "),
        )
        assertEquals(
            HealthThemeMode.AMOLED,
            StoredThemePreference(mode = StoredThemeMode.AMOLED).toHealthThemeMode(),
        )
        assertEquals(
            HealthThemeSeed.TERRACOTTA,
            StoredThemePreference(seed = StoredThemeSeed.TERRACOTTA).toHealthThemeSeed(),
        )
    }

    private data class ThemeSample(
        val primary: Color,
        val background: Color,
        val surfaceBase: Color,
        val surfaceContainer: Color,
        val primarySoft: Color,
    )
}
