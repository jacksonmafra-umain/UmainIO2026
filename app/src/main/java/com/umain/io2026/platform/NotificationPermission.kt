package com.umain.io2026.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat

/**
 * Compose-friendly request gate for the `POST_NOTIFICATIONS` runtime
 * permission (Android 13+).
 *
 * Calling [rememberNotificationPermissionRequest] returns a `() -> Unit` that
 * a button can invoke directly. Behaviour:
 *
 *  - On pre-API 33 devices the permission is granted at install time, so the
 *    returned lambda just runs [onGranted] immediately.
 *  - On API 33+ with the permission already granted, same — runs [onGranted].
 *  - Otherwise the system permission dialog is shown. If the user grants the
 *    permission, [onGranted] is invoked once the system delivers the result;
 *    if they deny, [onDenied] is invoked (default: no-op).
 *
 * Wrapping the notification-posting buttons in this helper is what stops the
 * "Notify me when I level up" / "Track your last order" CTAs from looking
 * broken on a fresh install — `UmainNotifications.post*` silently no-ops
 * when the permission has not been granted yet.
 */
@Composable
fun rememberNotificationPermissionRequest(
    onGranted: () -> Unit,
    onDenied: () -> Unit = {},
): () -> Unit {
    // Remember the latest callbacks so the launcher always invokes the most
    // recent versions even if the call site re-composes with new lambdas.
    val grantedRef = remember { mutableStateOf(onGranted) }
    val deniedRef = remember { mutableStateOf(onDenied) }
    grantedRef.value = onGranted
    deniedRef.value = onDenied

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) grantedRef.value() else deniedRef.value()
    }

    return remember(launcher) {
        {
            // Defer the actual context lookup to invocation time so the
            // returned lambda is composable-context free; the launcher
            // already captures the Activity reference internally.
            launcher.requestOrRun(grantedRef.value)
        }
    }
}

/**
 * Returns true if the caller may post notifications without prompting the
 * user — pre-API 33 or post-grant on Tiramisu+.
 */
fun Context.hasPostNotificationsPermission(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}

/**
 * Convenience extension: invoke [onGranted] directly when the permission
 * does not need a runtime prompt; otherwise launch the system dialog. Kept
 * package-private so the [rememberNotificationPermissionRequest] helper is
 * the canonical entry point.
 */
private fun androidx.activity.result.ActivityResultLauncher<String>.requestOrRun(
    onGranted: () -> Unit,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        onGranted()
        return
    }
    launch(Manifest.permission.POST_NOTIFICATIONS)
}
