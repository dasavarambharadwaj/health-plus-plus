package io.github.dasavarambharadwaj.healthplusplus.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayScreen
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
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DefaultDispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeNotifier
import kotlinx.coroutines.flow.first
import java.time.ZoneId

enum class HealthTab(
    val route: String,
    val label: String,
) {
    TODAY(HealthRoutes.TODAY, "Today"),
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

    LaunchedEffect(userProfile, isSyncing) {
        insightSnapshot = withContext(dispatchers.default) {
            runCatching { insightCoordinator.evaluate(userProfile) }.getOrNull()
        }
        val loadedWorkouts = withContext(dispatchers.io) {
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
        val loadedPlanned = withContext(dispatchers.io) {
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
        recentWorkouts = loadedWorkouts
        plannedWorkouts = loadedPlanned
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
    val showBottomBar = currentRoute == null || currentRoute in topLevelRoutes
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
                )
            }
            composable(HealthRoutes.EXPLORE_VITALS) {
                VitalsHubScreen(
                    timeSeriesLoader = timeSeriesLoader,
                    dispatchers = dispatchers,
                    onOpenSeries = { kind -> navController.navigate(HealthRoutes.metricTrend(kind.name)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(HealthRoutes.EXPLORE_HEART_RATE) {
                HeartRateDetailScreen(
                    timeSeriesLoader = timeSeriesLoader,
                    profile = userProfile,
                    dispatchers = dispatchers,
                    onBack = { navController.popBackStack() },
                    zoneId = zoneId,
                )
            }
            composable(HealthRoutes.EXPLORE_SLEEP) {
                SleepDetailScreen(
                    timeSeriesLoader = timeSeriesLoader,
                    dispatchers = dispatchers,
                    onBack = { navController.popBackStack() },
                    zoneId = zoneId,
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
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HealthTab.entries.forEach { tab ->
                    val selected = selectedRoute == tab.route
                    Box(
                        modifier = Modifier
                            .testTag("bottom_tab_${tab.label.lowercase()}")
                            .clip(RoundedCornerShape(percent = 50))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                            )
                            .clickable(role = Role.Tab) { onSelectTab(tab) }
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                colors.inkSecondary
                            },
                        )
                    }
                }
            }
        }
    }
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
