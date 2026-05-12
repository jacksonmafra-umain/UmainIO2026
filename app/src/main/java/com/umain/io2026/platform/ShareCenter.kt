package com.umain.io2026.platform

import android.content.Context
import android.content.Intent
import androidx.core.app.ShareCompat

/**
 * Thin wrapper around `androidx.core.app.ShareCompat` that the Mobile Code
 * screen calls when the user taps "Share".
 *
 * The system Sharesheet is the right surface for this — every app the user
 * has installed that accepts plain text becomes an option, and on Android 14+
 * we get the predictive direct-share preview row for free.
 */
object ShareCenter {

    fun shareMobileCode(context: Context, identifier: String) {
        val text = buildString {
            append("Scan my Umain mobile code: ")
            append(identifier)
            append('\n')
            append("https://umain.example/code/")
            append(identifier)
        }
        val intent = ShareCompat.IntentBuilder(context)
            .setType("text/plain")
            .setText(text)
            .setChooserTitle("Share your mobile code")
            .createChooserIntent()
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
