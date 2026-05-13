package com.umain.io2026.platform.appfunctions

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.service.AppFunction
import androidx.appfunctions.service.AppFunctionEntryPoint
import com.umain.io2026.data.OrderTrackingRepository
import com.umain.io2026.data.UserRepository
import com.umain.io2026.platform.UmainNotifications
import com.umain.io2026.platform.UmainNotifications.OrderStage

/**
 * Public surface exposed to the system AI assistant (Gemini) through
 * `androidx.appfunctions`. Each `@AppFunction`-annotated method becomes
 * a typed entry point the assistant can call on the user's behalf —
 * conceptually the Android equivalent of a Model Context Protocol tool.
 *
 * The class is `abstract` because the `appfunctions-compiler` KSP
 * processor reads the `@AppFunctionEntryPoint` annotation and emits a
 * concrete `UmainAppFunctionService` subclass at build time. The
 * generated class:
 *  1. Implements
 *     [androidx.appfunctions.AppFunctionService.executeFunction] and
 *     dispatches incoming requests to the matching `@AppFunction`
 *     method below.
 *  2. Ships an `assets/umain_app_functions.xml` schema description
 *     inside the APK (function ids, parameter types, KDoc-derived
 *     descriptions).
 *  3. Generates a `UmainAppFunctionServiceIds` class with
 *     `GET_REWARDS_BALANCE_ID`, `GET_ORDER_TRACKING_STATUS_ID` and
 *     `ADVANCE_ORDER_STAGE_ID` constants — handy when the app itself
 *     wants to invoke its own functions through `AppFunctionManager`
 *     for tests.
 *
 * The manifest entry points at the **generated** service name
 * (`UmainAppFunctionService`), not at this base class.
 *
 * App Functions land in API 36 (`Build.VERSION_CODES.BAKLAVA`); apps
 * with a lower `minSdk` can ship the code, the system just never binds
 * the service on older devices.
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@AppFunctionEntryPoint(
    serviceName = "UmainAppFunctionService",
    appFunctionXmlFileName = "umain_app_functions",
)
abstract class BaseUmainAppFunctionService : AppFunctionService() {

    /**
     * Returns the signed-in user's current loyalty-point balance and
     * their display name.
     *
     * @return The current rewards snapshot, or a `signedIn = false`
     *   record when no user is signed in.
     */
    @AppFunction(isDescribedByKDoc = true)
    suspend fun getRewardsBalance(): RewardsBalance {
        UserRepository.bootstrap(applicationContext)
        val user = UserRepository.currentUser.value
        return if (user == null) {
            RewardsBalance(signedIn = false, displayName = null, loyaltyPoints = 0)
        } else {
            RewardsBalance(
                signedIn = true,
                displayName = user.displayName,
                loyaltyPoints = user.loyaltyPoints,
            )
        }
    }

    /**
     * Returns the user's current order-tracking stage and how far the
     * order has progressed.
     *
     * @return The active [OrderStage] mapped onto the typed
     *   [OrderTrackingStatus] (or an empty record when there is no
     *   active order).
     */
    @AppFunction(isDescribedByKDoc = true)
    suspend fun getOrderTrackingStatus(): OrderTrackingStatus {
        OrderTrackingRepository.bootstrap(applicationContext)
        val stage = OrderTrackingRepository.currentStage.value
        return if (stage == null) {
            OrderTrackingStatus(active = false, stage = null, progressPercent = 0, label = null)
        } else {
            OrderTrackingStatus(
                active = true,
                stage = stage.name,
                progressPercent = stage.progressPercent,
                label = stage.label,
            )
        }
    }

    /**
     * Advances the user's order tracker to the next [OrderStage] and
     * posts the matching live-update notification. Calling this once
     * Delivered has been seen clears the active order.
     *
     * @return The status after the advance — the assistant can use this
     *   to read back the new stage label and tell the user what
     *   happened.
     */
    @AppFunction(isDescribedByKDoc = true)
    suspend fun advanceOrderStage(): OrderTrackingStatus {
        OrderTrackingRepository.bootstrap(applicationContext)
        val current = OrderTrackingRepository.currentStage.value
        val next = when (current) {
            null -> OrderStage.Received
            OrderStage.Delivered -> null
            else -> OrderStage.values()[current.ordinal + 1]
        }
        if (next != null) {
            OrderTrackingRepository.advance(next)
            UmainNotifications.postOrderTrackingLiveUpdate(applicationContext, next)
        } else {
            OrderTrackingRepository.clear()
            UmainNotifications.clearLiveUpdate(applicationContext)
        }
        return getOrderTrackingStatus()
    }
}

/**
 * Typed reply for [BaseUmainAppFunctionService.getRewardsBalance].
 *
 * @property signedIn `true` when a user is currently authenticated.
 * @property displayName The signed-in user's display name, or `null`
 *   when [signedIn] is `false`.
 * @property loyaltyPoints The user's current rewards balance.
 */
@AppFunctionSerializable
data class RewardsBalance(
    val signedIn: Boolean,
    val displayName: String?,
    val loyaltyPoints: Int,
)

/**
 * Typed reply for [BaseUmainAppFunctionService.getOrderTrackingStatus]
 * and [BaseUmainAppFunctionService.advanceOrderStage].
 *
 * @property active `true` when the user has an order in flight.
 * @property stage Name of the current [OrderStage] (`Received`,
 *   `Cooking`, `Bagging`, `OutForDelivery`, `Delivered`), or `null`
 *   when [active] is `false`.
 * @property progressPercent Percentage 0..100 mirroring the
 *   notification's progress arc.
 * @property label Human-readable description of the current stage
 *   (e.g. "Cooking — fresh on the grill").
 */
@AppFunctionSerializable
data class OrderTrackingStatus(
    val active: Boolean,
    val stage: String?,
    val progressPercent: Int,
    val label: String?,
)
