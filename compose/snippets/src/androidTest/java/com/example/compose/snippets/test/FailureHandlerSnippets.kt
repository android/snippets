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

package com.example.compose.snippets.test

import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.FailureArtifact
import androidx.compose.ui.test.TestFailureHandler
import androidx.compose.ui.test.TestFailurePolicy
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.Rule
import org.junit.Test

private object FailureHandlerPolicySnippets {
    // [START android_compose_test_config_with_test_policy]
    class MyComposeTest {
        private val customConfig = ComposeUiTestConfig(
            failurePolicy = TestFailurePolicy(
                screenshotCaptureMode = TestFailurePolicy.CaptureMode.Enabled,
                uiHierarchyCaptureMode = TestFailurePolicy.CaptureMode.Enabled
            )
        )

        @Test
        fun myFirstTest() = runComposeUiTest(config = customConfig) {
            // ...
        }
    }
    // [END android_compose_test_config_with_test_policy]
}

// [START android_compose_test_config_with_handler]
class MyComposeTestWithHandler {
    private val customConfig = ComposeUiTestConfig(
        failurePolicy = TestFailurePolicy(
            screenshotCaptureMode = TestFailurePolicy.CaptureMode.Enabled,
            failureHandlers = listOf(
                TestFailureHandler { context ->
                    val screenshot = context.artifacts.firstOrNull {
                        it.type == FailureArtifact.Type.Screenshot
                    }
                    // ...
                }
            )
        )
    )

    @get:Rule
    val rule = createComposeRule(config = customConfig)

    // ...
}
// [END android_compose_test_config_with_handler]
