package io.github.dasavarambharadwaj.healthplusplus.navigation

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreScreen
import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreViewModel
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayScreen
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayViewModel
import io.github.dasavarambharadwaj.healthplusplus.features.today.WorkoutDetailScreen
import io.github.dasavarambharadwaj.healthplusplus.features.today.WorkoutDetailUiModel
import io.github.dasavarambharadwaj.healthplusplus.features.today.WorkoutDetailUiState
import io.github.dasavarambharadwaj.healthplusplus.features.today.WorkoutDetailViewModel
import io.github.dasavarambharadwaj.healthplusplus.features.you.YouPlaceholderScreen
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
    var trackFocusToken by remember { mutableIntStateOf(0) }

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
                )
            }
            composable(HealthRoutes.YOU) {
                YouPlaceholderScreen(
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
