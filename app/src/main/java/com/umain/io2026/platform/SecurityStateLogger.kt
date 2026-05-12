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

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun logPlatform(context: Context) {
        val manager = context.getSystemService<SecurityStateManager>() ?: run {
            Log.w(TAG, "SecurityStateManager service unavailable")
            return
        }
        val bundle = manager.globalSecurityState
        // The platform Bundle only carries String values for the SPL surface,
        // so prefer the typed accessor over the deprecated `Bundle.get(key)`.
        val rendered = bundle.keySet().joinToString { key ->
            "$key=${bundle.getString(key) ?: bundle.getInt(key, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }}"
        }
        Log.i(TAG, "Security state bundle: $rendered")
    }
}
