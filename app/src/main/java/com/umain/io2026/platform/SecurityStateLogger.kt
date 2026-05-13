package com.umain.io2026.platform

import android.content.Context
import android.os.Build
import android.os.SecurityStateManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.getSystemService

/**
 * Reads and logs the current platform Security Patch Level (SPL).
 *
 * Two surfaces share the `SecurityStateManager` name:
 *
 *  - `android.os.SecurityStateManager` — the platform system service added in
 *    Android 15 (API 35, `VANILLA_ICE_CREAM`). Its
 *    `getGlobalSecurityState()` returns a `Bundle` with the kernel version,
 *    vendor SPL and a list of installed WebView / module SPLs.
 *  - `androidx.security:security-state` — the Jetpack library that backports
 *    the same surface to older releases (it is on the runtime classpath via
 *    `gradle/libs.versions.toml`, but is not used here so the showcase keeps
 *    a single import of the platform API).
 *
 * The platform API requires API 35+, so we gate the call behind a runtime
 * version check and silently skip on devices below `VANILLA_ICE_CREAM`. The
 * data exposed here is the same surface our payments / loyalty backend can
 * hand to a fraud-prevention step that wants to reject sign-ins from clearly
 * out-of-date devices.
 */
object SecurityStateLogger {

    private const val TAG = "UmainSecurityState"

    fun log(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            Log.i(TAG, "SecurityStateManager unavailable on SDK ${Build.VERSION.SDK_INT}")
            return
        }
        logPlatform(context)
    }

    /**
     * Logs every key in the platform `SecurityStateManager.globalSecurityState`
     * bundle. The SPL surface only carries `String` values, so the typed
     * `getString` accessor is preferred over the deprecated
     * `Bundle.get(key)`; an `Int` fallback is kept for forward-compat with
     * future numeric keys.
     *
     * Wrapped in a broad `try` because the call can fail with a
     * `SecurityException` ("requires INTERACT_ACROSS_USERS_FULL or
     * INTERACT_ACROSS_USERS to access user 0") when the app is running
     * on a secondary user — most notably the Automotive OS car-user
     * profile, where this code path runs without the signature-level
     * cross-user permission. The SPL log is observational only, so we
     * swallow the failure and keep `MainActivity.onCreate` going.
     */
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun logPlatform(context: Context) {
        val manager = context.getSystemService<SecurityStateManager>() ?: run {
            Log.w(TAG, "SecurityStateManager service unavailable")
            return
        }
        val bundle = try {
            manager.globalSecurityState
        } catch (e: SecurityException) {
            Log.w(TAG, "globalSecurityState requires cross-user permission on this profile — skipping", e)
            return
        } catch (e: RuntimeException) {
            Log.w(TAG, "Unable to read globalSecurityState — skipping", e)
            return
        }
        val rendered = bundle.keySet().joinToString { key ->
            "$key=${bundle.getString(key) ?: bundle.getInt(key, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }}"
        }
        Log.i(TAG, "Security state bundle: $rendered")
    }
}
