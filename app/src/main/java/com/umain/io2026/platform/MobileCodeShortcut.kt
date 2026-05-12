package com.umain.io2026.platform

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.umain.io2026.MainActivity
import com.umain.io2026.R

/**
 * Registers a single dynamic shortcut that deep-links into the Mobile Code
 * tab. Uses `androidx.core:core-google-shortcuts` so the shortcut metadata is
 * also pushed to Google Search and the Assistant via `ShortcutManagerCompat`.
 *
 * Call [register] from `MainActivity.onCreate` — the system rate-limits
 * dynamic shortcut publishing, but registering on every launch is the
 * recommended pattern for showcasing the API.
 */
object MobileCodeShortcut {

    /** Shortcut id used both internally and surfaced to Google Search. */
    const val ID: String = "mobile-code"

    /** Adds (or updates) the Mobile Code dynamic shortcut. */
    fun register(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_DEEP_LINK, ID)
        }

        val shortcut = ShortcutInfoCompat.Builder(context, ID)
            .setShortLabel(context.getString(R.string.mobile_code_shortcut_short))
            .setLongLabel(context.getString(R.string.mobile_code_shortcut_long))
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_qr))
            .setIntent(intent)
            .build()

        ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
    }

    /** Intent extra used by the activity to route to the Mobile Code tab. */
    const val EXTRA_DEEP_LINK: String = "com.umain.io2026.extra.DEEP_LINK"
}
