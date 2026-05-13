package com.umain.io2026.platform

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.umain.io2026.MainActivity
import com.umain.io2026.R

/**
 * One-stop notification helper for the showcase.
 *
 * Wraps three pieces of platform behaviour:
 *
 *  - A high-importance "rewards" [NotificationChannel] declared once.
 *  - A time-sensitive notification (priority + category) that surfaces a
 *    deep-linked reminder — e.g. "Your free fries are ready" — and routes
 *    a tap straight to [MainActivity].
 *  - A `MetricStyle` (Android 17) progress notification that mirrors the
 *    rewards-tier balance the in-app screen renders, with the system
 *    rendering a progress arc.
 *
 * Posting requires `POST_NOTIFICATIONS` (API 33+). The two `post*` calls
 * silently no-op when the permission has not been granted yet — the
 * showcase doesn't request it (asking on launch is a UX anti-pattern); a
 * settings screen would do that in a real app.
 */
object UmainNotifications {

    /** Foreground service-style channel id — used by every reward push. */
    const val CHANNEL_REWARDS: String = "rewards"

    private const val ID_TIME_SENSITIVE = 1001
    private const val ID_METRIC_STYLE = 1002
    private const val ID_LIVE_UPDATE = 1003

    /** Discrete stages used by [postOrderTrackingLiveUpdate]. */
    enum class OrderStage(val label: String, val progressPercent: Int) {
        Received("Received — preparing your order", 10),
        Cooking("Cooking — fresh on the grill", 45),
        Bagging("Bagging — almost ready", 75),
        OutForDelivery("Out for delivery", 90),
        Delivered("Delivered — enjoy your meal", 100),
    }

    /**
     * Idempotent channel registration. Safe to call from
     * `MainActivity.onCreate` on every launch.
     */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        if (manager.getNotificationChannel(CHANNEL_REWARDS) != null) return
        val channel = NotificationChannel(
            CHANNEL_REWARDS,
            "Rewards",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Loyalty reminders and time-sensitive coupons"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Posts a time-sensitive reminder ("Free fries Friday is live") that
     * deep-links into the app.
     */
    fun postTimeSensitive(
        context: Context,
        title: String = "Free fries Friday is live",
        body: String = "Tap to redeem before the offer expires at 9pm.",
    ) {
        if (!hasPostPermission(context)) return

        val builder = NotificationCompat.Builder(context, CHANNEL_REWARDS)
            .setSmallIcon(R.drawable.ic_arches)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)

        NotificationManagerCompat.from(context).notify(ID_TIME_SENSITIVE, builder.build())
    }

    /**
     * Posts a [Notification.ProgressStyle]-backed reminder that mirrors the
     * user's tier progress.
     *
     * `Notification.ProgressStyle` (a.k.a. the "MetricStyle" template) lands
     * with Android 17 (API 37). On older releases we fall back to a regular
     * `BigTextStyle` notification with the same copy.
     */
    fun postRewardsProgress(
        context: Context,
        progress: Int,
        max: Int,
        tierLabel: String,
    ) {
        if (!hasPostPermission(context)) return

        val builder = NotificationCompat.Builder(context, CHANNEL_REWARDS)
            .setSmallIcon(R.drawable.ic_halfcoin)
            .setContentTitle("Rewards — $tierLabel")
            .setContentText("$progress / $max points")
            .setContentIntent(openAppIntent(context))
            .setOnlyAlertOnce(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            attachProgressStyle(context, builder, progress, max)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText("$progress / $max — tap to view your rewards"))
            builder.setProgress(max, progress, false)
        }

        NotificationManagerCompat.from(context).notify(ID_METRIC_STYLE, builder.build())
    }

    /**
     * Posts (or updates) the ongoing "your order is on its way" notification.
     *
     * The same id is reused every call so the system collapses subsequent
     * stages into a single live update entry. The flags are the recipe for
     * a Live Update push:
     *
     *  - `setOngoing(true)` so the user can't swipe it away mid-flight.
     *  - `setCategory(CATEGORY_PROGRESS)` so the system treats it as an
     *    activity the user is tracking.
     *  - `setOnlyAlertOnce(true)` so the device doesn't buzz on every
     *    stage change — the first push wakes the user, subsequent ones
     *    update silently.
     *  - On Android 17+ we render the journey as a segmented
     *    `Notification.ProgressStyle` (the same "MetricStyle" template the
     *    rewards push uses) so the user sees a filling arc; on older
     *    releases we fall back to a regular indeterminate progress bar.
     *
     * Call again with the next [OrderStage] every time the back-end pushes
     * a fulfilment status; call [clearLiveUpdate] when [OrderStage.Delivered]
     * has been seen by the user.
     */
    fun postOrderTrackingLiveUpdate(
        context: Context,
        stage: OrderStage,
        orderRef: String = "#A2401",
    ) {
        if (!hasPostPermission(context)) return

        val builder = NotificationCompat.Builder(context, CHANNEL_REWARDS)
            .setSmallIcon(R.drawable.ic_fries)
            .setContentTitle("Order $orderRef")
            .setContentText(stage.label)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent(context))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            attachProgressStyle(context, builder, stage.progressPercent, 100)
        } else {
            builder
                .setStyle(NotificationCompat.BigTextStyle().bigText(stage.label))
                .setProgress(100, stage.progressPercent, false)
        }

        NotificationManagerCompat.from(context).notify(ID_LIVE_UPDATE, builder.build())
    }

    /** Clears the live-update entry — call after [OrderStage.Delivered]. */
    fun clearLiveUpdate(context: Context) {
        if (!hasPostPermission(context)) return
        NotificationManagerCompat.from(context).cancel(ID_LIVE_UPDATE)
    }

    /** Cancels every notification posted by the helper. */
    fun cancelAll(context: Context) {
        if (!hasPostPermission(context)) return
        NotificationManagerCompat.from(context).cancelAll()
    }

    /**
     * Wires `Notification.ProgressStyle` (a.k.a. the Android 17 MetricStyle
     * template) into the supplied [NotificationCompat.Builder].
     *
     * `ProgressStyle.setProgress` expects a 0..100 percent, so caller
     * units are converted via `(progress * 100 / max)`. The style is
     * applied by recovering the platform builder from
     * [NotificationCompat.Builder.build] and copying the resulting
     * extras back onto [builder] — that is how the system picks up the
     * styled template when `NotificationManagerCompat.notify` hands the
     * notification over.
     */
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun attachProgressStyle(
        context: Context,
        builder: NotificationCompat.Builder,
        progress: Int,
        max: Int,
    ) {
        val percent = if (max > 0) (progress * 100 / max).coerceIn(0, 100) else 0
        val style = Notification.ProgressStyle()
            .setProgress(percent)
            .setProgressTrackerIcon(
                android.graphics.drawable.Icon.createWithResource(context, R.drawable.ic_halfcoin),
            )
        val platform = builder.build()
        Notification.Builder.recoverBuilder(context, platform).run {
            this.style = style
            builder.extras.putAll(this.build().extras)
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun hasPostPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }
}
