package io.github.dasavarambharadwaj.healthplusplus

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.dasavarambharadwaj.healthplusplus.diagnostics.SyncDiagnosticsScreen
import io.github.dasavarambharadwaj.healthplusplus.diagnostics.SyncDiagnosticsViewModel
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeMode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemePreference
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthDeepLink
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthDeepLinks
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthNavHost
import io.github.dasavarambharadwaj.healthplusplus.onboarding.BatteryOptimizationHelper
import io.github.dasavarambharadwaj.healthplusplus.onboarding.OnboardingScreen
import io.github.dasavarambharadwaj.healthplusplus.onboarding.OnboardingViewModel
import io.github.dasavarambharadwaj.healthplusplus.theme.HealthPlusPlusThemeFromPreference
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: OnboardingViewModel
    private lateinit var diagnosticsViewModel: SyncDiagnosticsViewModel
    private lateinit var permissionLauncher: ActivityResultLauncher<Set<String>>
    private var pendingDeepLink by mutableStateOf<HealthDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as HealthPlusPlusApp).container
        if (savedInstanceState == null) {
            consumeInternalDeepLink(intent)
        }

        val onboardingFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return OnboardingViewModel(
                    permissionGateway = container.healthPermissionGateway,
                    permissionStateRepository = container.permissionStateRepository,
                    appStateRepository = container.appStateRepository,
                    syncTrigger = container.syncTrigger,
                    dispatchers = container.dispatchers,
                ) as T
            }
        }
        viewModel = ViewModelProvider(this, onboardingFactory)[OnboardingViewModel::class.java]

        val diagnosticsFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SyncDiagnosticsViewModel(
                    healthCacheRepository = container.healthCacheRepository,
                    permissionStateRepository = container.permissionStateRepository,
                    syncStateStore = container.appStateSyncStore,
                    guardSnapshotFlow = container.healthConnectGuard.snapshot,
                    isSyncingFlow = container.deltaSyncEngine.isSyncing,
                    syncChangeNotifier = container.syncChangeNotifier,
                    syncTrigger = container.syncTrigger,
                    dispatchers = container.dispatchers,
                ) as T
            }
        }
        diagnosticsViewModel =
            ViewModelProvider(this, diagnosticsFactory)[SyncDiagnosticsViewModel::class.java]

        permissionLauncher = registerForActivityResult(
            container.healthPermissionGateway.createPermissionRequestContract(),
        ) { granted ->
            viewModel.onPermissionResult(granted)
        }

        enableEdgeToEdge()
        setContent {
            val loadedTheme by container.appStateRepository
                .observeThemePreference()
                .collectAsStateWithLifecycle(initialValue = null)
            val themePreference = loadedTheme ?: return@setContent
            val isDark = when (themePreference.mode) {
                StoredThemeMode.SYSTEM -> isSystemInDarkTheme()
                StoredThemeMode.LIGHT -> false
                StoredThemeMode.DARK, StoredThemeMode.AMOLED -> true
            }
            val isAmoled = themePreference.mode == StoredThemeMode.AMOLED
            LaunchedEffect(isDark, isAmoled) {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
                val bg = when {
                    isAmoled -> AndroidColor.BLACK
                    isDark -> AndroidColor.parseColor("#0E1011")
                    else -> AndroidColor.parseColor("#F6F7F9")
                }
                window.setBackgroundDrawable(ColorDrawable(bg))
            }
            HealthPlusPlusThemeFromPreference(preference = themePreference) {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                if (uiState.hasCompletedOnboarding) {
                    val isSyncing by container.deltaSyncEngine.isSyncing.collectAsStateWithLifecycle()
                    HealthNavHost(
                        healthCacheRepository = container.healthCacheRepository,
                        permissionStateRepository = container.permissionStateRepository,
                        appStateRepository = container.appStateRepository,
                        ruSatedCheckInRepository = container.ruSatedCheckInRepository,
                        syncChangeNotifier = container.syncChangeNotifier,
                        isSyncing = isSyncing,
                        onRequestSync = {
                            lifecycleScope.launch {
                                container.syncTrigger.requestSync(SyncReason.MANUAL_REFRESH)
                            }
                        },
                        dispatchers = container.dispatchers,
                        onOpenRationale = ::openRationaleActivity,
                        onReopenOnboarding = viewModel::reopenOnboarding,
                        onRequestPermissions = { permissions ->
                            if (permissions.isNotEmpty()) {
                                permissionLauncher.launch(permissions)
                            }
                        },
                        onOpenHealthConnectSettings = {
                            openHealthConnectSettings(container)
                        },
                        diagnosticsContent = { onBack ->
                            val diagnosticsState by diagnosticsViewModel.uiState.collectAsStateWithLifecycle()
                            SyncDiagnosticsScreen(
                                state = diagnosticsState,
                                onSyncNow = diagnosticsViewModel::syncNow,
                                onRefresh = diagnosticsViewModel::refresh,
                                onReopenOnboarding = viewModel::reopenOnboarding,
                                onOpenRationale = ::openRationaleActivity,
                                onBack = onBack,
                            )
                        },
                        internalDeepLink = pendingDeepLink,
                        onInternalDeepLinkHandled = { pendingDeepLink = null },
                    )
                } else {
                    OnboardingScreen(
                        state = uiState,
                        onOpenRationale = ::openRationaleActivity,
                        onOpenHealthConnectSettings = {
                            openHealthConnectSettings(container)
                        },
                        onRequestPermissions = { permissions ->
                            if (permissions.isNotEmpty()) {
                                permissionLauncher.launch(permissions)
                            }
                        },
                        onRequestAllAvailableRecords = {
                            val permissions = viewModel.allRequestableRecordPermissions()
                            if (permissions.isNotEmpty()) {
                                permissionLauncher.launch(permissions)
                            }
                        },
                        onOpenBatterySettings = {
                            val result = BatteryOptimizationHelper.openBatterySettings(this)
                            viewModel.onBatterySettingsResult(
                                result = result,
                                isIgnoringBatteryOptimizations =
                                    BatteryOptimizationHelper.isIgnoringBatteryOptimizations(this),
                            )
                        },
                        onRefresh = {
                            viewModel.refreshState(
                                isIgnoringBatteryOptimizations =
                                    BatteryOptimizationHelper.isIgnoringBatteryOptimizations(this),
                            )
                        },
                        onEnterApp = viewModel::enterApp,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeInternalDeepLink(intent)
    }

    private fun consumeInternalDeepLink(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val parsed = HealthDeepLinks.parse(intent.dataString)
        if (parsed != null) {
            pendingDeepLink = parsed
        }
    }

    override fun onStart() {
        super.onStart()
        val container = (application as HealthPlusPlusApp).container
        lifecycleScope.launch {
            if (container.appStateRepository.hasCompletedOnboarding()) {
                container.syncTrigger.requestSync(SyncReason.APP_OPEN)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) {
            viewModel.refreshState(
                isIgnoringBatteryOptimizations =
                    BatteryOptimizationHelper.isIgnoringBatteryOptimizations(this),
            )
        }
        if (::diagnosticsViewModel.isInitialized) {
            diagnosticsViewModel.refresh()
        }
    }

    private fun openRationaleActivity() {
        startActivity(Intent(this, PermissionsRationaleActivity::class.java))
    }

    private fun openHealthConnectSettings(container: AppContainer) {
        val settingsIntent = container.healthPermissionGateway.createHealthConnectSettingsIntent()
        try {
            startActivity(settingsIntent)
        } catch (_: ActivityNotFoundException) {
            val fallback = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName"),
            )
            try {
                startActivity(fallback)
            } catch (_: ActivityNotFoundException) {
                // Device lacks both Health Connect settings and app details handler.
            }
        }
    }
}
