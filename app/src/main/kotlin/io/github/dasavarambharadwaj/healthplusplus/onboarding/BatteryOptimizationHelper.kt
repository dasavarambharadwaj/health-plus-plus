package io.github.dasavarambharadwaj.healthplusplus.onboarding

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

/**
 * Ordered battery-unrestricted settings launch steps (`E01-REQ-04b`).
 */
enum class BatteryLaunchStep {
    REQUEST_IGNORE_OPTIMIZATIONS,
    BATTERY_OPTIMIZATION_SETTINGS,
    APPLICATION_DETAILS_SETTINGS,
}

enum class BatteryLaunchResult {
    LAUNCHED_DIRECT_REQUEST,
    LAUNCHED_BATTERY_SETTINGS,
    LAUNCHED_APP_DETAILS,
    UNAVAILABLE,
}

/**
 * Launches battery-unrestricted settings using pure fallback orchestration so OEM ROMs
 * (including Samsung One UI) that block or omit direct optimization intents degrade cleanly
 * to battery settings or `ACTION_APPLICATION_DETAILS_SETTINGS`.
 */
object BatteryOptimizationHelper {

    internal val fallbackOrder: List<BatteryLaunchStep> = listOf(
        BatteryLaunchStep.REQUEST_IGNORE_OPTIMIZATIONS,
        BatteryLaunchStep.BATTERY_OPTIMIZATION_SETTINGS,
        BatteryLaunchStep.APPLICATION_DETAILS_SETTINGS,
    )

    internal fun launchWithFallback(
        attempt: (BatteryLaunchStep) -> Boolean,
    ): BatteryLaunchResult {
        for (step in fallbackOrder) {
            if (attempt(step)) {
                return when (step) {
                    BatteryLaunchStep.REQUEST_IGNORE_OPTIMIZATIONS ->
                        BatteryLaunchResult.LAUNCHED_DIRECT_REQUEST
                    BatteryLaunchStep.BATTERY_OPTIMIZATION_SETTINGS ->
                        BatteryLaunchResult.LAUNCHED_BATTERY_SETTINGS
                    BatteryLaunchStep.APPLICATION_DETAILS_SETTINGS ->
                        BatteryLaunchResult.LAUNCHED_APP_DETAILS
                }
            }
        }
        return BatteryLaunchResult.UNAVAILABLE
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openBatterySettings(context: Context): BatteryLaunchResult {
        val packageName = context.packageName
        return launchWithFallback { step ->
            val intent = when (step) {
                BatteryLaunchStep.REQUEST_IGNORE_OPTIMIZATIONS -> Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName"),
                )
                BatteryLaunchStep.BATTERY_OPTIMIZATION_SETTINGS -> Intent(
                    Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
                )
                BatteryLaunchStep.APPLICATION_DETAILS_SETTINGS -> Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName"),
                )
            }
            try {
                context.startActivity(intent)
                true
            } catch (_: ActivityNotFoundException) {
                false
            } catch (_: SecurityException) {
                false
            }
        }
    }
}
