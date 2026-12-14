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

package com.example.android.performance.bitmap

import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MemoryUsageMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// [START android_perf_bitmap_macrobenchmark]
@RunWith(AndroidJUnit4::class)
class FeedBitmapMemoryBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @OptIn(ExperimentalMetricApi::class)
    @Test
    fun feedScrollAndBackgroundRelease() = benchmarkRule.measureRepeated(
        packageName = "com.example.app",
        metrics = listOf(
            MemoryUsageMetric(mode = MemoryUsageMetric.Mode.Max),
            MemoryUsageMetric(mode = MemoryUsageMetric.Mode.Last),
            FrameTimingMetric(), // Catches scroll frame-drop regressions alongside memory
        ),
        iterations = 5,
        setupBlock = {
            pressHome()
            startActivityAndWait()
        },
    ) {
        val feed = device.findObject(By.scrollable(true))
        repeat(3) {
            feed?.fling(Direction.DOWN)
            device.waitForIdle()
        }
        // Background the app and wait for OS TRIM_MEMORY_UI_HIDDEN cache release
        pressHome()
        device.waitForIdle()
        Thread.sleep(5_000)
    }
}
// [END android_perf_bitmap_macrobenchmark]
