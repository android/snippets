/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.android.performance.memory

import android.app.MemoryBudgetManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi

private fun retrieveMemoryBudgetManager(context: Context) {
    // [START android_performance_memory_budgets_get_service]
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
        Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.CINNAMON_BUN_2
    ) {
        val budgetManager = context.getSystemService(MemoryBudgetManager::class.java)
    }
    // [END android_performance_memory_budgets_get_service]
}

@RequiresApi(Build.VERSION_CODES_FULL.CINNAMON_BUN_2)
private fun queryUsageAndBudgets(budgetManager: MemoryBudgetManager) {
    // [START android_performance_memory_budgets_query_usage]
    // Query current memory charged to this process and the package UID
    val processUsageBytes = budgetManager.processCurrentUsageBytes
    val packageUsageBytes = budgetManager.packageCurrentUsageBytes

    // Query process-scope and package-scope limits (LIMIT_IS_DISABLED if unset)
    val processBudgetBytes = budgetManager.processBudgetBytes
    val packageBudgetBytes = budgetManager.packageBudgetBytes
    // [END android_performance_memory_budgets_query_usage]
}

@RequiresApi(Build.VERSION_CODES_FULL.CINNAMON_BUN_2)
private fun setAndClearBudget(budgetManager: MemoryBudgetManager) {
    // [START android_performance_memory_budgets_set_clear]
    // Set a tighter dynamic budget on the current process (for example, 96 MB)
    try {
        budgetManager.processBudgetBytes = 96L * 1024L * 1024L
    } catch (e: IllegalArgumentException) {
        // Thrown if the budget is <= 0 or exceeds a manifest or system limit.
        Log.e(TAG, "Requested budget exceeds manifest or system ceiling", e)
    }

    // Clear the dynamic process budget to restore the manifest limit (or unconstrained baseline)
    budgetManager.clearProcessBudget()
    // [END android_performance_memory_budgets_set_clear]
}

@RequiresApi(Build.VERSION_CODES_FULL.CINNAMON_BUN_2)
private fun registerListenerOnMainLooper(
    budgetManager: MemoryBudgetManager,
    structuredLogger: StructuredLogger,
    telemetryRecorder: TelemetryRecorder,
) {
    // [START android_performance_memory_budgets_listener_avoid_main_looper]
    // Avoid: Passing null or Looper.getMainLooper() runs repeated callbacks on the
    // UI thread. Background threads stalled in memory reclaim might hold locks in
    // logging backends, dependency injection containers, or databases, causing UI
    // freezes and ANR errors. Avoid capturing full-process /proc memory snapshots
    // inside the callback when the process is already over budget.
    budgetManager.registerProcessOverBudgetListener(Looper.getMainLooper()) { _ ->
        structuredLogger.logWarning("Over budget")
        telemetryRecorder.captureProcessMemorySnapshot()
    }
    // [END android_performance_memory_budgets_listener_avoid_main_looper]
}

@RequiresApi(Build.VERSION_CODES_FULL.CINNAMON_BUN_2)
private fun registerListenerOnBackgroundLooper(
    budgetManager: MemoryBudgetManager,
    imageTileCache: LruCache<String, Bitmap>,
) {
    // [START android_performance_memory_budgets_listener_background]
    val cleanupThread = HandlerThread("MemoryBudgetCleanup").apply { start() }

    val listener = MemoryBudgetManager.OnOverBudgetListener { budgetBytes ->
        Log.w(TAG, "Process exceeded memory budget of $budgetBytes bytes")
        // Proactively evict thread-safe caches on the background Looper.
        imageTileCache.evictAll()
    }

    // Register on a background Looper before tightening a dynamic budget.
    budgetManager.registerProcessOverBudgetListener(cleanupThread.looper, listener)

    // When done, such as in onStop, unregister the listener.
    budgetManager.unregisterProcessOverBudgetListener(listener)
    // [END android_performance_memory_budgets_listener_background]
}

@RequiresApi(Build.VERSION_CODES_FULL.CINNAMON_BUN_2)
// [START android_performance_memory_budgets_image_editor]
class ImageEditorActivity : ComponentActivity() {

    private lateinit var budgetManager: MemoryBudgetManager
    private lateinit var cleanupThread: HandlerThread

    // Thread-safe in-memory cache for rendered preview tiles (32MB limit)
    private val previewCache = object : LruCache<String, Bitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val overBudgetListener = MemoryBudgetManager.OnOverBudgetListener { budgetBytes ->
        Log.w(TAG, "Process memory pressure detected (budget: ${budgetBytes / 1048576}MB). Evicting preview cache.")
        previewCache.evictAll()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        budgetManager = getSystemService(MemoryBudgetManager::class.java)
        cleanupThread = HandlerThread("MemoryBudgetCleanup").apply { start() }
    }

    override fun onStart() {
        super.onStart()
        // Register listener on a background Looper before tightening the budget
        budgetManager.registerProcessOverBudgetListener(cleanupThread.looper, overBudgetListener)
        // Constrain memory during lightweight gallery browsing
        applyGalleryBudget()
    }

    override fun onStop() {
        super.onStop()
        budgetManager.unregisterProcessOverBudgetListener(overBudgetListener)
        // Clear the activity-scoped gallery budget when leaving the activity.
        budgetManager.clearProcessBudget()
    }

    override fun onDestroy() {
        cleanupThread.quitSafely()
        super.onDestroy()
    }

    /**
     * Called when the user enters the high-resolution editing canvas.
     * Clears the dynamic budget, restoring the full 256MB manifest ceiling.
     */
    fun enterEditingCanvas() {
        // Clear the tighter dynamic budget to restore the full manifest ceiling (256MB)
        budgetManager.clearProcessBudget()
        Log.i(TAG, "Restored manifest budget ceiling (256MB) for editing canvas")
    }

    /**
     * Called when the user exits the editor back to the thumbnail gallery.
     * Re-applies the tighter dynamic budget.
     */
    fun exitToGallery() {
        previewCache.trimToSize(8 * 1024 * 1024)
        applyGalleryBudget()
    }

    private fun applyGalleryBudget() {
        try {
            // Dynamically tighten budget to 96MB for the lightweight gallery view
            budgetManager.processBudgetBytes = 96L * 1024L * 1024L
            Log.i(TAG, "Tighter dynamic budget applied for gallery: 96MB")
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Could not apply dynamic budget", e)
        }
    }

    companion object {
        private const val TAG = "ImageEditor"
    }
}
// [END android_performance_memory_budgets_image_editor]

private const val TAG = "AppMemoryBudgets"

private interface StructuredLogger {
    fun logWarning(message: String)
}

private interface TelemetryRecorder {
    fun captureProcessMemorySnapshot()
}
