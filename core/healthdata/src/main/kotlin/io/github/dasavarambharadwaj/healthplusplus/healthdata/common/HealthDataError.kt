package io.github.dasavarambharadwaj.healthplusplus.healthdata.common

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
        SdkUnavailable, UpdateRequired, RateLimited -> "code=$code"
    }
}

sealed interface HealthDataResult<out T> {
    data class Success<out T>(val value: T) : HealthDataResult<T>
    data class Failure(val error: HealthDataError) : HealthDataResult<Nothing>
}

/**
 * Walks the cause chain (cycle-safe) looking strictly for [SecurityException].
 * Never inspects exception message strings to classify permission errors.
 */
fun classifyHealthDataError(throwable: Throwable): HealthDataError {
    val visited = mutableSetOf<Throwable>()
    var current: Throwable? = throwable
    while (current != null && visited.add(current)) {
        if (current is SecurityException) {
            return HealthDataError.PermissionDenied(
                causeType = current::class.java.simpleName.ifEmpty { "SecurityException" },
            )
        }
        current = current.cause
    }
    return HealthDataError.Unexpected(
        causeType = throwable::class.java.simpleName.ifEmpty { "Throwable" },
    )
}
