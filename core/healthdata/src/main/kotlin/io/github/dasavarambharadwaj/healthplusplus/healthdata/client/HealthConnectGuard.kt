package io.github.dasavarambharadwaj.healthplusplus.healthdata.client

import android.health.connect.HealthConnectException
import android.os.Build
import androidx.annotation.RequiresApi
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthLog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.classifyHealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.isRateLimitThrowable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.Serializable

/**
 * Every Health Connect call flows through [HealthConnectGuard] tagged with one of these operations
 * (`AD-7`, `E01-REQ-11b`).
 */
enum class GuardOperation {
    PROBE_FEATURES,
    GET_GRANTED_PERMISSIONS,
    GET_CHANGES_TOKEN,
    GET_CHANGES,
    READ_RECORDS,
    READ_RECORD,
    AGGREGATE,
}

/**
 * Persisted guard counters and rate-limit backoff state stored in `app_state.db` (`user_settings`,
 * key `sync_guard_state`, `AD-3`).
 */
@Serializable
data class GuardPersistedState(
    val callCounts: Map<String, Long> = emptyMap(),
    val rateLimitHits: Long = 0L,
    val backoffStep: Int = 0,
    val backoffUntilEpochMs: Long = 0L,
    val lastErrorCode: String? = null,
)

/**
 * Privacy-safe snapshot exposed to Diagnostics (`E01-REQ-14`).
 */
data class GuardSnapshot(
    val totalCalls: Long = 0L,
    val callCounts: Map<GuardOperation, Long> = emptyMap(),
    val rateLimitHits: Long = 0L,
    val backoffStep: Int = 0,
    val backoffUntilEpochMs: Long = 0L,
    val lastErrorCode: String? = null,
) {
    fun isBackedOffAt(nowEpochMs: Long): Boolean = backoffUntilEpochMs > nowEpochMs

    fun remainingBackoffMs(nowEpochMs: Long): Long =
        (backoffUntilEpochMs - nowEpochMs).coerceAtLeast(0L)
}

interface GuardStateStore {
    suspend fun load(): GuardPersistedState?
    suspend fun save(state: GuardPersistedState)
}

class InMemoryGuardStateStore(
    initial: GuardPersistedState? = null,
) : GuardStateStore {
    private var state: GuardPersistedState? = initial
    override suspend fun load(): GuardPersistedState? = state
    override suspend fun save(state: GuardPersistedState) {
        this.state = state
    }
}

/**
 * Single process-wide Health Connect call guard (`AD-7`, `E01-REQ-11`, `E01-REQ-11b`).
 *
 * Enforces:
 * - Climbing rate-limit backoff (`1m → 2m → 5m → 15m`, clamped; resets on next success)
 * - Short-circuiting calls while backed off
 * - Shared concurrency cap via [Semaphore]
 * - Minimum start-to-start spacing via [Mutex] pacer
 * - Per-operation call counters persisted to [GuardStateStore] (`app_state.db`)
 */
class HealthConnectGuard(
    maxConcurrency: Int = DEFAULT_MAX_CONCURRENCY,
    private val minCallSpacingMs: Long = DEFAULT_MIN_CALL_SPACING_MS,
    private val backoffScheduleMs: List<Long> = DEFAULT_BACKOFF_SCHEDULE_MS,
    private val stateStore: GuardStateStore = InMemoryGuardStateStore(),
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
    private val monotonicTimeMs: () -> Long = { System.nanoTime() / 1_000_000L },
    private val sleeper: suspend (Long) -> Unit = { durationMs -> delay(durationMs) },
    private val platformRateLimitCheck: (Throwable) -> Boolean = ::androidPlatformRateLimitCheck,
    private val logger: (String) -> Unit = {},
) {
    init {
        require(maxConcurrency >= 1) { "maxConcurrency must be >= 1" }
        require(minCallSpacingMs >= 0L) { "minCallSpacingMs must be >= 0" }
        require(backoffScheduleMs.isNotEmpty()) { "backoffScheduleMs must not be empty" }
    }

    private val semaphore = Semaphore(maxConcurrency)
    private val pacerMutex = Mutex()
    private val stateMutex = Mutex()

    private var loaded = false
    private var lastCallStartMs: Long? = null
    private var callCounts = mutableMapOf<GuardOperation, Long>()
    private var rateLimitHits = 0L
    private var backoffStep = 0
    private var backoffUntilEpochMs = 0L
    private var lastErrorCode: String? = null

    private val _snapshot = MutableStateFlow(GuardSnapshot())
    val snapshot: StateFlow<GuardSnapshot> = _snapshot.asStateFlow()

    suspend fun ensureLoaded() {
        stateMutex.withLock {
            if (loaded) return
            val persisted = stateStore.load()
            if (persisted != null) {
                callCounts = mutableMapOf()
                for ((opName, count) in persisted.callCounts) {
                    val op = GuardOperation.entries.firstOrNull { it.name == opName }
                    if (op != null && count >= 0L) {
                        callCounts[op] = count
                    }
                }
                rateLimitHits = persisted.rateLimitHits.coerceAtLeast(0L)
                backoffStep = persisted.backoffStep.coerceIn(0, backoffScheduleMs.size)
                backoffUntilEpochMs = persisted.backoffUntilEpochMs.coerceAtLeast(0L)
                lastErrorCode = persisted.lastErrorCode
            }
            loaded = true
            _snapshot.value = buildSnapshotLocked()
        }
    }

    suspend fun <T> execute(
        operation: GuardOperation,
        block: suspend () -> T,
    ): HealthDataResult<T> {
        ensureLoaded()

        if (isCurrentlyBackedOff()) {
            return HealthDataResult.Failure(HealthDataError.RateLimited)
        }

        return semaphore.withPermit {
            if (isCurrentlyBackedOff()) {
                return@withPermit HealthDataResult.Failure(HealthDataError.RateLimited)
            }

            paceCallStart()

            if (isCurrentlyBackedOff()) {
                return@withPermit HealthDataResult.Failure(HealthDataError.RateLimited)
            }

            recordCallAttempt(operation)

            try {
                val result = block()
                onCallSuccess(operation)
                HealthDataResult.Success(result)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val error = classifyHealthDataError(t, platformRateLimitCheck)
                onCallFailure(operation, error)
                HealthDataResult.Failure(error)
            }
        }
    }

    internal fun isRateLimitError(throwable: Throwable): Boolean =
        isRateLimitThrowable(throwable, platformRateLimitCheck)

    private suspend fun isCurrentlyBackedOff(): Boolean = stateMutex.withLock {
        backoffUntilEpochMs > clockEpochMs()
    }

    private suspend fun paceCallStart() {
        if (minCallSpacingMs <= 0L) return
        pacerMutex.withLock {
            val previousStart = lastCallStartMs
            val nowMono = monotonicTimeMs()
            if (previousStart != null) {
                val waitMs = (previousStart + minCallSpacingMs) - nowMono
                if (waitMs > 0L) {
                    sleeper(waitMs)
                }
            }
            lastCallStartMs = monotonicTimeMs()
        }
    }

    private suspend fun recordCallAttempt(operation: GuardOperation) {
        stateMutex.withLock {
            val updated = (callCounts[operation] ?: 0L) + 1L
            callCounts[operation] = updated
            _snapshot.value = buildSnapshotLocked()
        }
    }

    private suspend fun onCallSuccess(operation: GuardOperation) {
        val snap: GuardSnapshot
        stateMutex.withLock {
            backoffStep = 0
            backoffUntilEpochMs = 0L
            lastErrorCode = null
            snap = buildSnapshotLocked()
            val persisted = toPersistedLocked()
            _snapshot.value = snap
            stateStore.save(persisted)
        }
        logger(
            HealthLog.guardCallSummary(
                operation = operation.name,
                totalCalls = snap.totalCalls,
                rateLimitHits = snap.rateLimitHits,
                backoffStep = snap.backoffStep,
            ),
        )
    }

    private suspend fun onCallFailure(operation: GuardOperation, error: HealthDataError) {
        var backoffAppliedMs: Long? = null
        val appliedStep: Int
        stateMutex.withLock {
            lastErrorCode = error.code
            if (error is HealthDataError.RateLimited) {
                rateLimitHits += 1L
                backoffStep = (backoffStep + 1).coerceAtMost(backoffScheduleMs.size)
                val durationMs = backoffScheduleMs[backoffStep - 1]
                backoffUntilEpochMs = clockEpochMs() + durationMs
                backoffAppliedMs = durationMs
            }
            appliedStep = backoffStep
            val persisted = toPersistedLocked()
            _snapshot.value = buildSnapshotLocked()
            stateStore.save(persisted)
        }
        if (backoffAppliedMs != null) {
            logger(
                HealthLog.guardBackoffSummary(
                    operation = operation.name,
                    backoffStep = appliedStep,
                    backoffMs = backoffAppliedMs,
                ),
            )
        }
    }

    private fun buildSnapshotLocked(): GuardSnapshot {
        val countsCopy = callCounts.toMap()
        val total = countsCopy.values.sum()
        return GuardSnapshot(
            totalCalls = total,
            callCounts = countsCopy,
            rateLimitHits = rateLimitHits,
            backoffStep = backoffStep,
            backoffUntilEpochMs = backoffUntilEpochMs,
            lastErrorCode = lastErrorCode,
        )
    }

    private fun toPersistedLocked(): GuardPersistedState = GuardPersistedState(
        callCounts = callCounts.mapKeys { (op, _) -> op.name },
        rateLimitHits = rateLimitHits,
        backoffStep = backoffStep,
        backoffUntilEpochMs = backoffUntilEpochMs,
        lastErrorCode = lastErrorCode,
    )

    companion object {
        const val DEFAULT_MAX_CONCURRENCY = 2
        const val DEFAULT_MIN_CALL_SPACING_MS = 150L
        val DEFAULT_BACKOFF_SCHEDULE_MS: List<Long> = listOf(
            60_000L,
            120_000L,
            300_000L,
            900_000L,
        )
    }
}

private fun androidPlatformRateLimitCheck(throwable: Throwable): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        Api34RateLimitDetector.isRateLimitExceeded(throwable)
    } else {
        false
    }

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
private object Api34RateLimitDetector {
    fun isRateLimitExceeded(throwable: Throwable): Boolean =
        throwable is HealthConnectException &&
            throwable.errorCode == HealthConnectException.ERROR_RATE_LIMIT_EXCEEDED
}
