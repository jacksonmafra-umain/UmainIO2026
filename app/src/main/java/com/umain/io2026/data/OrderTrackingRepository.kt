package com.umain.io2026.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.umain.io2026.platform.UmainNotifications.OrderStage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persistent store for the user's current order-tracking stage.
 *
 * Mirrors the shape of [UserRepository]: a [StateFlow] for live consumers
 * and a private `SharedPreferences` file (`order_tracking.xml`) for
 * survival across process death — the order-tracking widget reads the
 * persisted stage on first composition before the app has had a chance
 * to observe the flow.
 *
 * Stages are written as the [OrderStage.name] string; `null` is the
 * "no live order" state and is stored as the absence of the key.
 *
 *  - [bootstrap] hydrates the flow from disk. Safe to call multiple
 *    times.
 *  - [advance] writes the next [OrderStage] both in memory and on disk.
 *    The home screen drives this on each tap of the order-tracker tile;
 *    the live-update notification and the order-tracking widget both
 *    consume the resulting flow.
 *  - [clear] removes the persisted record — call this after the user
 *    sees the `Delivered` stage so the next launch shows the empty
 *    state.
 */
object OrderTrackingRepository {

    private const val PREFS_NAME = "order_tracking"
    private const val KEY_STAGE = "stage"

    private val _currentStage = MutableStateFlow<OrderStage?>(null)

    /** The current order-tracking stage, or `null` when no order is active. */
    val currentStage: StateFlow<OrderStage?> = _currentStage.asStateFlow()

    @Volatile
    private var preferences: SharedPreferences? = null

    /**
     * Read the persisted stage (if any) from disk and seed the flow.
     */
    fun bootstrap(context: Context) {
        if (preferences != null) return
        val store = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        preferences = store
        _currentStage.value = store.getString(KEY_STAGE, null)?.let { name ->
            runCatching { OrderStage.valueOf(name) }.getOrNull()
        }
    }

    /** Writes [stage] in memory and on disk. */
    fun advance(stage: OrderStage) {
        _currentStage.value = stage
        preferences?.edit { putString(KEY_STAGE, stage.name) }
    }

    /** Clears the active order (e.g. after Delivered) from both surfaces. */
    fun clear() {
        _currentStage.value = null
        preferences?.edit { remove(KEY_STAGE) }
    }
}
