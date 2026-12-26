package io.github.dasavarambharadwaj.healthplusplus.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.features.body.BodyClinicalScreen
import io.github.dasavarambharadwaj.healthplusplus.features.charts.MetricTrendDetailScreen
import io.github.dasavarambharadwaj.healthplusplus.features.charts.SeriesKind
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterBar
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.common.observeSourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.common.saveSourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreRecordFormatter
import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreScreen
import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreViewModel
import io.github.dasavarambharadwaj.healthplusplus.features.explore.SleepRecoveryCardioScreen
import io.github.dasavarambharadwaj.healthplusplus.features.heartrate.HeartRateDetailScreen
import io.github.dasavarambharadwaj.healthplusplus.features.sleep.SleepDetailScreen
import io.github.dasavarambharadwaj.healthplusplus.features.vitals.VitalsHubScreen
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.InsightEvaluationCoordinator
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.insights.observeLocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.insights.saveLocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricCatalog
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricDataState
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayScreen
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayTrackKind
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayViewModel
import io.github.dasavarambharadwaj.healthplusplus.features.today.WorkoutDetailScreen
import io.github.dasavarambharadwaj.healthplusplus.features.today.WorkoutDetailUiModel
import io.github.dasavarambharadwaj.healthplusplus.features.today.WorkoutDetailUiState
import io.github.dasavarambharadwaj.healthplusplus.features.today.WorkoutDetailViewModel
import io.github.dasavarambharadwaj.healthplusplus.features.today.formatDateTime
import io.github.dasavarambharadwaj.healthplusplus.features.today.formatExerciseDuration
import io.github.dasavarambharadwaj.healthplusplus.features.workouts.PlannedWorkoutItemUi
import io.github.dasavarambharadwaj.healthplusplus.features.workouts.WorkoutListItemUi
import io.github.dasavarambharadwaj.healthplusplus.features.workouts.WorkoutsOverviewScreen
import io.github.dasavarambharadwaj.healthplusplus.features.you.YouScreen
import io.github.dasavarambharadwaj.healthplusplus.features.you.YouViewModel
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseRouteStatus
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DefaultDispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RuSatedCheckInRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BiologicalSex
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class HealthTab(
    val route: String,
    val label: String,
) {
    TODAY(HealthRoutes.TODAY, "Overview"),
    EXPLORE(HealthRoutes.EXPLORE, "Explore"),
    YOU(HealthRoutes.YOU, "You"),
}

/**
 * Root `Today / Explore / You` surface shell (`E03-REQ-01`) with pill bottom navigation,
 * raw Today home, Stage 1 placeholders, reachable Diagnostics, basic `WorkoutDetail`, and
 * internal deep-link handling (`E03-REQ-10`). Plain string routes keep R8 safe without
 * reflective route serializers.
 */
@Composable
fun HealthNavHost(
    healthCacheRepository: HealthCacheRepository,
    permissionStateRepository: PermissionStateRepository,
    appStateRepository: AppStateRepository,
    modifier: Modifier = Modifier,
    syncChangeNotifier: SyncChangeNotifier? = null,
    isSyncing: Boolean = false,
    onRequestSync: () -> Unit = {},
    dispatchers: DispatcherProvider = DefaultDispatcherProvider(),
    onOpenRationale: () -> Unit = {},
    onReopenOnboarding: () -> Unit = {},
    onRequestPermissions: (Set<String>) -> Unit = {},
    onOpenHealthConnectSettings: () -> Unit = {},
    diagnosticsContent: @Composable (onBack: () -> Unit) -> Unit = { onBack ->
        DiagnosticsFallback(onBack = onBack)
    },
    navController: NavHostController = rememberNavController(),
    internalDeepLink: HealthDeepLink? = null,
    onInternalDeepLinkHandled: () -> Unit = {},
    clockEpochMs: () -> Long = System::currentTimeMillis,
    zoneId: ZoneId = ZoneId.systemDefault(),
    ruSatedCheckInRepository: RuSatedCheckInRepository? = null,
) {
    val todayViewModel: TodayViewModel = viewModel(
        key = "today_view_model",
        factory = TodayViewModel.factory(
            healthCacheRepository = healthCacheRepository,
            permissionStateRepository = permissionStateRepository,
            appStateRepository = appStateRepository,
            syncChangeNotifier = syncChangeNotifier,
            dispatchers = dispatchers,
            clockEpochMs = clockEpochMs,
            zoneId = zoneId,
        ),
    )
    val todayState by todayViewModel.uiState.collectAsStateWithLifecycle()
    val userProfile by remember(appStateRepository) {
        appStateRepository.observeLocalUserProfile()
    }.collectAsStateWithLifecycle(initialValue = LocalUserProfile())
    val sourceFilter by remember(appStateRepository) {
        appStateRepository.observeSourceFilterPreference()
    }.collectAsStateWithLifecycle(initialValue = SourceFilterPreference())
    var availableSources by remember { mutableStateOf<List<String>>(emptyList()) }
    val insightCoordinator = remember(healthCacheRepository, permissionStateRepository, zoneId, clockEpochMs) {
        InsightEvaluationCoordinator(
            healthCacheRepository = healthCacheRepository,
            permissionStateRepository = permissionStateRepository,
            zoneId = zoneId,
            clockEpochMs = clockEpochMs,
        )
    }
    val timeSeriesLoader = remember(healthCacheRepository, permissionStateRepository, zoneId, clockEpochMs) {
        TimeSeriesLoader(
            healthCacheRepository = healthCacheRepository,
            permissionStateRepository = permissionStateRepository,
            zoneId = zoneId,
            clockEpochMs = clockEpochMs,
        )
    }
    var insightSnapshot by remember { mutableStateOf<Epic2InsightSnapshot?>(null) }
    var recentWorkouts by remember { mutableStateOf<List<WorkoutListItemUi>>(emptyList()) }
    var plannedWorkouts by remember { mutableStateOf<List<PlannedWorkoutItemUi>>(emptyList()) }
    var trackFocusToken by remember { mutableIntStateOf(0) }
    val hostScope = rememberCoroutineScope()
    val onSelectSourceFilter: (SourceFilterPreference) -> Unit = { pref ->
        timeSeriesLoader.updateSourceFilter(pref)
        hostScope.launch {
            appStateRepository.saveSourceFilterPreference(pref, clockEpochMs())
        }
    }
    // Source selection lives ONLY on the You page (single source of truth).
    val sharedSourceFilterBar: (@Composable () -> Unit)? = null

    val permSnapshots by remember(permissionStateRepository) {
        permissionStateRepository.observeSnapshots()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val permSignature = remember(permSnapshots) {
        permSnapshots.map { it.permissionName to it.state }.sortedBy { it.first }
    }
    var syncVersion by remember { mutableIntStateOf(0) }
    LaunchedEffect(syncChangeNotifier) {
        syncChangeNotifier?.changes?.collect { syncVersion += 1 }
    }
    LaunchedEffect(timeSeriesLoader, syncVersion, permSignature, sourceFilter) {
        timeSeriesLoader.updateSourceFilter(sourceFilter)
        timeSeriesLoader.invalidateCache()
        availableSources = withContext(dispatchers.io) {
            runCatching {
                healthCacheRepository.getProvenanceSummaries()
                    .map { it.dataOriginPackage }
                    .filter { it.isNotBlank() }
                    .distinct()
            }.getOrDefault(emptyList())
        }
    }
    val insightCacheHolder = remember(insightCoordinator) {
        InsightCacheHolder()
    }

    LaunchedEffect(userProfile, isSyncing, permSignature, syncVersion, sourceFilter) {
        if (isSyncing) return@LaunchedEffect
        val coreProfile = CoreProfileKey(
            ageYears = userProfile.ageYears,
            biologicalSex = userProfile.biologicalSex,
            measuredHrMaxBpm = userProfile.measuredHrMaxBpm,
            diabetesContext = userProfile.diabetesContext,
        )
        val localDate = Instant.ofEpochMilli(clockEpochMs()).atZone(zoneId).toLocalDate()
        val cacheKey = InsightCacheKey(syncVersion, permSignature, coreProfile, localDate, sourceFilter)
        val cachedBase = insightCacheHolder.baseSnapshot
        if (insightCacheHolder.key == cacheKey && cachedBase != null) {
            insightSnapshot = insightCoordinator.recomputeRoughEstimatesOnly(cachedBase, userProfile)
        } else {
            val evaluated = withContext(dispatchers.io) {
                runCatching { insightCoordinator.evaluate(userProfile, sourceFilter) }.getOrNull()
            }
            if (evaluated != null) {
                insightCacheHolder.key = cacheKey
                insightCacheHolder.baseSnapshot = evaluated
            }
            insightSnapshot = evaluated
        }
        val workoutsKey = syncVersion to permSignature
        if (insightCacheHolder.workoutsKey == workoutsKey) return@LaunchedEffect
        val permMap = permSignature.toMap()
        val loadedWorkouts = if (permMap[RecordTypeCode.EXERCISE_SESSION.permissionName] == HealthPermissionState.GRANTED) {
            withContext(dispatchers.io) {
                runCatching {
                    healthCacheRepository.getRecentRecords(RecordTypeCode.EXERCISE_SESSION, 25).mapNotNull { row ->
                        val p = runCatching { RecordPayloadCodec.decode(ExerciseSessionPayload.serializer(), row.payloadJson) }.getOrNull()
                            ?: return@mapNotNull null
                        val durMs = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)
                        val srpe = p.rateOfPerceivedExertion?.takeIf { it in 0f..10f }?.let { "sRPE ${((durMs / 60_000.0) * it).roundToInt()} AU" }
                        WorkoutListItemUi(
                            recordId = row.recordId,
                            title = p.title?.takeIf(String::isNotBlank) ?: "Workout",
                            subtitle = formatDateTime(row.startTimeEpochMs, zoneId),
                            durationLabel = formatExerciseDuration(durMs),
                            hasRoute = p.routeStatus == ExerciseRouteStatus.DATA && p.routePoints.size >= 2,
                            srpeLabel = srpe,
                        )
                    }
                }.getOrDefault(emptyList())
            }
        } else emptyList()
        val loadedPlanned = if (permMap[RecordTypeCode.PLANNED_EXERCISE_SESSION.permissionName] == HealthPermissionState.GRANTED) {
            withContext(dispatchers.io) {
                runCatching {
                    healthCacheRepository.getRecentRecords(RecordTypeCode.PLANNED_EXERCISE_SESSION, 10).mapNotNull { row ->
                        val p = runCatching { RecordPayloadCodec.decode(PlannedExerciseSessionPayload.serializer(), row.payloadJson) }.getOrNull()
                            ?: return@mapNotNull null
                        PlannedWorkoutItemUi(
                            recordId = row.recordId,
                            title = p.title?.takeIf(String::isNotBlank) ?: "Planned workout",
                            scheduleLabel = formatDateTime(row.startTimeEpochMs, zoneId),
                            blockCount = p.blocks.size,
                        )
                    }
                }.getOrDefault(emptyList())
            }
        } else emptyList()
        recentWorkouts = loadedWorkouts
        plannedWorkouts = loadedPlanned
        insightCacheHolder.workoutsKey = workoutsKey
    }

    LaunchedEffect(internalDeepLink) {
        val deepLink = internalDeepLink ?: return@LaunchedEffect
        // Wait for NavHost to attach its graph and start destination before navigating.
        navController.currentBackStackEntryFlow.first()
        when (deepLink) {
            HealthDeepLink.TodayTrack -> {
                navController.navigate(HealthRoutes.TODAY) {
                    popUpTo(HealthRoutes.TODAY) { inclusive = false }
                    launchSingleTop = true
                    restoreState = true
                }
                trackFocusToken += 1
            }

            is HealthDeepLink.WorkoutDetail -> {
                navController.navigate(HealthRoutes.workout(deepLink.recordId)) {
                    launchSingleTop = true
                }
            }
        }
        onInternalDeepLinkHandled()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val topLevelRoutes = remember { HealthTab.entries.map { it.route }.toSet() }
    val showBottomBar = currentRoute in topLevelRoutes
    val selectedRoute = currentRoute ?: HealthRoutes.TODAY

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                BottomPillNav(
                    selectedRoute = selectedRoute,
                    onSelectTab = { tab ->
                        if (tab.route != selectedRoute) {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HealthRoutes.TODAY,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth / 10 },
                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                ) + fadeIn(animationSpec = tween(durationMillis = 160))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { fullWidth -> -fullWidth / 12 },
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                ) + fadeOut(animationSpec = tween(durationMillis = 130))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { fullWidth -> -fullWidth / 12 },
                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                ) + fadeIn(animationSpec = tween(durationMillis = 160))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { fullWidth -> fullWidth / 10 },
                    animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                ) + fadeOut(animationSpec = tween(durationMillis = 130))
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(HealthRoutes.TODAY) {
                TodayScreen(
                    state = todayState,
                    onToggleEdit = todayViewModel::toggleEditMode,
                    onTogglePinned = todayViewModel::togglePinned,
                    onToggleFocusBox = todayViewModel::toggleFocusBox,
                    onRemoveFocusBox = todayViewModel::removeFocusBox,
                    onMoveFocusBox = todayViewModel::moveFocusBox,
                    onReplaceFocusLayout = todayViewModel::replaceFocusLayout,
                    onOpenWorkoutDetail = { recordId ->
                        navController.navigate(HealthRoutes.workout(recordId))
                    },
                    onOpenMetricRoute = { metric ->
                        if (metric.dataState == TodayMetricDataState.PERMISSION_DENIED ||
                            metric.dataState == TodayMetricDataState.PERMISSION_UNAVAILABLE
                        ) {
                            false
                        } else {
                            val route = richRouteForRecordType(metric.definition.recordType)
                            if (route != null) {
                                navController.navigate(route)
                                true
                            } else {
                                false
                            }
                        }
                    },
                    onOpenTrackRow = { row ->
                        when (row.kind) {
                            TodayTrackKind.SLEEP -> navController.navigate(HealthRoutes.EXPLORE_SLEEP)
                            TodayTrackKind.WORKOUT -> {
                                if (!row.recordId.isNullOrBlank()) {
                                    navController.navigate(HealthRoutes.workout(row.recordId))
                                } else {
                                    navController.navigate(HealthRoutes.EXPLORE_WORKOUTS)
                                }
                            }
                            TodayTrackKind.PLANNED_WORKOUT -> navController.navigate(HealthRoutes.EXPLORE_WORKOUTS)
                            TodayTrackKind.SUMMARY,
                            TodayTrackKind.ROUTINE_TARGET,
                            -> {
                                val exactRoute = row.metricKey
                                    ?.let { TodayMetricCatalog.definition(it)?.recordType }
                                    ?.let(::richRouteForRecordType)
                                val route = exactRoute ?: HealthRoutes.metricTrend(SeriesKind.STEPS.name)
                                navController.navigate(route)
                            }
                        }
                    },
                    insightSnapshot = insightSnapshot,
                    onOpenSleep = { navController.navigate(HealthRoutes.EXPLORE_SLEEP) },
                    onOpenSleepRecovery = { navController.navigate(HealthRoutes.EXPLORE_SLEEP_RECOVERY) },
                    onOpenWorkouts = { navController.navigate(HealthRoutes.EXPLORE_WORKOUTS) },
                    availableSources = availableSources,
                    sourceFilter = sourceFilter,
                    onSelectSourceFilter = onSelectSourceFilter,
                    isRefreshing = isSyncing,
                    onRefresh = {
                        onRequestSync()
                        todayViewModel.refresh()
                    },
                    onSelectDate = todayViewModel::selectDate,
                    onBackToToday = todayViewModel::backToToday,
                    onOpenExplore = {
                        navController.navigate(HealthRoutes.EXPLORE) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenSources = {
                        navController.navigate(HealthRoutes.YOU) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    trackFocusToken = trackFocusToken,
                    onTrackFocusHandled = { handledToken ->
                        if (trackFocusToken == handledToken) {
                            trackFocusToken = 0
                        }
                    },
                )
            }
            composable(HealthRoutes.EXPLORE) {
                val exploreViewModel: ExploreViewModel = viewModel(
                    key = "explore_view_model",
                    factory = ExploreViewModel.factory(
                        healthCacheRepository = healthCacheRepository,
                        permissionStateRepository = permissionStateRepository,
                        syncChangeNotifier = syncChangeNotifier,
                        dispatchers = dispatchers,
                        zoneId = zoneId,
                        clockEpochMs = clockEpochMs,
                    ),
                )
                val exploreState by exploreViewModel.uiState.collectAsStateWithLifecycle()
                ExploreScreen(
                    state = exploreState,
                    onSelectMetric = exploreViewModel::openMetricDetail,
                    onDismissDetail = exploreViewModel::dismissDetail,
                    onRequestPermissions = onRequestPermissions,
                    onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                    insightSnapshot = insightSnapshot,
                    onOpenSleepRecovery = { navController.navigate(HealthRoutes.EXPLORE_SLEEP_RECOVERY) },
                    onOpenWorkouts = { navController.navigate(HealthRoutes.EXPLORE_WORKOUTS) },
                    onOpenBodyClinical = { navController.navigate(HealthRoutes.EXPLORE_BODY_CLINICAL) },
                    onOpenVitals = { navController.navigate(HealthRoutes.EXPLORE_VITALS) },
                    onOpenHeartRate = { navController.navigate(HealthRoutes.EXPLORE_HEART_RATE) },
                    onOpenSleep = { navController.navigate(HealthRoutes.EXPLORE_SLEEP) },
                    onOpenSeries = { kind -> navController.navigate(HealthRoutes.metricTrend(kind.name)) },
                    onOpenRichMetric = { type ->
                        val route = richRouteForRecordType(type)
                        if (route != null) {
                            navController.navigate(route)
                            true
                        } else {
                            false
                        }
                    },
                    availableSources = availableSources,
                    sourceFilter = sourceFilter,
                    onSelectSourceFilter = onSelectSourceFilter,
                )
            }
            composable(HealthRoutes.EXPLORE_VITALS) {
                VitalsHubScreen(
                    timeSeriesLoader = timeSeriesLoader,
                    dispatchers = dispatchers,
                    onOpenSeries = { kind -> navController.navigate(HealthRoutes.metricTrend(kind.name)) },
                    onBack = { navController.popBackStack() },
                    sourceFilterKey = sourceFilter,
                    sourceFilterContent = sharedSourceFilterBar,
                )
            }
            composable(HealthRoutes.EXPLORE_HEART_RATE) {
                HeartRateDetailScreen(
                    timeSeriesLoader = timeSeriesLoader,
                    profile = userProfile,
                    dispatchers = dispatchers,
                    onBack = { navController.popBackStack() },
                    zoneId = zoneId,
                    sourceFilterKey = sourceFilter,
                    sourceFilterContent = sharedSourceFilterBar,
                )
            }
            composable(HealthRoutes.EXPLORE_SLEEP) {
                SleepDetailScreen(
                    timeSeriesLoader = timeSeriesLoader,
                    dispatchers = dispatchers,
                    onBack = { navController.popBackStack() },
                    zoneId = zoneId,
                    insightSnapshot = insightSnapshot,
                    ruSatedCheckInRepository = ruSatedCheckInRepository,
                    clockEpochMs = clockEpochMs,
                    sourceFilterKey = sourceFilter,
                    sourceFilterContent = sharedSourceFilterBar,
                )
            }
            composable(
                route = HealthRoutes.METRIC_TREND_PATTERN,
                arguments = listOf(
                    navArgument(HealthRoutes.ARG_SERIES_KIND) {
                        type = NavType.StringType
                    },
                ),
            ) { entry ->
                val kind = SeriesKind.fromName(entry.arguments?.getString(HealthRoutes.ARG_SERIES_KIND))
                    ?: SeriesKind.RESPIRATORY_RATE
                MetricTrendDetailScreen(
                    kind = kind,
                    timeSeriesLoader = timeSeriesLoader,
                    dispatchers = dispatchers,
                    onBack = { navController.popBackStack() },
                    sourceFilterKey = sourceFilter,
                    sourceFilterContent = sharedSourceFilterBar,
                )
            }
            composable(HealthRoutes.EXPLORE_SLEEP_RECOVERY) {
                SleepRecoveryCardioScreen(
                    snapshot = insightSnapshot,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(HealthRoutes.EXPLORE_WORKOUTS) {
                WorkoutsOverviewScreen(
                    snapshot = insightSnapshot,
                    recentWorkouts = recentWorkouts,
                    plannedWorkouts = plannedWorkouts,
                    onBack = { navController.popBackStack() },
                    onOpenWorkout = { recordId -> navController.navigate(HealthRoutes.workout(recordId)) },
                    timeSeriesLoader = timeSeriesLoader,
                    dispatchers = dispatchers,
                    sourceFilterKey = sourceFilter,
                    sourceFilterContent = sharedSourceFilterBar,
                )
            }
            composable(HealthRoutes.EXPLORE_BODY_CLINICAL) {
                BodyClinicalScreen(
                    snapshot = insightSnapshot,
                    profile = userProfile,
                    onToggleCycle = { enabled ->
                        hostScope.launch {
                            appStateRepository.saveLocalUserProfile(userProfile.copy(cycleVaultEnabled = enabled), clockEpochMs())
                        }
                    },
                    onToggleNutrition = { enabled ->
                        hostScope.launch {
                            appStateRepository.saveLocalUserProfile(userProfile.copy(nutritionVaultEnabled = enabled), clockEpochMs())
                        }
                    },
                    onToggleFhir = { enabled ->
                        hostScope.launch {
                            appStateRepository.saveLocalUserProfile(userProfile.copy(fhirVaultEnabled = enabled), clockEpochMs())
                        }
                    },
                    onBack = { navController.popBackStack() },
                    timeSeriesLoader = timeSeriesLoader,
                    dispatchers = dispatchers,
                    onOpenSeries = { kind -> navController.navigate(HealthRoutes.metricTrend(kind.name)) },
                    sourceFilterKey = sourceFilter,
                    sourceFilterContent = sharedSourceFilterBar,
                )
            }
            composable(HealthRoutes.YOU) {
                val context = LocalContext.current
                val youViewModel: YouViewModel = viewModel(
                    key = "you_view_model",
                    factory = YouViewModel.factory(
                        healthCacheRepository = healthCacheRepository,
                        permissionStateRepository = permissionStateRepository,
                        appStateRepository = appStateRepository,
                        dispatchers = dispatchers,
                        clockEpochMs = clockEpochMs,
                        zoneId = zoneId,
                    ),
                )
                val youState by youViewModel.uiState.collectAsStateWithLifecycle()
                val jsonExportLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json"),
                ) { uri ->
                    if (uri != null) {
                        hostScope.launch {
                            val result = runCatching {
                                val text = youViewModel.buildExportJson()
                                withContext(dispatchers.io) {
                                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                                }
                            }
                            youViewModel.setExportStatus(
                                if (result.isSuccess) "Saved offline JSON export." else "Could not write JSON file.",
                            )
                        }
                    }
                }
                val csvExportLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("text/csv"),
                ) { uri ->
                    if (uri != null) {
                        hostScope.launch {
                            val result = runCatching {
                                val text = youViewModel.buildExportCsv()
                                withContext(dispatchers.io) {
                                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                                }
                            }
                            youViewModel.setExportStatus(
                                if (result.isSuccess) "Saved offline CSV export." else "Could not write CSV file.",
                            )
                        }
                    }
                }
                YouScreen(
                    state = youState,
                    onSelectSeed = youViewModel::setThemeSeed,
                    onSetDynamicColor = youViewModel::setDynamicColor,
                    onSetThemeMode = youViewModel::setThemeMode,
                    onAdjustAge = youViewModel::adjustAge,
                    onSetBiologicalSex = youViewModel::setBiologicalSex,
                    onSetDiabetesContext = youViewModel::setDiabetesContext,
                    onAdjustStepsTarget = youViewModel::adjustStepsTarget,
                    onAdjustBedtimeHour = youViewModel::adjustBedtimeHour,
                    onExportJson = { jsonExportLauncher.launch("health-plus-plus-export.json") },
                    onExportCsv = { csvExportLauncher.launch("health-plus-plus-export.csv") },
                    onOpenDiagnostics = {
                        navController.navigate(HealthRoutes.SYNC_DIAGNOSTICS)
                    },
                    onReopenOnboarding = onReopenOnboarding,
                    onOpenRationale = onOpenRationale,
                    onSetShowRoughEstimates = youViewModel::setShowRoughEstimates,
                    onAdjustWaistCm = youViewModel::adjustWaistCm,
                    onAdjustHuntActivityIndex = youViewModel::adjustHuntActivityIndex,
                    sourceFilter = sourceFilter,
                    onSelectSourceFilter = onSelectSourceFilter,
                )
            }
            composable(HealthRoutes.SYNC_DIAGNOSTICS) {
                diagnosticsContent {
                    if (!navController.popBackStack()) {
                        navController.navigate(HealthRoutes.YOU)
                    }
                }
            }
            composable(
                route = HealthRoutes.WORKOUT_PATTERN,
                arguments = listOf(
                    navArgument(HealthRoutes.ARG_RECORD_ID) {
                        type = NavType.StringType
                    },
                ),
            ) { entry ->
                // Navigation decodes path arguments once when resolving the route pattern
                // (`HealthRoutes.workout` percent-encodes the segment). Decoding again would
                // corrupt record IDs containing literal `%` or `+`.
                val recordId = entry.arguments
                    ?.getString(HealthRoutes.ARG_RECORD_ID)
                    ?.takeIf { it.isNotEmpty() }
                if (recordId == null) {
                    WorkoutDetailScreen(
                        state = WorkoutDetailUiState.NotFound,
                        onBack = { navController.popBackStack() },
                    )
                } else {
                    val workoutViewModel: WorkoutDetailViewModel = viewModel(
                        key = "workout_detail_$recordId",
                        factory = WorkoutDetailViewModel.factory(
                            recordId = recordId,
                            healthCacheRepository = healthCacheRepository,
                            permissionStateRepository = permissionStateRepository,
                            dispatchers = dispatchers,
                            zoneId = zoneId,
                            userProfile = userProfile,
                        ),
                    )
                    val workoutState by workoutViewModel.uiState.collectAsStateWithLifecycle()
                    WorkoutDetailScreen(
                        state = workoutState,
                        onBack = { navController.popBackStack() },
                        onRetry = workoutViewModel::retry,
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomPillNav(
    selectedRoute: String,
    onSelectTab: (HealthTab) -> Unit,
) {
    val colors = LocalHealthColors.current
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.borderSubtle),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HealthTab.entries.forEach { tab ->
                    val selected = selectedRoute == tab.route
                    val contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        colors.inkSecondary
                    }
                    Column(
                        modifier = Modifier
                            .testTag("bottom_tab_${tab.name.lowercase()}")
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Tab) { onSelectTab(tab) }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                )
                                .padding(horizontal = 18.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tabIcon(tab),
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onBackground else colors.inkSecondary,
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: HealthTab): ImageVector = when (tab) {
    HealthTab.TODAY -> ImageVector.Builder(
        name = "NavToday",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3f, 10.5f)
            lineTo(12f, 3f)
            lineTo(21f, 10.5f)
            moveTo(5.5f, 9.5f)
            verticalLineTo(19f)
            curveTo(5.5f, 20.1f, 6.4f, 21f, 7.5f, 21f)
            horizontalLineTo(16.5f)
            curveTo(17.6f, 21f, 18.5f, 20.1f, 18.5f, 19f)
            verticalLineTo(9.5f)
        }
    }.build()

    HealthTab.EXPLORE -> ImageVector.Builder(
        name = "NavExplore",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            // Clean 4-tile grid icon
            moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
            moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
            moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
            moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
        }
    }.build()

    HealthTab.YOU -> ImageVector.Builder(
        name = "NavYou",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            // Head circle
            moveTo(12f, 4.5f)
            arcToRelative(3.5f, 3.5f, 0f, true, false, 0.01f, 0f)
            close()
            // Shoulders arc
            moveTo(5f, 20f)
            curveTo(5f, 15.8f, 8.1f, 13.5f, 12f, 13.5f)
            curveTo(15.9f, 13.5f, 19f, 15.8f, 19f, 20f)
        }
    }.build()
}

@Composable
private fun DiagnosticsFallback(onBack: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HealthSpacing.CompactHorizontalMargin, vertical = HealthSpacing.Space5),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
        ) {
            TextButton(onClick = onBack) {
                Text("‹ Back")
            }
            Text(
                text = "Sync Diagnostics",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

private data class CoreProfileKey(
    val ageYears: Int?,
    val biologicalSex: BiologicalSex?,
    val measuredHrMaxBpm: Int?,
    val diabetesContext: Boolean,
)

private data class InsightCacheKey(
    val syncVersion: Int,
    val permSignature: List<Pair<String, HealthPermissionState>>,
    val coreProfile: CoreProfileKey,
    val localDate: LocalDate,
    val sourceFilter: SourceFilterPreference,
)

private class InsightCacheHolder {
    var key: InsightCacheKey? = null
    var baseSnapshot: Epic2InsightSnapshot? = null
    var workoutsKey: Pair<Int, List<Pair<String, HealthPermissionState>>>? = null
}
