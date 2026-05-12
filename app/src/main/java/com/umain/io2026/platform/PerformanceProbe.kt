package com.umain.io2026.platform

import android.content.Context
import android.util.Log
import androidx.core.performance.DevicePerformance
import androidx.core.performance.DefaultDevicePerformance

/**
 * Reads the device's `mediaPerformanceClass` once at startup and logs it.
 *
 * The performance class lets us decide at runtime whether to enable heavier
 * effects (e.g. blur backdrops, infinite transitions) on capable hardware
 * while keeping budget devices snappy.
 */
object PerformanceProbe {

    private const val TAG = "UmainPerformance"

    fun log(context: Context) {
        val devicePerformance: DevicePerformance = DefaultDevicePerformance(context)
        Log.i(TAG, "Media performance class: ${devicePerformance.mediaPerformanceClass}")
    }
}
