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

import androidx.activity.ComponentActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.TestMode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.example.compose.snippets.R
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// [START android_compose_testing_common_patterns_custom_semantics_key]
// Creates a semantics property of type Long.
val PickedDateKey = SemanticsPropertyKey<Long>("PickedDate")
var SemanticsPropertyReceiver.pickedDate by PickedDateKey
// [END android_compose_testing_common_patterns_custom_semantics_key]

// [START android_compose_testing_common_patterns_componentactivity]
class MyComposeTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun myTest() {
        // Start the app.
        composeTestRule.setContent {
            MyAppTheme {
                MainScreen(uiState = exampleUiState, /*...*/)
            }
        }
        val continueLabel = composeTestRule.activity.getString(R.string.next)
        composeTestRule.onNodeWithText(continueLabel).performClick()
    }
}
// [END android_compose_testing_common_patterns_componentactivity]

// [START android_compose_testing_common_patterns_state_restoration]
class MyStateRestorationTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun onRecreation_stateIsRestored() {
        val restorationTester = StateRestorationTester(composeTestRule)

        restorationTester.setContent { MainScreen() }

        // TODO: Run actions that modify the state

        // Trigger a recreation.
        restorationTester.emulateSavedInstanceStateRestore()

        // TODO: Verify that state has been correctly restored.
    }
}
// [END android_compose_testing_common_patterns_state_restoration]

class CustomSemanticsUsageAndAssertion {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    fun CustomSemanticsUsage() {
        // [START android_compose_testing_common_patterns_custom_semantics_usage]
        val datePickerValue by remember { mutableStateOf(0L) }
        MyCustomDatePicker(
            modifier = Modifier.semantics { pickedDate = datePickerValue }
        )
        // [END android_compose_testing_common_patterns_custom_semantics_usage]
    }

    @Test
    fun customSemanticsAssertion() {
        // [START android_compose_testing_common_patterns_custom_semantics_assertion]
        composeTestRule
            .onNode(SemanticsMatcher.expectValue(PickedDateKey, 1445378400)) // 2015-10-21
            .assertExists()
        // [END android_compose_testing_common_patterns_custom_semantics_assertion]
    }
}

@Composable
private fun MyAppTheme(content: @Composable () -> Unit) {
    content()
}

@Composable
private fun MainScreen(uiState: Any? = null) {
    Text("MainScreen")
}

private val exampleUiState = Any()

@Composable
private fun MyCustomDatePicker(modifier: Modifier = Modifier) {
    Text("DatePicker", modifier = modifier)
}

@OptIn(ExperimentalTestApi::class)
class SnapshotInvariantSnippets {

    // [START android_compose_testing_common_patterns_snapshot_invariant]
    @Test
    fun checkoutFlow_neverShowsLoadingAndError() = runComposeUiTest {
        val viewModel = CheckoutViewModel()
        setContent { CheckoutScreen(viewModel) }

        // Runs on every snapshot apply until the test finishes.
        runOnEachSnapshotApply {
            val state = viewModel.uiState
            assertFalse(
                "Cannot be loading and in error state simultaneously",
                state.isLoading && state.error != null,
            )
        }

        onNodeWithText("Apply coupon").performClick()
        onNodeWithText("Submit").performClick()

        // Keep UI assertions at checkpoints.
        onNodeWithText("Order confirmed").assertIsDisplayed()
    }
    // [END android_compose_testing_common_patterns_snapshot_invariant]

    // [START android_compose_testing_common_patterns_snapshot_invariant_scoped]
    fun <R> ComposeUiTest.withSnapshotInvariant(
        assertion: () -> Unit,
        block: () -> R,
    ): R {
        val handle = runOnEachSnapshotApply(assertion)
        try {
            return block()
        } finally {
            handle.dispose()
        }
    }

    @Test
    fun cartUpdates_itemCountNeverDropsBelowZero() = runComposeUiTest {
        val viewModel = CartViewModel()
        setContent { CartScreen(viewModel) }

        withSnapshotInvariant(
            assertion = {
                assertTrue("Count must be non-negative", viewModel.itemCount >= 0)
            }
        ) {
            onNodeWithTag("add").performClick()
            onNodeWithTag("remove").performClick()
        }
    }
    // [END android_compose_testing_common_patterns_snapshot_invariant_scoped]
}

// [START android_compose_testing_common_patterns_test_mode_check]
@Composable
fun SwipeableCardHint() {
    val offsetX = remember { Animatable(0f) }
    if (!TestMode.isInTestMode()) {
        LaunchedEffect(Unit) {
            repeat(3) {
                offsetX.animateTo(40f, tween(durationMillis = 300))
                offsetX.animateTo(0f, tween(durationMillis = 300))
            }
        }
    }
}
// [END android_compose_testing_common_patterns_test_mode_check]

// [START android_compose_testing_common_patterns_test_mode_custom_flag]
class CarouselTestMode(
    val isAutoAdvanceDisabled: Boolean = false,
) : AbstractCoroutineContextElement(Key), TestMode.Element {
    companion object Key : CoroutineContext.Key<CarouselTestMode>
}

@Composable
fun AutoAdvancingCarousel() {
    val isAutoAdvanceDisabled =
        TestMode.current(CarouselTestMode)?.isAutoAdvanceDisabled == true
    var page by remember { mutableIntStateOf(0) }

    if (!isAutoAdvanceDisabled) {
        // Auto advancing carousel logic
    }
    Text("Page ${page + 1} of 3")
}
// [END android_compose_testing_common_patterns_test_mode_custom_flag]

class TestModeSnippets {

    // [START android_compose_testing_common_patterns_test_mode_custom_flag_test]
    @Test
    fun carousel_autoAdvanceDisabled() = runComposeUiTest(
        config = ComposeUiTestConfig(
            effectContext = CarouselTestMode(isAutoAdvanceDisabled = true)
        )
    ) {
        setContent { AutoAdvancingCarousel() }
        onNodeWithText("Page 1 of 3").assertIsDisplayed()
    }
    // [END android_compose_testing_common_patterns_test_mode_custom_flag_test]

    // [START android_compose_testing_common_patterns_test_mode_disabled]
    @Test
    fun swipeableCardHint_testModeDisabled() = runComposeUiTest(
        config = ComposeUiTestConfig(effectContext = TestMode.Disabled)
    ) {
        setContent { SwipeableCardHint() }
        // TestMode.isInTestMode() returns false here.
    }
    // [END android_compose_testing_common_patterns_test_mode_disabled]
}

private data class CheckoutUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
)

private class CheckoutViewModel {
    var uiState by mutableStateOf(CheckoutUiState())
}

@Composable
private fun CheckoutScreen(viewModel: CheckoutViewModel) {
    Text("Order confirmed")
}

private class CartViewModel {
    var itemCount by mutableIntStateOf(0)
}

@Composable
private fun CartScreen(viewModel: CartViewModel) {
    Text("${viewModel.itemCount}")
}
