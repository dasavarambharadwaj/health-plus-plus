package io.github.dasavarambharadwaj.healthplusplus

import io.github.dasavarambharadwaj.healthplusplus.onboarding.BatteryLaunchResult
import io.github.dasavarambharadwaj.healthplusplus.onboarding.BatteryLaunchStep
import io.github.dasavarambharadwaj.healthplusplus.onboarding.BatteryOptimizationHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryOptimizationHelperTest {

    @Test
    fun launchesDirectRequestWhenSupported() {
        val attempted = mutableListOf<BatteryLaunchStep>()
        val result = BatteryOptimizationHelper.launchWithFallback { step ->
            attempted += step
            true
        }
        assertEquals(BatteryLaunchResult.LAUNCHED_DIRECT_REQUEST, result)
        assertEquals(listOf(BatteryLaunchStep.REQUEST_IGNORE_OPTIMIZATIONS), attempted)
    }

    @Test
    fun fallsBackToBatterySettingsWhenDirectRequestNotFound() {
        val attempted = mutableListOf<BatteryLaunchStep>()
        val result = BatteryOptimizationHelper.launchWithFallback { step ->
            attempted += step
            step != BatteryLaunchStep.REQUEST_IGNORE_OPTIMIZATIONS
        }
        assertEquals(BatteryLaunchResult.LAUNCHED_BATTERY_SETTINGS, result)
        assertEquals(
            listOf(
                BatteryLaunchStep.REQUEST_IGNORE_OPTIMIZATIONS,
                BatteryLaunchStep.BATTERY_OPTIMIZATION_SETTINGS,
            ),
            attempted,
        )
    }

    @Test
    fun fallsBackToAppDetailsWhenBothBatteryIntentsFail() {
        val attempted = mutableListOf<BatteryLaunchStep>()
        val result = BatteryOptimizationHelper.launchWithFallback { step ->
            attempted += step
            step == BatteryLaunchStep.APPLICATION_DETAILS_SETTINGS
        }
        assertEquals(BatteryLaunchResult.LAUNCHED_APP_DETAILS, result)
        assertEquals(BatteryOptimizationHelper.fallbackOrder, attempted)
    }

    @Test
    fun returnsUnavailableWhenAllSettingsIntentsMissing() {
        val result = BatteryOptimizationHelper.launchWithFallback { false }
        assertEquals(BatteryLaunchResult.UNAVAILABLE, result)
    }
}
