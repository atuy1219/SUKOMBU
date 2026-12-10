package com.atuy.scomb.data.repository

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Local logout must complete even if the optional push cleanup does not. */
internal suspend fun unregisterBeforeLogout(
    registeredToken: suspend () -> String?,
    unregister: suspend (String) -> Boolean,
    clearSession: suspend () -> Unit,
    onFailure: () -> Unit,
    timeoutMillis: Long = 5_000
) = withContext(NonCancellable) {
    try {
        val token = registeredToken()
        if (token != null && withTimeoutOrNull(timeoutMillis) { unregister(token) } != true) {
            onFailure()
        }
    } catch (_: Exception) {
        onFailure()
    } finally {
        clearSession()
    }
}
