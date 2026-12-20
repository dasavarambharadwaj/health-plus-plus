package io.github.dasavarambharadwaj.healthplusplus

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dasavarambharadwaj.healthplusplus.designsystem.theme.HealthPlusPlusTheme
import io.github.dasavarambharadwaj.healthplusplus.onboarding.AppReadyPlaceholderScreen
import io.github.dasavarambharadwaj.healthplusplus.onboarding.BatteryOptimizationHelper
import io.github.dasavarambharadwaj.healthplusplus.onboarding.OnboardingScreen
import io.github.dasavarambharadwaj.healthplusplus.onboarding.OnboardingViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: OnboardingViewModel
    private lateinit var permissionLauncher: ActivityResultLauncher<Set<String>>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as HealthPlusPlusApp).container

        val factory = object : ViewModelProvider.Factory {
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
        viewModel = ViewModelProvider(this, factory)[OnboardingViewModel::class.java]

        permissionLauncher = registerForActivityResult(
            container.healthPermissionGateway.createPermissionRequestContract(),
        ) { granted ->
            viewModel.onPermissionResult(granted)
        }

        enableEdgeToEdge()
        setContent {
            HealthPlusPlusTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                if (uiState.hasCompletedOnboarding) {
                    AppReadyPlaceholderScreen(
                        state = uiState,
                        onReopenOnboarding = viewModel::reopenOnboarding,
                        onOpenRationale = ::openRationaleActivity,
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

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) {
            viewModel.refreshState(
                isIgnoringBatteryOptimizations =
                    BatteryOptimizationHelper.isIgnoringBatteryOptimizations(this),
            )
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
