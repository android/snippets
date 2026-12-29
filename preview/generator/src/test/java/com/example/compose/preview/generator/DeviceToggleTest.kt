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

package com.example.compose.preview.generator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import com.example.compose.preview.wasm.registry.DeviceToggle
import com.example.compose.preview.wasm.registry.PreviewDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Checks that [DeviceToggle] reports each device's size as the window size, so adaptive snippets
 * (for example `NavigationSuiteScaffold` switching from a bar to a rail) change with the toggle.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [PreviewRobolectricSdk], qualifiers = "w800dp-h560dp-xhdpi")
class DeviceToggleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun eachDeviceGivesItsWindowSizeClass() {
        var adaptiveInfo: WindowAdaptiveInfo? = null
        composeTestRule.setContent {
            MaterialTheme {
                DeviceToggle(initialDevice = PreviewDevice.Phone) {
                    // The same API SampleNavigationSuiteScaffold's layout_type snippet uses.
                    @Suppress("DEPRECATION")
                    adaptiveInfo = currentWindowAdaptiveInfo()
                }
            }
        }

        composeTestRule.waitForIdle()
        checkNotNull(adaptiveInfo).let { info ->
            assertFalse(
                "Phone should be compact width, got ${info.windowSizeClass}",
                info.windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND),
            )
            assertEquals(NavigationSuiteType.NavigationBar, navigationSuiteType(info))
        }

        composeTestRule.onNodeWithText(PreviewDevice.Foldable.label).performClick()
        composeTestRule.waitForIdle()
        checkNotNull(adaptiveInfo).let { info ->
            assertTrue(
                "Foldable should be at least medium width, got ${info.windowSizeClass}",
                info.windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND),
            )
            assertFalse(
                "Foldable should be narrower than expanded, got ${info.windowSizeClass}",
                info.windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND),
            )
            assertEquals(NavigationSuiteType.NavigationRail, navigationSuiteType(info))
        }

        composeTestRule.onNodeWithText(PreviewDevice.Tablet.label).performClick()
        composeTestRule.waitForIdle()
        checkNotNull(adaptiveInfo).let { info ->
            assertTrue(
                "Tablet should be expanded width, got ${info.windowSizeClass}",
                info.windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND),
            )
            assertEquals(NavigationSuiteType.NavigationRail, navigationSuiteType(info))
        }
    }

    @Test
    fun zeroSizeStageDoesNotComposeTheDevice() {
        var composed = false
        composeTestRule.setContent {
            MaterialTheme {
                Box(Modifier.size(0.dp)) {
                    DeviceToggle {
                        composed = true
                        Text("Content")
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        assertFalse("A 0dp stage shouldn't compose the device window", composed)
    }

    private fun navigationSuiteType(info: WindowAdaptiveInfo): NavigationSuiteType =
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(info)
}
