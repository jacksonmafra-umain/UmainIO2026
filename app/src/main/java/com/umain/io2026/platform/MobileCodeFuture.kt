package com.umain.io2026.platform

import androidx.concurrent.futures.CallbackToFutureAdapter
import com.google.common.util.concurrent.ListenableFuture
import com.umain.io2026.data.UserRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Bridges [UserRepository.currentUser] into a [ListenableFuture] so callers
 * that live outside the Compose / coroutine world — `androidx.work.Worker`,
 * the Car App template host, a `RemoteViewsService` factory — can still
 * pull the signed-in mobile code without spinning up their own scope.
 *
 * The implementation uses
 * [androidx.concurrent.futures.CallbackToFutureAdapter] — the canonical
 * recipe from `androidx.concurrent:concurrent-futures-ktx:1.3.0`. The
 * adapter wires up a completer the caller can `set(...)`,
 * `setException(...)` or attach a cancellation listener to. We back the
 * completer with a `SupervisorJob`-scoped coroutine that suspends on the
 * StateFlow until a non-null user appears (or returns immediately if one
 * is already signed in).
 */
object MobileCodeFuture {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Returns a [ListenableFuture] that resolves to the signed-in mobile
     * code identifier, or fails with [IllegalStateException] if the user
     * signs out before the future settles.
     */
    fun get(): ListenableFuture<String> =
        CallbackToFutureAdapter.getFuture { completer ->
            val job = scope.launch {
                try {
                    val user = UserRepository.currentUser.first { it != null }
                    completer.set(user?.id ?: error("user disappeared mid-collection"))
                } catch (t: Throwable) {
                    completer.setException(t)
                }
            }
            completer.addCancellationListener({ job.cancel() }, Runnable::run)
            "MobileCodeFuture#get"
        }
}
