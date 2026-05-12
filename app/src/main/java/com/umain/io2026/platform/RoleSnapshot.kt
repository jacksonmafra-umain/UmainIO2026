package com.umain.io2026.platform

import android.app.role.RoleManager
import android.content.Context
import androidx.core.content.getSystemService
import androidx.core.role.RoleManagerCompat

/**
 * Tiny convenience wrapper around `androidx.core:core-role`.
 *
 * The showcase doesn't actually ask to be a default role holder, but the API
 * is useful for any feature that wants to surface a "set as default" hint —
 * e.g. "Set Umain as your default food-ordering app".
 */
object RoleSnapshot {

    /** Returns true when [role] is available on this device. */
    fun isRoleAvailable(context: Context, role: String): Boolean {
        val manager = context.getSystemService<RoleManager>() ?: return false
        return manager.isRoleAvailable(role)
    }

    /** Returns true when the calling app already holds [role]. */
    fun isRoleHeld(context: Context, role: String): Boolean {
        val manager = context.getSystemService<RoleManager>() ?: return false
        return manager.isRoleHeld(role)
    }

    /** Convenience accessor for the constant kept in [RoleManagerCompat]. */
    val HomeRole: String get() = RoleManagerCompat.ROLE_HOME
}
