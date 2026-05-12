package com.umain.io2026.platform

import android.content.Context
import android.util.Log
import androidx.security.state.SecurityStateManager

/**
 * Reads and logs the current platform Security Patch Level (SPL).
 *
 * Backed by `androidx.security:security-state`. The data exposed here is the
 * same surface our payments / loyalty backend can hand to a fraud-prevention
 * step that wants to reject sign-ins from clearly out-of-date devices.
 */
object SecurityStateLogger {

    private const val TAG = "UmainSecurityState"

    fun log(context: Context) {
        val manager = SecurityStateManager(context)
        val bundle = manager.getGlobalSecurityState()
        Log.i(TAG, "Security state bundle: ${bundle.keySet().joinToString { "$it=${bundle.get(it)}" }}")
    }
}
