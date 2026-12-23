package com.example.overlay

import android.app.ActivityManager
import android.content.Context

/**
 * Detects ultra-low-end / low-RAM Android devices so the app can trim GPU effects,
 * animations, and detached WebView memory automatically.
 */
object LowEndDeviceHelper {
    private const val LOW_HEAP_THRESHOLD_BYTES = 192L * 1024L * 1024L

    fun isLowEnd(context: Context): Boolean {
        val am = context.getSystemService(ActivityManager::class.java)
        if (am != null && am.isLowRamDevice) return true
        val maxHeap = Runtime.getRuntime().maxMemory()
        return maxHeap in 1..LOW_HEAP_THRESHOLD_BYTES
    }
}
