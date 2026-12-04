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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.robolectric.Shadows.shadowOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import com.example.compose.preview.wasm.registry.PreviewFontWeights
import com.example.compose.preview.wasm.registry.SnippetRegistry
import com.example.compose.preview.wasm.registry.previewFrameFor
import com.example.compose.preview.wasm.registry.previewFrameIds
import com.example.compose.preview.wasm.registry.previewTypography
import com.example.compose.snippets.R
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoboVideoOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.recordRoboVideo
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

internal const val PreviewRobolectricSdk = 36
private const val RecordingFps = 25
private const val RecordingFrameMillis = 1_000L / RecordingFps

private val PreviewColorScheme = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E0E0),
    onPrimaryContainer = Color(0xFF1F1F1F),
    secondary = Color(0xFF5F6368),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EAED),
    onSecondaryContainer = Color(0xFF1F1F1F),
    tertiary = Color(0xFF3C4043),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDADCE0),
    onTertiaryContainer = Color(0xFF1F1F1F),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1F1F1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F1F1F),
    surfaceVariant = Color(0xFFF1F3F4),
    onSurfaceVariant = Color(0xFF5F6368),
    surfaceTint = Color(0xFF5F6368),
    surfaceDim = Color(0xFFDCDCDC),
    surfaceBright = Color(0xFFF8F9FA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F6F6),
    surfaceContainer = Color(0xFFF0F1F2),
    surfaceContainerHigh = Color(0xFFEAEBED),
    surfaceContainerHighest = Color(0xFFE2E3E5),
    inverseSurface = Color(0xFF303030),
    inverseOnSurface = Color(0xFFF1F1F1),
    inversePrimary = Color(0xFFC6C6C6),
    outline = Color(0xFF80868B),
    outlineVariant = Color(0xFFDADCE0)
)

/**
 * Roboto Flex, loaded from the same variable font file the WASM runner fetches, with one entry
 * per weight pinned to its `wght` axis value. See [previewTypography].
 */
@OptIn(ExperimentalTextApi::class)
internal val PreviewFontFamily = FontFamily(
    PreviewFontWeights.map { weight ->
        Font(
            resId = R.font.robotoflex_variable,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    }
)

/**
 * Sets the Robolectric device size before the compose rule launches its activity, so each snippet
 * (including dialogs, which size themselves against the window) lays out in its PreviewFrame.
 */
private class DeviceQualifiersRule(private val qualifiers: String) : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            RuntimeEnvironment.setQualifiers(qualifiers)
            base.evaluate()
        }
    }
}

/**
 * Captures `<region_tag>.png` for every snippet in [SnippetRegistry] (interactive) and
 * [StaticSnippetRegistry] (static only), and a `<region_tag>.gif` recording, encoded to MP4
 * afterwards, for the ones in [SnippetRecordings]. There's one test per snippet, on a device sized
 * to the snippet's PreviewFrame at xhdpi (so the default 384x216dp frame is 768x432).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [PreviewRobolectricSdk])
class PreviewScreenshotTest(private val snippetId: String) {

    private val frame = StaticSnippetRegistry.frames[snippetId] ?: previewFrameFor(snippetId)
    private val orientation = if (frame.widthDp >= frame.heightDp) "land" else "port"
    private val composeTestRule = createComposeRule()

    @get:Rule
    val rules: RuleChain = RuleChain
        .outerRule(DeviceQualifiersRule("w${frame.widthDp}dp-h${frame.heightDp}dp-$orientation-xhdpi"))
        .around(composeTestRule)

    private fun getOutputDir(): File {
        var dir: File? = File(".").canonicalFile
        while (dir != null && !File(dir, "settings.gradle.kts").exists()) {
            dir = dir.parentFile
        }
        val root = dir ?: File(".")
        val screenshotsDir = File(root, "preview/wasm/src/wasmJsMain/resources/screenshots")
        screenshotsDir.mkdirs()
        return screenshotsDir
    }

    private fun setSnippetContent() {
        val snippet = SnippetRegistry.snippets[snippetId]
            ?: StaticSnippetRegistry.snippets.getValue(snippetId)
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MaterialExpressiveTheme(
                colorScheme = PreviewColorScheme,
                typography = previewTypography(PreviewFontFamily),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0xFFFFFFFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    snippet()
                }
            }
        }
    }

    @Test
    fun capture() {
        setSnippetContent()
        // Let entry animations, async fonts/images and lazy lists settle before capturing.
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.mainClock.advanceTimeByFrame()
        val filePath = File(getOutputDir(), "$snippetId.png").absolutePath
        val interaction = PreviewInteractions[snippetId]
            ?: PreviewTapTargets[snippetId]?.let { t -> { clickOn(t) } }
        if (interaction == null) {
            composeTestRule.onRoot().captureRoboImage(filePath = filePath)
        } else {
            composeTestRule.interaction()
            // Let the popup window attach (Robolectric runs the main looper in paused mode).
            repeat(3) {
                composeTestRule.mainClock.advanceTimeByFrame()
                shadowOf(Looper.getMainLooper()).idle()
            }
            composeTestRule.mainClock.advanceTimeBy(1_000)
            composeTestRule.mainClock.advanceTimeByFrame()
            // Capture every window, so popups such as an open menu are included.
            captureScreenRoboImage(filePath = filePath)
        }
    }

    /**
     * Records `<region_tag>.gif` for snippets in [SnippetRecordings] by playing their interaction
     * script. `encodePreviewVideos` (which runs after `recordRoborazziDebug`) converts it to
     * `<region_tag>.mp4`, the static preview DAC shows for animation snippets.
     */
    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun record() {
        val recording = SnippetRecordings[snippetId]
        assumeTrue("$snippetId has no recording", recording != null)
        checkNotNull(recording)
        setSnippetContent()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onRoot().recordRoboVideo(
            composeTestRule,
            File(getOutputDir(), "$snippetId.gif").absolutePath,
            RoboVideoOptions(
                fps = RecordingFps,
                // Stop when the script ends instead of recording until the UI settles (3 s by
                // default), so infinite transitions loop cleanly after exactly one cycle.
                settleTimeoutMillis = 0L,
                backgroundColor = 0xFFFFFFFF.toInt(),
            ),
        ) {
            recording.steps.forEach { step ->
                when (step) {
                    is PreviewStep.Wait -> delay(step.millis)
                    is PreviewStep.Click -> clickTarget(step.text).performClick()
                    is PreviewStep.Press -> {
                        val target = clickTarget(null)
                        target.performTouchInput { down(center) }
                        delay(step.millis)
                        target.performTouchInput { up() }
                    }
                    is PreviewStep.Drag -> {
                        val root = composeTestRule.onRoot()
                        val steps = (step.durationMillis / RecordingFrameMillis).toInt().coerceAtLeast(1)
                        val stepMillis = step.durationMillis / steps
                        root.performTouchInput {
                            down(Offset(width * step.startXFraction, height * step.startYFraction))
                        }
                        for (i in 1..steps) {
                            delay(stepMillis)
                            val fraction = i.toFloat() / steps
                            val xFraction =
                                step.startXFraction + (step.endXFraction - step.startXFraction) * fraction
                            val yFraction =
                                step.startYFraction + (step.endYFraction - step.startYFraction) * fraction
                            root.performTouchInput {
                                moveTo(Offset(width * xFraction, height * yFraction), delayMillis = 0L)
                            }
                        }
                        // Hold briefly before lifting so VelocityTracker doesn't trigger a fling overshoot.
                        delay(RecordingFrameMillis * 2)
                        root.performTouchInput { up() }
                    }
                    is PreviewStep.Slide -> {
                        val slider = composeTestRule.onNode(
                            SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)
                        )
                        val steps = (step.durationMillis / RecordingFrameMillis).toInt().coerceAtLeast(1)
                        val stepMillis = step.durationMillis / steps
                        for (i in 1..steps) {
                            delay(stepMillis)
                            val fraction = i.toFloat() / steps
                            val value = step.from + (step.to - step.from) * fraction
                            slider.performSemanticsAction(SemanticsActions.SetProgress) { setProgress ->
                                setProgress(value)
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * The node showing [text], or the snippet's only clickable node when [text] is null. Fails if
     * there's more than one clickable node, rather than recording a video that doesn't animate.
     */
    private fun clickTarget(text: String?): SemanticsNodeInteraction =
        if (text != null) {
            composeTestRule.onNodeWithText(text)
        } else {
            composeTestRule.onNode(hasClickAction())
        }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun snippetIds(): List<Array<Any>> {
            // Recordings and frames are keyed separately from the registry, so catch typos or
            // renamed region tags here instead of silently skipping a recording (a 404 on DAC) or
            // capturing a cropped screenshot in the default frame.
            val unregistered = SnippetRecordings.keys - SnippetRegistry.snippets.keys
            require(unregistered.isEmpty()) {
                "SnippetRecordings has IDs that aren't in SnippetRegistry: $unregistered"
            }
            val unregisteredFrames = previewFrameIds - SnippetRegistry.snippets.keys
            require(unregisteredFrames.isEmpty()) {
                "SnippetPreviewFrames has IDs that aren't in SnippetRegistry: $unregisteredFrames"
            }
            val withoutFrame = SnippetRecordings.keys - previewFrameIds
            require(withoutFrame.isEmpty()) {
                "Recorded snippets need a frame in SnippetPreviewFrames: $withoutFrame"
            }
            // Tap targets are keyed separately from the registry, so catch typos or renamed region
            // tags here instead of silently capturing the untapped state.
            val unregisteredInteractions =
                PreviewTapTargets.keys + PreviewInteractions.keys - SnippetRegistry.snippets.keys
            require(unregisteredInteractions.isEmpty()) {
                "Tap targets or interactions have IDs that aren't in SnippetRegistry: $unregisteredInteractions"
            }
            // A region tag has one preview on DAC: interactive or static, not both.
            val inBothRegistries = SnippetRegistry.snippets.keys intersect StaticSnippetRegistry.snippets.keys
            require(inBothRegistries.isEmpty()) {
                "These IDs are in both SnippetRegistry and StaticSnippetRegistry; keep each in one: " +
                    "$inBothRegistries"
            }
            val unregisteredStaticFrames = StaticSnippetRegistry.frames.keys - StaticSnippetRegistry.snippets.keys
            require(unregisteredStaticFrames.isEmpty()) {
                "StaticSnippetRegistry.frames has IDs that aren't in StaticSnippetRegistry.snippets: " +
                    "$unregisteredStaticFrames"
            }
            return (SnippetRegistry.snippets.keys + StaticSnippetRegistry.snippets.keys).map { arrayOf(it) }
        }
    }
}

/**
 * Snippets whose static preview shows the result of tapping a control, keyed by region tag. The
 * value is the control's text or content description. Use it when the snippet's starting state
 * doesn't show the component, for example a menu that opens from an icon button. The live preview
 * still starts in the snippet's starting state.
 */
private val PreviewTapTargets = mapOf(
    "android_compose_components_minimaldropdownmenu" to "More options",
    "android_compose_components_longbasicdropdownmenu" to "More options",
    "android_compose_components_dropdownmenuwithdetails" to "More options",
    "android_compose_components_indeterminateindicator" to "Start loading",
    "android_compose_components_partialbottomsheet" to "Display partial bottom sheet",
    "android_compose_components_detaileddrawerexample" to "Menu",
    // The advanced rich tooltip opens when its icon button is tapped.
    "android_compose_components_advancedrichtooltipexample" to "Open camera",
    "android_compose_expressive_components_groupedmenusample" to "Localized description",
    "android_compose_expressive_components_floatingactionbuttonmenu" to "Toggle menu",
    // Capture the docked date picker open, below its text field.
    "android_compose_components_datepicker_docked" to "Select date",
)

/**
 * Snippets whose static preview needs an interaction other than a single tap (several taps, a long
 * press, typing, swiping, or waiting for progress), keyed by region tag. Each entry runs instead of
 * [PreviewTapTargets], before the shared settle and whole-screen capture. The live preview still
 * starts in the snippet's starting state.
 */
private val PreviewInteractions: Map<String, ComposeContentTestRule.() -> Unit> = mapOf(
    // Show the selected (filled) state of the toggle.
    "android_compose_components_togglebuttonexample" to { clickOn("Unselected icon button.") },
    // Show a non-zero count instead of "advanced by 0 frames".
    "android_compose_components_momentaryiconbuttons" to {
        repeat(5) { clickOn("Increase count button") }
    },
    // A multi-select button with two options picked, as in M3 and the DAC figure.
    "android_compose_components_multichoicesegmentedbutton" to {
        clickOn("Directions Walk")
        clickOn("Directions Bus")
    },
    // Show the selected state with its leading check icon.
    "android_compose_components_filterchip" to { clickOn("Filter chip") },
    // Check "Option 1" (the second checkbox, after "Select all") so the parent shows the
    // indeterminate state. The child checkboxes have no text of their own to tap.
    "android_compose_components_checkbox_parent" to {
        onAllNodes(isToggleable())[1].performSemanticsAction(SemanticsActions.OnClick)
    },
    // Tooltips open on long press, not on click.
    "android_compose_components_plaintooltipexample" to {
        onNode(hasContentDescription("Add to favorites")).performTouchInput { longClick() }
    },
    "android_compose_components_richtooltipexample" to {
        onNode(hasContentDescription("Show more information")).performTouchInput { longClick() }
    },
    // Show the bar partly filled: progress advances 1% every 100ms after the tap.
    "android_compose_components_determinateindicator" to {
        onNodeWithText("Start loading").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(4_000)
    },
    // Expand the search bar and type a query, so the suggestions show.
    "android_compose_components_simple_searchbar" to {
        onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(1_000)
        onNode(hasSetTextAction()).performTextInput("a")
    },
    // Expand the search bar to show the customized suggestions.
    "android_compose_components_customizable_searchbar" to {
        onAllNodes(hasSetTextAction())[0].performSemanticsAction(SemanticsActions.OnClick)
    },
    // Pull the list down past the threshold, and capture while it refreshes (1.5s).
    "android_compose_components_pull_to_refresh_basic" to {
        onRoot().performTouchInput { swipeDown(startY = top + 10f, endY = bottom, durationMillis = 300) }
    },
    // Hold the first item part way through a swipe towards the start, showing the remove action.
    "android_compose_components_swipeitemexample" to {
        onNodeWithText("Pay bills").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(-width * 0.04f, 0f), delayMillis = 16) }
        }
    },
    "android_compose_components_swipecarditemexample" to {
        onNodeWithText("Pay bills").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(-width * 0.04f, 0f), delayMillis = 16) }
        }
    },
    // The button text is "$currentPage Page\nOpen modal rail".
    "android_compose_expressive_components_dismissiblemodalwidenavigationrailexample" to {
        onNodeWithText("Open modal rail", substring = true).performSemanticsAction(SemanticsActions.OnClick)
    },
)

private fun ComposeContentTestRule.clickOn(label: String) {
    onNode(hasText(label) or hasContentDescription(label))
        .performSemanticsAction(SemanticsActions.OnClick)
    mainClock.advanceTimeByFrame()
}
