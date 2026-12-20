package io.github.dasavarambharadwaj.healthplusplus.healthdata.common

import java.util.Collections
import java.util.IdentityHashMap
import java.util.Locale

/**
 * Typed error model for Health Connect operations (`INV-4`).
 * Permission failures are detected exclusively by walking the exception cause chain for
 * [SecurityException] — never by matching exception message strings.
 */
sealed interface HealthDataError {
    val code: String

    data class PermissionDenied(
        val causeType: String,
    ) : HealthDataError {
        override val code: String = "PERMISSION_DENIED"
    }

    data object SdkUnavailable : HealthDataError {
        override val code: String = "SDK_UNAVAILABLE"
    }

    data object UpdateRequired : HealthDataError {
        override val code: String = "UPDATE_REQUIRED"
    }

    data object RateLimited : HealthDataError {
        override val code: String = "RATE_LIMITED"
    }

    data object ChangesTokenExpired : HealthDataError {
        override val code: String = "CHANGES_TOKEN_EXPIRED"
    }

    data class Unexpected(
        val causeType: String,
    ) : HealthDataError {
        override val code: String = "UNEXPECTED"
    }

    /**
     * Privacy-safe summary omitting exception messages, health values, timestamps, names, or IDs.
     */
    fun toLogSummary(): String = when (this) {
        is PermissionDenied -> "code=$code, cause=$causeType"
        is Unexpected -> "code=$code, cause=$causeType"
        SdkUnavailable, UpdateRequired, RateLimited, ChangesTokenExpired -> "code=$code"
    }
}

sealed interface HealthDataResult<out T> {
    data class Success<out T>(val value: T) : HealthDataResult<T>
    data class Failure(val error: HealthDataError) : HealthDataResult<Nothing>
}

private val QUOTA_MESSAGE_MARKERS = listOf(
    "rate limit",
    "rate_limit",
    "too many requests",
    "quota",
    "request limit",
    "call limit",
)

/**
 * Walks the cause chain (cycle-safe, reference-identity) to detect Health Connect rate-limit or
 * quota errors via either an injected API 34+ platform checker or quota-message markers on
 * non-[SecurityException] throwables (such as wrapped `IllegalStateException`).
 * Never classifies permission failures here.
 */
fun isRateLimitThrowable(
    throwable: Throwable,
    platformRateLimitCheck: (Throwable) -> Boolean = { false },
): Boolean {
    val visited = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
    var current: Throwable? = throwable
    var matchedRateLimit = false
    while (current != null && visited.add(current)) {
        if (current is SecurityException) {
            return false
        }
        if (!matchedRateLimit) {
            if (platformRateLimitCheck(current)) {
                matchedRateLimit = true
            } else {
                val msg = current.message?.lowercase(Locale.ROOT)
                if (msg != null && QUOTA_MESSAGE_MARKERS.any { marker -> msg.contains(marker) }) {
                    matchedRateLimit = true
                }
            }
        }
        current = current.cause
    }
    return matchedRateLimit
}

/**
 * Walks the cause chain (cycle-safe) looking strictly for [SecurityException] first (never
 * matching exception message strings for permission errors), then checking for rate-limit errors.
 */
fun classifyHealthDataError(
    throwable: Throwable,
    platformRateLimitCheck: (Throwable) -> Boolean = { false },
): HealthDataError {
    val visited = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
    var current: Throwable? = throwable
    while (current != null && visited.add(current)) {
        if (current is SecurityException) {
            return HealthDataError.PermissionDenied(
                causeType = current::class.java.simpleName.ifEmpty { "SecurityException" },
            )
        }
        current = current.cause
    }
    if (isRateLimitThrowable(throwable, platformRateLimitCheck)) {
        return HealthDataError.RateLimited
    }
    return HealthDataError.Unexpected(
        causeType = throwable::class.java.simpleName.ifEmpty { "Throwable" },
    )
}
