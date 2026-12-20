package io.github.dasavarambharadwaj.healthplusplus.healthdata

import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardOperation
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectGuard
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.InMemoryGuardStateStore
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class HealthConnectGuardTest {

    @Test
    fun climbsBackoffLadderOnQuotaErrorsShortCircuitsAndResetsOnSuccess() = runTest {
        var nowMs = 1_000_000L
        val store = InMemoryGuardStateStore()
        val logs = mutableListOf<String>()
        val guard = HealthConnectGuard(
            minCallSpacingMs = 0L,
            stateStore = store,
            clockEpochMs = { nowMs },
            platformRateLimitCheck = { false },
            logger = logs::add,
        )

        val expectedBackoffs = listOf(60_000L, 120_000L, 300_000L, 900_000L, 900_000L)
        for ((index, expectedMs) in expectedBackoffs.withIndex()) {
            val res = guard.execute(GuardOperation.GET_CHANGES) {
                throw RuntimeException(
                    "outer",
                    IllegalStateException("API call quota exceeded"),
                )
            }
            assertEquals(HealthDataResult.Failure(HealthDataError.RateLimited), res)
            val snap = guard.snapshot.value
            val expectedStep = (index + 1).coerceAtMost(4)
            assertEquals(expectedStep, snap.backoffStep)
            assertEquals(nowMs + expectedMs, snap.backoffUntilEpochMs)
            assertTrue(snap.isBackedOffAt(nowMs))

            // Short-circuit while backed off: block is not invoked and call count does not rise.
            var called = false
            val countBefore = snap.totalCalls
            val shortCircuit = guard.execute(GuardOperation.READ_RECORDS) {
                called = true
                "should-not-run"
            }
            assertFalse(called)
            assertEquals(HealthDataResult.Failure(HealthDataError.RateLimited), shortCircuit)
            assertEquals(countBefore, guard.snapshot.value.totalCalls)

            // Advance clock past backoff window for next failure test.
            nowMs += expectedMs + 1L
        }

        assertEquals(5L, guard.snapshot.value.rateLimitHits)
        assertEquals(5L, guard.snapshot.value.callCounts[GuardOperation.GET_CHANGES])

        // Non-rate-limit errors must NOT reset backoff step.
        val deniedRes = guard.execute(GuardOperation.READ_RECORD) {
            throw SecurityException("denied")
        }
        assertTrue(deniedRes is HealthDataResult.Failure && deniedRes.error is HealthDataError.PermissionDenied)
        assertEquals(4, guard.snapshot.value.backoffStep)

        // Next successful call resets backoff step and expiry to 0.
        val ok = guard.execute(GuardOperation.READ_RECORDS) { "ok" }
        assertEquals(HealthDataResult.Success("ok"), ok)
        assertEquals(0, guard.snapshot.value.backoffStep)
        assertEquals(0L, guard.snapshot.value.backoffUntilEpochMs)
        assertFalse(guard.snapshot.value.isBackedOffAt(nowMs))

        // Counters persist across a new guard instance (simulating process death).
        val restored = HealthConnectGuard(
            minCallSpacingMs = 0L,
            stateStore = store,
            clockEpochMs = { nowMs },
            platformRateLimitCheck = { false },
        )
        restored.ensureLoaded()
        assertEquals(7L, restored.snapshot.value.totalCalls)
        assertEquals(5L, restored.snapshot.value.rateLimitHits)
        assertEquals(5L, restored.snapshot.value.callCounts[GuardOperation.GET_CHANGES])
        assertEquals(1L, restored.snapshot.value.callCounts[GuardOperation.READ_RECORD])
        assertEquals(1L, restored.snapshot.value.callCounts[GuardOperation.READ_RECORDS])
        assertTrue(logs.none { it.contains("API call quota exceeded") })
    }

    @Test
    fun triggersBackoffViaInjectedApi34PlatformCheck() = runTest {
        class FakePlatformRateLimit : RuntimeException("opaque")
        var nowMs = 5_000L
        val guard = HealthConnectGuard(
            minCallSpacingMs = 0L,
            clockEpochMs = { nowMs },
            platformRateLimitCheck = { it is FakePlatformRateLimit },
        )

        val result = guard.execute(GuardOperation.AGGREGATE) {
            throw IllegalStateException("wrapper", FakePlatformRateLimit())
        }
        assertEquals(HealthDataResult.Failure(HealthDataError.RateLimited), result)
        assertEquals(1, guard.snapshot.value.backoffStep)
        assertEquals(nowMs + 60_000L, guard.snapshot.value.backoffUntilEpochMs)
    }

    @Test
    fun enforcesConcurrencyCapAndStartToStartPacing() = runTest {
        var fakeMonoMs = 0L
        val sleepDurations = mutableListOf<Long>()
        val startTimes = mutableListOf<Long>()
        val activeCount = AtomicInteger(0)
        val peakActive = AtomicInteger(0)

        val guard = HealthConnectGuard(
            maxConcurrency = 2,
            minCallSpacingMs = 150L,
            monotonicTimeMs = { fakeMonoMs },
            sleeper = { waitMs ->
                sleepDurations.add(waitMs)
                fakeMonoMs += waitMs
            },
            platformRateLimitCheck = { false },
        )

        coroutineScope {
            (1..5).map { idx ->
                async {
                    guard.execute(GuardOperation.READ_RECORDS) {
                        val nowActive = activeCount.incrementAndGet()
                        peakActive.updateAndGet { maxOf(it, nowActive) }
                        synchronized(startTimes) { startTimes.add(fakeMonoMs) }
                        delay(10L)
                        activeCount.decrementAndGet()
                        idx
                    }
                }
            }.awaitAll()
        }

        assertTrue("Expected peak concurrency <= 2, got ${peakActive.get()}", peakActive.get() <= 2)
        assertEquals(5L, guard.snapshot.value.totalCalls)
        assertEquals(4, sleepDurations.size)
        assertTrue(sleepDurations.all { it >= 150L })
        val sortedStarts = startTimes.sorted()
        for (i in 1 until sortedStarts.size) {
            assertTrue(
                "Expected >= 150ms start-to-start spacing: ${sortedStarts[i] - sortedStarts[i - 1]}",
                sortedStarts[i] - sortedStarts[i - 1] >= 150L,
            )
        }
    }

    @Test
    fun concurrentCallWaitingInPacerAbortsWhenAnotherCallTriggersBackoff() = runTest {
        var nowMs = 10_000L
        var monoMs = 0L
        val secondEnteredSleeper = CompletableDeferred<Unit>()
        val allowSecondWake = CompletableDeferred<Unit>()
        var secondCalledBlock = false
        val sleeperCalls = AtomicInteger(0)

        val guard = HealthConnectGuard(
            maxConcurrency = 2,
            minCallSpacingMs = 150L,
            clockEpochMs = { nowMs },
            monotonicTimeMs = { monoMs },
            sleeper = {
                if (sleeperCalls.incrementAndGet() == 1) {
                    secondEnteredSleeper.complete(Unit)
                    allowSecondWake.await()
                }
            },
            platformRateLimitCheck = { false },
        )

        coroutineScope {
            val first = async {
                guard.execute(GuardOperation.GET_CHANGES) {
                    secondEnteredSleeper.await()
                    throw IllegalStateException("API call quota exceeded")
                }
            }
            val second = async {
                guard.execute(GuardOperation.READ_RECORDS) {
                    secondCalledBlock = true
                    "should-not-run"
                }
            }
            val firstResult = first.await()
            assertEquals(HealthDataResult.Failure(HealthDataError.RateLimited), firstResult)
            allowSecondWake.complete(Unit)
            val secondResult = second.await()
            assertEquals(HealthDataResult.Failure(HealthDataError.RateLimited), secondResult)
        }

        assertFalse(secondCalledBlock)
        assertEquals(1L, guard.snapshot.value.totalCalls)
        assertEquals(1L, guard.snapshot.value.rateLimitHits)
    }
}
