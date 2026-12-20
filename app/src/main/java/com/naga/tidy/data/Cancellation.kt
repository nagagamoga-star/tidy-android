package com.naga.tidy.data

import kotlin.coroutines.cancellation.CancellationException

/**
 * Cooperative cancellation for long storage walks and hashing loops.
 * Callers pass a lambda that reports whether the work should continue;
 * when it returns false the current operation stops promptly.
 */
object Cancellation {
    fun check(isActive: () -> Boolean) {
        if (!isActive()) {
            throw CancellationException("Cancelled")
        }
    }
}
