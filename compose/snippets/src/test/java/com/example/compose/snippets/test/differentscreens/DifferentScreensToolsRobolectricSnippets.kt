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

package com.example.compose.snippets.test.differentscreens

import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// [START android_compose_testing_different_screens_robolectric_config]
@RunWith(RobolectricTestRunner::class)
// Configure Robolectric to use a very large screen size that can fit all of the test sizes.
// This allows enough room to render the content under test without clipping or scaling.
@Config(qualifiers = "w1000dp-h1000dp-480dpi")
class NiaAppScreenSizesScreenshotTests {
    // [START_EXCLUDE]
    @Ignore("Documentation snippet only")
    @Test
    fun placeholder() = Unit
    // [END_EXCLUDE]
}
// [END android_compose_testing_different_screens_robolectric_config]

private fun setQualifiersFromSpecs() {
    // [START android_compose_testing_different_screens_robolectric_set_qualifiers]
    val (width, height, dpi) = Triple(1000, 1000, 480)

    // Set qualifiers from specs.
    RuntimeEnvironment.setQualifiers("w${width}dp-h${height}dp-${dpi}dpi")
    // [END android_compose_testing_different_screens_robolectric_set_qualifiers]
}
