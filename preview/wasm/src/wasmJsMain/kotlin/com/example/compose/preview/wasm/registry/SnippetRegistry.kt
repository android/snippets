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

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.example.compose.preview.wasm.registry

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.compose.snippets.R
import com.example.compose.snippets.animations.AnimatableSimple
import com.example.compose.snippets.animations.AnimateAsStateSimple
import com.example.compose.snippets.animations.AnimateElevation
import com.example.compose.snippets.animations.AnimateOffset
import com.example.compose.snippets.animations.AnimatePadding
import com.example.compose.snippets.animations.AnimateSizeChange
import com.example.compose.snippets.animations.AnimateTextColor
import com.example.compose.snippets.animations.AnimatedContentExampleSwitch
import com.example.compose.snippets.animations.AnimatedVisibilityCookbook
import com.example.compose.snippets.animations.AnimatedVisibilityCookbook_ModifierAlpha
import com.example.compose.snippets.animations.AnimationLayout
import com.example.compose.snippets.animations.RememberInfiniteTransitionSimple
import com.example.compose.snippets.animations.SmoothAnimateText
import com.example.compose.snippets.animations.UpdateTransitionAnimatedVisibility
import com.example.compose.snippets.components.AdvancedRichTooltipExample
import com.example.compose.snippets.components.AlertDialogExample
import com.example.compose.snippets.components.AppIcons
import com.example.compose.snippets.components.AssistChipExample
import com.example.compose.snippets.components.BadgeExample
import com.example.compose.snippets.components.BadgeInteractiveExample
import com.example.compose.snippets.components.BottomAppBarExample
import com.example.compose.snippets.components.ButtonGroupSample
import com.example.compose.snippets.components.ButtonWithIconSample
import com.example.compose.snippets.components.CarouselExample
import com.example.compose.snippets.components.CarouselExample_MultiBrowse
import com.example.compose.snippets.components.CenterAlignedTopAppBarExample
import com.example.compose.snippets.components.CheckboxMinimalExample
import com.example.compose.snippets.components.CheckboxParentExample
import com.example.compose.snippets.components.CircularProgressIndicatorSample
import com.example.compose.snippets.components.CircularWavyProgressIndicatorSample
import com.example.compose.snippets.components.ContainedLoadingIndicatorSample
import com.example.compose.snippets.components.CustomizableSearchBarExample
import com.example.compose.snippets.components.DatePickerDocked
import com.example.compose.snippets.components.DatePickerModal
import com.example.compose.snippets.components.DatePickerModalInput
import com.example.compose.snippets.components.DateRangePickerModal
import com.example.compose.snippets.components.DialExample
import com.example.compose.snippets.components.DeterminateLoadingIndicatorSample
import com.example.compose.snippets.components.DialogWithImage
import com.example.compose.snippets.components.DismissibleModalWideNavigationRailSample
import com.example.compose.snippets.components.DropdownMenuWithDetails
import com.example.compose.snippets.components.ElevatedButtonExample
import com.example.compose.snippets.components.ElevatedCardExample
import com.example.compose.snippets.components.ElevatedFilterChipWithCornerMorphingSample
import com.example.compose.snippets.components.ElevatedToggleButtonSample
import com.example.compose.snippets.components.EnterAlwaysTopAppBar
import com.example.compose.snippets.components.Example
import com.example.compose.snippets.components.ExitUntilCollapsedCenterAlignedLargeFlexibleTopAppBar
import com.example.compose.snippets.components.ExitUntilCollapsedCenterAlignedMediumFlexibleTopAppBar
import com.example.compose.snippets.components.ExpandableHorizontalFloatingToolbarSample
import com.example.compose.snippets.components.ExpandableVerticalFloatingToolbarSample
import com.example.compose.snippets.components.ExtendedExample
import com.example.compose.snippets.components.FilledButtonExample
import com.example.compose.snippets.components.FilledCardExample
import com.example.compose.snippets.components.FilledSplitButtonSample
import com.example.compose.snippets.components.FilledTonalButtonExample
import com.example.compose.snippets.components.FilterChipExample
import com.example.compose.snippets.components.FilterChipWithCornerMorphingSample
import com.example.compose.snippets.components.FlexibleBottomAppBarSample
import com.example.compose.snippets.components.FloatingActionButtonMenuSample
import com.example.compose.snippets.components.GroupedMenuSample
import com.example.compose.snippets.components.HorizontalDividerExample
import com.example.compose.snippets.components.IconButtonWithAnimatedShapeSample
import com.example.compose.snippets.components.IconToggleButtonWithAnimatedShapeSample
import com.example.compose.snippets.components.IndeterminateCircularIndicator
import com.example.compose.snippets.components.IndeterminateCircularProgressIndicatorSample
import com.example.compose.snippets.components.IndeterminateCircularWavyProgressIndicatorSample
import com.example.compose.snippets.components.IndeterminateLinearProgressIndicatorSample
import com.example.compose.snippets.components.IndeterminateLinearWavyProgressIndicatorSample
import com.example.compose.snippets.components.InputChipExample
import com.example.compose.snippets.components.InputExample
import com.example.compose.snippets.components.InputChipWithCornerMorphingSample
import com.example.compose.snippets.components.LargeButtonWithIconSample
import com.example.compose.snippets.components.LargeExample
import com.example.compose.snippets.components.LargeToggleButtonWithIconSample
import com.example.compose.snippets.components.LargeTopAppBarExample
import com.example.compose.snippets.components.LinearDeterminateIndicator
import com.example.compose.snippets.components.LinearProgressIndicatorSample
import com.example.compose.snippets.components.LinearWavyProgressIndicatorSample
import com.example.compose.snippets.components.LoadingIndicatorSample
import com.example.compose.snippets.components.LongBasicDropdownMenu
import com.example.compose.snippets.components.MediumButtonWithIconSample
import com.example.compose.snippets.components.MediumFloatingActionButtonSample
import com.example.compose.snippets.components.MediumToggleButtonWithIconSample
import com.example.compose.snippets.components.MediumTopAppBarExample
import com.example.compose.snippets.components.MinimalDialog
import com.example.compose.snippets.components.MinimalDropdownMenu
import com.example.compose.snippets.components.ModalWideNavigationRailSample
import com.example.compose.snippets.components.MomentaryIconButtonExample
import com.example.compose.snippets.components.MultiChoiceSegmentedButton
import com.example.compose.snippets.components.MultiSelectConnectedButtonGroupSample
import com.example.compose.snippets.components.NavigationBarExample
import com.example.compose.snippets.components.NavigationDrawerExamples
import com.example.compose.snippets.components.NavigationRailExample
import com.example.compose.snippets.components.OutlinedButtonExample
import com.example.compose.snippets.components.OutlinedCardExample
import com.example.compose.snippets.components.OutlinedTextFieldSample
import com.example.compose.snippets.components.OutlinedToggleButtonSample
import com.example.compose.snippets.components.PartialBottomSheet
import com.example.compose.snippets.components.PlainTooltipExample
import com.example.compose.snippets.components.PullToRefreshBasicPreview
import com.example.compose.snippets.components.RadioButtonSingleSelection
import com.example.compose.snippets.components.RangeSliderExample
import com.example.compose.snippets.components.RichTooltipExample
import com.example.compose.snippets.components.ScaffoldExample
import com.example.compose.snippets.components.ScrollableHorizontalFloatingToolbarSample
import com.example.compose.snippets.components.ShortNavigationBarSample
import com.example.compose.snippets.components.ShortNavigationBarWithHorizontalItemsSample
import com.example.compose.snippets.components.SimpleCenterAlignedTopAppBarWithSubtitle
import com.example.compose.snippets.components.SimpleSearchBarExample
import com.example.compose.snippets.components.SingleChoiceSegmentedButton
import com.example.compose.snippets.components.SingleSelectConnectedButtonGroupSample
import com.example.compose.snippets.components.SliderAdvancedExample
import com.example.compose.snippets.components.SliderMinimalExample
import com.example.compose.snippets.components.SmallExample
import com.example.compose.snippets.components.SmallTopAppBarExample
import com.example.compose.snippets.components.SquareToggleButtonSample
import com.example.compose.snippets.components.SuggestionChipExample
import com.example.compose.snippets.components.SwipeItemExample
import com.example.compose.snippets.components.SwipeItemWithAnimationExample
import com.example.compose.snippets.components.SwitchMinimalExample
import com.example.compose.snippets.components.SwitchWithCustomColors
import com.example.compose.snippets.components.SwitchWithIconExample
import com.example.compose.snippets.components.TextButtonExample
import com.example.compose.snippets.components.TextFieldSample
import com.example.compose.snippets.components.ToggleButtonSample
import com.example.compose.snippets.components.ToggleButtonWithIconSample
import com.example.compose.snippets.components.ToggleIconButtonExample
import com.example.compose.snippets.components.TonalSplitButtonSample
import com.example.compose.snippets.components.TonalToggleButtonSample
import com.example.compose.snippets.components.VerticalDividerExample
import com.example.compose.snippets.components.WideNavigationRailResponsiveSample
import com.example.compose.snippets.components.XLargeButtonWithIconSample
import com.example.compose.snippets.components.XLargeToggleButtonWithIconSample
import com.example.compose.snippets.components.XSmallButtonWithIconSample
import com.example.compose.snippets.components.XSmallToggleButtonWithIconSample
import com.example.compose.snippets.text.AlphaBrushSnippet
import com.example.compose.snippets.text.AnnotatedStringBrushSnippet
import com.example.compose.snippets.text.BasicMarqueeSample
import com.example.compose.snippets.text.TextShadow
import com.example.compose.snippets.text.TextStyledBrushSnippet
import kotlinx.datetime.LocalTime

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    // A Column rather than a Box so snippets that emit several top-level elements (for example
    // CheckboxMinimalExample's Row followed by a Text) stack instead of drawing on top of each
    // other.
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}

/**
 * Centers [content] vertically without horizontal padding, for components such as carousels that
 * span the screen width and set their own `contentPadding`.
 */
@Composable
private fun EdgeToEdgeBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        content()
    }
}

/**
 * Shows [dialog] open, over a button that reopens it. The snippets' dismiss and confirm callbacks
 * then close the dialog like they do in an app, and the button gives the scrim real content to dim.
 */
@Composable
private fun ReopenableDialog(buttonText: String, dialog: @Composable (onClose: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(true) }
    CenteredBox {
        Button(onClick = { open = true }) { Text(buttonText) }
    }
    if (open) dialog { open = false }
}

/**
 * Draws a snippet that fills its parent (for example a `fillMaxSize()` color box) in a card-sized,
 * rounded area instead of the whole preview.
 */
@Composable
private fun ValueAnimationStage(height: Dp = 158.dp, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.size(width = 280.dp, height = height).clip(RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Flips `AnimatableSimple`'s `ok` flag, and replays it from the start (re-keying it so a new
 * `Animatable` starts gray again).
 */
@Composable
private fun AnimatableSimplePreview() {
    var ok by remember { mutableStateOf(true) }
    var replays by remember { mutableIntStateOf(0) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ValueAnimationStage(height = 120.dp) { key(replays) { AnimatableSimple(ok) } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { ok = !ok }) { Text("Toggle ok") }
            OutlinedButton(onClick = { replays++ }) { Text("Replay") }
        }
    }
}

/**
 * The area, in dp, a snippet preview is laid out in.
 *
 * The Roborazzi screenshot is captured on a device of exactly this size, and the live WASM preview
 * scales its density so this area fills the DAC stage. Both renderers therefore show the same
 * layout, and components that need more room than [DefaultPreviewFrame] (dialogs and pickers)
 * are zoomed out rather than clipped.
 */
data class PreviewFrame(val widthDp: Int, val heightDp: Int)

/** 16:9, matching the default 270px-tall DAC stage at 1.25x. */
val DefaultPreviewFrame = PreviewFrame(widthDp = 384, heightDp = 216)

/**
 * 16:9 frame for the animation quick guide snippets. They're written for a phone-sized screen
 * (for example a box that grows from 200dp to 400dp tall), so they need more room than
 * [DefaultPreviewFrame].
 */
val AnimationPreviewFrame = PreviewFrame(widthDp = 768, heightDp = 432)

/**
 * Custom frames for snippets that don't fit [DefaultPreviewFrame] (for example dialogs, pickers,
 * and scrollable layouts), plus explicit [DefaultPreviewFrame] entries for recorded component
 * snippets so `PreviewScreenshotTest` can verify every recording chose a frame intentionally.
 * Keep 16:9 where possible so the static image fills the DAC stage. Date pickers have no
 * landscape layout, so they use a portrait frame; give their DAC page a taller `preview_height`
 * (about 560px).
 */
private val SnippetPreviewFrames: Map<String, PreviewFrame> = mapOf(
    "android_compose_components_alertdialog" to PreviewFrame(576, 324),
    // The image dialog card is about 330dp tall.
    "android_compose_components_dialogwithimage" to PreviewFrame(640, 360),
    // Carousel items are 205dp tall plus padding, so they need more than the default 216dp.
    "android_compose_carousel_multi_browse_basic" to PreviewFrame(512, 288),
    "android_compose_carousel_uncontained_basic" to PreviewFrame(512, 288),
    "android_compose_components_dial" to PreviewFrame(768, 432),
    "android_compose_components_input" to PreviewFrame(640, 360),
    "android_compose_components_datepicker_modal" to PreviewFrame(400, 640),
    "android_compose_components_datepicker_inputmodal" to PreviewFrame(400, 640),
    "android_compose_components_datepicker_range" to PreviewFrame(400, 640),
    // The docked picker opens in a popup below its text field, so it needs the same tall frame.
    "android_compose_components_datepicker_docked" to PreviewFrame(400, 640),
    // Wide navigation rails have a header and 3 items that need more vertical room than 216dp.
    "android_compose_expressive_components_widenavigationrailexample" to PreviewFrame(640, 360),
    "android_compose_expressive_components_modalwidenavigationrailexample" to PreviewFrame(640, 360),
    // A full screen with top and bottom app bars, a FAB and three paragraphs of body text.
    "android_compose_components_scaffold" to PreviewFrame(360, 640),
    // The static preview opens the sheet, which partially expands to half the screen height, so a
    // portrait frame shows it as it appears on a phone.
    "android_compose_components_partialbottomsheet" to PreviewFrame(360, 640),
    // These menus are captured open (see PreviewTapTargets in PreviewScreenshotTest), and the
    // detailed menu is about 275dp tall.
    "android_compose_components_longbasicdropdownmenu" to PreviewFrame(576, 324),
    "android_compose_components_dropdownmenuwithdetails" to PreviewFrame(576, 324),
    // Captured with the drawer open (see PreviewTapTargets); the 360dp sheet needs a wider screen.
    "android_compose_components_detaileddrawerexample" to PreviewFrame(576, 324),
    // The advanced rich tooltip has a title, two lines of text and an action, below its icon.
    "android_compose_components_advancedrichtooltipexample" to PreviewFrame(576, 324),
    "android_compose_animation_cookbook_visibility" to AnimationPreviewFrame,
    "android_compose_animation_cookbook_visibility_alpha" to AnimationPreviewFrame,
    "android_compose_animation_size_change" to AnimationPreviewFrame,
    "android_compose_animation_offset_change" to AnimationPreviewFrame,
    "android_compose_animation_layout_offset" to AnimationPreviewFrame,
    "android_compose_animation_padding" to AnimationPreviewFrame,
    "android_compose_animation_cookbook_elevation" to AnimationPreviewFrame,
    "android_compose_animation_cookbook_text" to AnimationPreviewFrame,
    "android_compose_animation_cookbook_text_color" to AnimationPreviewFrame,
    "android_compose_animation_cookbook_animated_content" to AnimationPreviewFrame,
    // Style text: small 16:9 frames, so the text fills a short DAC stage at 1.25x.
    "android_compose_text_shadow" to PreviewFrame(256, 144),
    "android_compose_text_alpha_brush" to PreviewFrame(288, 162),
    "android_compose_text_brush" to PreviewFrame(320, 180),
    "android_compose_text_annotatedstring_brush" to PreviewFrame(320, 180),
    // Fits the snippet's 400dp-wide marquee and its outline.
    "android_compose_text_marquee" to PreviewFrame(480, 270),
    "android_compose_expressive_components_singleselectconnectedbuttongroup" to PreviewFrame(640, 360),
    "android_compose_expressive_components_multiselectconnectedbuttongroup" to PreviewFrame(640, 360),
    "android_compose_expressive_components_groupedmenusample" to PreviewFrame(640, 360),
    "android_compose_expressive_components_dismissiblemodalwidenavigationrailexample" to PreviewFrame(640, 360),
    "android_compose_expressive_components_flexiblebottomappbar" to PreviewFrame(640, 360),
    "android_compose_expressive_components_floatingactionbuttonmenu" to PreviewFrame(360, 640),
    "android_compose_expressive_components_expandablehorizontalfloatingtoolbar" to PreviewFrame(360, 480),
    "android_compose_expressive_components_expandableverticalfloatingtoolbar" to PreviewFrame(360, 480),
    "android_compose_expressive_components_scrollablehorizontalfloatingtoolbar" to PreviewFrame(360, 480),
    // Scrollable top app bars need vertical space so collapse/expand behavior is clearly visible.
    "android_compose_expressive_components_alwaysentertopappbar" to PreviewFrame(360, 480),
    "android_compose_expressive_components_exituntilcollapsedtopappbar" to PreviewFrame(360, 480),
    "android_compose_expressive_components_exituntilcollapsedlargetopappbar" to PreviewFrame(360, 480),
    // Recorded loading and progress indicators fit DefaultPreviewFrame, matching adjacent static
    // progress previews at the same scale.
    "android_compose_expressive_components_loadingindicator" to DefaultPreviewFrame,
    "android_compose_expressive_components_containedloadingindicator" to DefaultPreviewFrame,
    "android_compose_expressive_components_determinateloadingindicator" to DefaultPreviewFrame,
    "android_compose_expressive_components_determinatelinearwavyindicator" to DefaultPreviewFrame,
    "android_compose_expressive_components_indeterminatelinearwavyindicator" to DefaultPreviewFrame,
    "android_compose_expressive_components_determinatecircularwavyindicator" to DefaultPreviewFrame,
    "android_compose_expressive_components_indeterminatecircularwavyindicator" to DefaultPreviewFrame,
    "android_compose_expressive_components_indeterminatelinearindicator" to DefaultPreviewFrame,
    "android_compose_expressive_components_indeterminatecircularindicator" to DefaultPreviewFrame,
    // Value-based animations: a bit more room than the default frame for their controls.
    "android_compose_animations_animate_as_state" to PreviewFrame(480, 270),
    "android_compose_animations_transitions_animated_visibility" to PreviewFrame(480, 270),
    "android_compose_animations_infinite_transition_simple" to PreviewFrame(480, 270),
    "android_compose_animations_animatable_simple" to PreviewFrame(480, 270),
)

/*
 * Fixed date and time for the picker previews, so the screenshots don't change with the day they're
 * generated on. March 2025 is in the past, so the picker never also highlights "today".
 */
private const val PreviewDateMillis = 1741737600000L // 2025-03-12 UTC
private const val PreviewRangeEndMillis = 1742256000000L // 2025-03-18 UTC
private val PreviewTime = LocalTime(hour = 10, minute = 30)

fun previewFrameFor(id: String): PreviewFrame = SnippetPreviewFrames[id] ?: DefaultPreviewFrame

/** Region tags with a custom [PreviewFrame], so tests can check each one is registered. */
val previewFrameIds: Set<String> get() = SnippetPreviewFrames.keys

/**
 * Single source of truth mapping DAC snippet region tag IDs to their
 * interactive `@Composable` preview lambdas.
 *
 * Used by both:
 * - `:preview:wasm` (`WasmPreviewApp`) to render interactive snippets by `?id=<region_tag>`
 * - `:preview:generator` (`PreviewScreenshotTest`) to capture static `<region_tag>.png` screenshots
 */
object SnippetRegistry {
    val snippets: Map<String, @Composable () -> Unit> = mapOf(
        "android_compose_components_singlechoicesegmentedbutton" to { CenteredBox { SingleChoiceSegmentedButton() } },
        "android_compose_components_multichoicesegmentedbutton" to { CenteredBox { MultiChoiceSegmentedButton() } },
        "android_compose_components_filledbutton" to { CenteredBox { FilledButtonExample(onClick = {}) } },
        "android_compose_components_filledtonalbutton" to { CenteredBox { FilledTonalButtonExample(onClick = {}) } },
        "android_compose_components_elevatedbutton" to { CenteredBox { ElevatedButtonExample(onClick = {}) } },
        "android_compose_components_outlinedbutton" to { CenteredBox { OutlinedButtonExample(onClick = {}) } },
        "android_compose_components_textbutton" to { CenteredBox { TextButtonExample(onClick = {}) } },
        "android_compose_expressive_components_filledtogglebutton" to { CenteredBox { ToggleButtonSample() } },
        "android_compose_expressive_components_elevatedtogglebutton" to { CenteredBox { ElevatedToggleButtonSample() } },
        "android_compose_expressive_components_tonaltogglebutton" to { CenteredBox { TonalToggleButtonSample() } },
        "android_compose_expressive_components_outlinedtogglebutton" to { CenteredBox { OutlinedToggleButtonSample() } },
        "android_compose_expressive_components_buttonwithicon" to { CenteredBox { ButtonWithIconSample() } },
        "android_compose_expressive_components_togglebuttonwithicon" to { CenteredBox { ToggleButtonWithIconSample() } },
        "android_compose_expressive_components_xsmallbuttonwithicon" to { CenteredBox { XSmallButtonWithIconSample() } },
        "android_compose_expressive_components_xsmalltogglebuttonwithicon" to { CenteredBox { XSmallToggleButtonWithIconSample() } },
        "android_compose_expressive_components_mediumbuttonwithicon" to { CenteredBox { MediumButtonWithIconSample() } },
        "android_compose_expressive_components_mediumtogglebuttonwithicon" to { CenteredBox { MediumToggleButtonWithIconSample() } },
        "android_compose_expressive_components_largebuttonwithicon" to { CenteredBox { LargeButtonWithIconSample() } },
        "android_compose_expressive_components_largetogglebuttonwithicon" to { CenteredBox { LargeToggleButtonWithIconSample() } },
        "android_compose_expressive_components_xlargebuttonwithicon" to { CenteredBox { XLargeButtonWithIconSample() } },
        "android_compose_expressive_components_xlargetogglebuttonwithicon" to { CenteredBox { XLargeToggleButtonWithIconSample() } },
        "android_compose_expressive_components_squaretogglebutton" to { CenteredBox { SquareToggleButtonSample() } },
        "android_compose_expressive_components_buttongroup" to { CenteredBox { ButtonGroupSample() } },
        "android_compose_expressive_components_singleselectconnectedbuttongroup" to { CenteredBox { SingleSelectConnectedButtonGroupSample() } },
        "android_compose_expressive_components_multiselectconnectedbuttongroup" to { CenteredBox { MultiSelectConnectedButtonGroupSample() } },
        "android_compose_expressive_components_filledsplitbutton" to { CenteredBox { FilledSplitButtonSample() } },
        "android_compose_expressive_components_tonalsplitbutton" to { CenteredBox { TonalSplitButtonSample() } },
        "android_compose_components_fab" to { CenteredBox { Example(onClick = {}) } },
        "android_compose_components_extendedfab" to { CenteredBox { ExtendedExample(onClick = {}) } },
        "android_compose_components_smallfab" to { CenteredBox { SmallExample(onClick = {}) } },
        "android_compose_components_largefab" to { CenteredBox { LargeExample(onClick = {}) } },
        "android_compose_expressive_components_mediumfab" to { CenteredBox { MediumFloatingActionButtonSample() } },
        "android_compose_expressive_components_floatingactionbuttonmenu" to { FloatingActionButtonMenuSample() },
        "android_compose_expressive_components_expandablehorizontalfloatingtoolbar" to { ExpandableHorizontalFloatingToolbarSample() },
        "android_compose_expressive_components_expandableverticalfloatingtoolbar" to { ExpandableVerticalFloatingToolbarSample() },
        "android_compose_expressive_components_scrollablehorizontalfloatingtoolbar" to { ScrollableHorizontalFloatingToolbarSample() },
        "android_compose_components_togglebuttonexample" to { CenteredBox { ToggleIconButtonExample() } },
        "android_compose_components_momentaryiconbuttons" to { CenteredBox { MomentaryIconButtonExample() } },
        "android_compose_expressive_components_animatediconbuttons" to { CenteredBox { IconButtonWithAnimatedShapeSample() } },
        "android_compose_expressive_components_animatedtoggleiconbuttons" to { CenteredBox { IconToggleButtonWithAnimatedShapeSample() } },
        // Keeps the button near the top, above the partially expanded sheet.
        "android_compose_components_partialbottomsheet" to {
            Box(
                modifier = Modifier.fillMaxSize().padding(top = 48.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                PartialBottomSheet()
            }
        },
        "android_compose_components_filledcard" to { CenteredBox { FilledCardExample() } },
        "android_compose_components_elevatedcard" to { CenteredBox { ElevatedCardExample() } },
        "android_compose_components_outlinedcard" to { CenteredBox { OutlinedCardExample() } },
        "android_compose_carousel_multi_browse_basic" to { EdgeToEdgeBox { CarouselExample_MultiBrowse() } },
        "android_compose_carousel_uncontained_basic" to { EdgeToEdgeBox { CarouselExample() } },
        // The same arguments as DialogExamples (android_compose_components_dialogparent), which DAC
        // shows next to these previews.
        "android_compose_components_alertdialog" to {
            ReopenableDialog("Alert dialog component with buttons") { onClose ->
                AlertDialogExample(
                    onDismissRequest = onClose,
                    onConfirmation = onClose,
                    dialogTitle = "Alert dialog example",
                    dialogText = "This is an example of an alert dialog with buttons.",
                    icon = AppIcons.Info,
                )
            }
        },
        "android_compose_components_minimaldialog" to {
            ReopenableDialog("Minimal dialog component") { onClose -> MinimalDialog(onDismissRequest = onClose) }
        },
        "android_compose_components_dialogwithimage" to {
            ReopenableDialog("Dialog component with an image") { onClose ->
                DialogWithImage(
                    onDismissRequest = onClose,
                    onConfirmation = onClose,
                    painter = painterResource(id = R.drawable.feathertop),
                    imageDescription = stringResource(id = R.string.feathertop_content_description),
                )
            }
        },
        "android_compose_components_horizontaldivider" to { CenteredBox { HorizontalDividerExample() } },
        "android_compose_components_verticaldivider" to { CenteredBox { VerticalDividerExample() } },
        "android_compose_components_scaffold" to { ScaffoldExample() },
        "android_compose_components_badge" to { CenteredBox { BadgeExample() } },
        "android_compose_components_badgeinteractive" to { CenteredBox { BadgeInteractiveExample() } },
        "android_compose_components_indeterminateindicator" to { CenteredBox { IndeterminateCircularIndicator() } },
        "android_compose_components_determinateindicator" to { CenteredBox { LinearDeterminateIndicator() } },
        "android_compose_expressive_components_determinatelinearwavyindicator" to { CenteredBox { LinearWavyProgressIndicatorSample() } },
        "android_compose_expressive_components_indeterminatelinearwavyindicator" to { CenteredBox { IndeterminateLinearWavyProgressIndicatorSample() } },
        "android_compose_expressive_components_determinatecircularwavyindicator" to { CenteredBox { CircularWavyProgressIndicatorSample() } },
        "android_compose_expressive_components_indeterminatecircularwavyindicator" to { CenteredBox { IndeterminateCircularWavyProgressIndicatorSample() } },
        "android_compose_expressive_components_determinatelinearindicator" to { CenteredBox { LinearProgressIndicatorSample() } },
        "android_compose_expressive_components_indeterminatelinearindicator" to { CenteredBox { IndeterminateLinearProgressIndicatorSample() } },
        "android_compose_expressive_components_determinatecircularindicator" to { CenteredBox { CircularProgressIndicatorSample() } },
        "android_compose_expressive_components_indeterminatecircularindicator" to { CenteredBox { IndeterminateCircularProgressIndicatorSample() } },
        "android_compose_expressive_components_loadingindicator" to { CenteredBox { LoadingIndicatorSample() } },
        "android_compose_expressive_components_containedloadingindicator" to { CenteredBox { ContainedLoadingIndicatorSample() } },
        "android_compose_expressive_components_determinateloadingindicator" to { CenteredBox { DeterminateLoadingIndicatorSample() } },
        "android_compose_components_plaintooltipexample" to { CenteredBox { PlainTooltipExample() } },
        // Keeps the icon near the bottom, so the static preview's tooltip fits above it.
        "android_compose_components_richtooltipexample" to {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = 16.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                RichTooltipExample()
            }
        },
        "android_compose_components_pull_to_refresh_basic" to { CenteredBox { PullToRefreshBasicPreview() } },
        // Keeps the icon near the top, so the static preview's tooltip fits below it.
        "android_compose_components_advancedrichtooltipexample" to {
            Box(
                modifier = Modifier.fillMaxSize().padding(top = 16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                AdvancedRichTooltipExample()
            }
        },
        "android_compose_components_switchwithcustomcolors" to { CenteredBox { SwitchWithCustomColors() } },
        "android_compose_components_bottomappbar" to { BottomAppBarExample() },
        "android_compose_components_customizable_searchbar" to { CustomizableSearchBarExample() },
        "android_compose_components_simple_searchbar" to { SimpleSearchBarExample() },
        "android_compose_components_swipeitemexample" to { SwipeItemExample() },
        "android_compose_components_swipecarditemexample" to { SwipeItemWithAnimationExample() },
        "android_compose_components_centeralignedtopappbar" to { CenterAlignedTopAppBarExample() },
        "android_compose_components_smalltopappbar" to { SmallTopAppBarExample() },
        "android_compose_components_mediumtopappbar" to { MediumTopAppBarExample() },
        "android_compose_components_largetopappbar" to { LargeTopAppBarExample() },
        "android_compose_expressive_components_centeralignedtopappbarwithsubtitle" to { SimpleCenterAlignedTopAppBarWithSubtitle() },
        "android_compose_expressive_components_alwaysentertopappbar" to { EnterAlwaysTopAppBar() },
        "android_compose_expressive_components_exituntilcollapsedtopappbar" to { ExitUntilCollapsedCenterAlignedMediumFlexibleTopAppBar() },
        "android_compose_expressive_components_exituntilcollapsedlargetopappbar" to { ExitUntilCollapsedCenterAlignedLargeFlexibleTopAppBar() },
        "android_compose_expressive_components_flexiblebottomappbar" to { CenteredBox { FlexibleBottomAppBarSample() } },
        "android_compose_components_navigationbarexample" to { NavigationBarExample() },
        "android_compose_components_navigationrailexample" to { NavigationRailExample() },
        "android_compose_expressive_components_verticalitemsnavigationbarexample" to { CenteredBox { ShortNavigationBarSample() } },
        "android_compose_expressive_components_horizontalitemsnavigationbarexample" to { CenteredBox { ShortNavigationBarWithHorizontalItemsSample() } },
        "android_compose_expressive_components_widenavigationrailexample" to { WideNavigationRailResponsiveSample() },
        "android_compose_expressive_components_modalwidenavigationrailexample" to { ModalWideNavigationRailSample() },
        "android_compose_expressive_components_dismissiblemodalwidenavigationrailexample" to { DismissibleModalWideNavigationRailSample() },
        "android_compose_components_detaileddrawerexample" to { NavigationDrawerExamples() },
        "android_compose_components_checkbox_minimal" to { CenteredBox { CheckboxMinimalExample() } },
        "android_compose_components_checkbox_parent" to { CenteredBox { CheckboxParentExample() } },
        "android_compose_components_assistchip" to { CenteredBox { AssistChipExample() } },
        "android_compose_components_filterchip" to { CenteredBox { FilterChipExample() } },
        "android_compose_components_inputchip" to { CenteredBox { InputChipExample(text = "Input Chip", onDismiss = {}) } },
        "android_compose_components_suggestionchip" to { CenteredBox { SuggestionChipExample() } },
        "android_compose_components_datepicker_modal" to {
            ReopenableDialog("Open date picker") { onClose ->
                DatePickerModal(
                    onDateSelected = {},
                    onDismiss = onClose,
                    datePickerState = rememberDatePickerState(initialSelectedDateMillis = PreviewDateMillis),
                )
            }
        },
        "android_compose_components_datepicker_inputmodal" to {
            ReopenableDialog("Open date picker") { onClose ->
                DatePickerModalInput(onDateSelected = {}, onDismiss = onClose)
            }
        },
        // The docked picker opens below its text field, so center the field horizontally at the
        // top of the frame and leave room underneath for the popup.
        "android_compose_components_datepicker_docked" to {
            Box(
                modifier = Modifier.fillMaxSize().padding(top = 16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                DatePickerDocked()
            }
        },
        "android_compose_components_datepicker_range" to {
            ReopenableDialog("Open date range picker") { onClose ->
                DateRangePickerModal(
                    onDateRangeSelected = {},
                    onDismiss = onClose,
                    dateRangePickerState = rememberDateRangePickerState(
                        initialSelectedStartDateMillis = PreviewDateMillis,
                        initialSelectedEndDateMillis = PreviewRangeEndMillis,
                    ),
                )
            }
        },
        "android_compose_expressive_components_filterchipwithcornermorphing" to { CenteredBox { FilterChipWithCornerMorphingSample() } },
        "android_compose_expressive_components_elevatedfilterchipwithcornermorphing" to { CenteredBox { ElevatedFilterChipWithCornerMorphingSample() } },
        "android_compose_expressive_components_inputchipwithcornermorphing" to { CenteredBox { InputChipWithCornerMorphingSample() } },
        "android_compose_components_minimaldropdownmenu" to { CenteredBox { MinimalDropdownMenu() } },
        "android_compose_components_longbasicdropdownmenu" to { CenteredBox { LongBasicDropdownMenu() } },
        "android_compose_components_dropdownmenuwithdetails" to { CenteredBox { DropdownMenuWithDetails() } },
        "android_compose_expressive_components_groupedmenusample" to { CenteredBox { GroupedMenuSample() } },
        "android_compose_components_sliderminimal" to { CenteredBox { SliderMinimalExample() } },
        "android_compose_components_slideradvanced" to { CenteredBox { SliderAdvancedExample() } },
        "android_compose_components_rangeslider" to { CenteredBox { RangeSliderExample() } },
        "android_compose_components_switchminimal" to { CenteredBox { SwitchMinimalExample() } },
        "android_compose_components_switchwithicon" to { CenteredBox { SwitchWithIconExample() } },
        "android_compose_components_dial" to { CenteredBox { DialExample(onConfirm = {}, onDismiss = {}, initialTime = PreviewTime) } },
        "android_compose_components_input" to { CenteredBox { InputExample(onConfirm = {}, onDismiss = {}, initialTime = PreviewTime) } },
        "android_compose_components_radiobuttonsingleselection" to { CenteredBox { RadioButtonSingleSelection() } },
        "android_compose_expressive_components_textfield" to { CenteredBox { TextFieldSample() } },
        "android_compose_expressive_components_outlinedtextfield" to { CenteredBox { OutlinedTextFieldSample() } },
        // Animation quick guide. Their static DAC previews are MP4s recorded by
        // PreviewScreenshotTest from PreviewRecordings.
        "android_compose_animation_cookbook_visibility" to { AnimatedVisibilityCookbook() },
        "android_compose_animation_cookbook_visibility_alpha" to { AnimatedVisibilityCookbook_ModifierAlpha() },
        "android_compose_animation_size_change" to { AnimateSizeChange() },
        "android_compose_animation_offset_change" to { AnimateOffset() },
        "android_compose_animation_layout_offset" to { AnimationLayout() },
        "android_compose_animation_padding" to { AnimatePadding() },
        "android_compose_animation_cookbook_elevation" to { AnimateElevation() },
        "android_compose_animation_cookbook_text" to { SmoothAnimateText() },
        "android_compose_animation_cookbook_text_color" to { AnimateTextColor() },
        "android_compose_animation_cookbook_animated_content" to { AnimatedContentExampleSwitch() },
        // Style text (text/StyleText.kt).
        "android_compose_text_shadow" to { CenteredBox { TextShadow() } },
        "android_compose_text_brush" to {
            CenteredBox {
                TextStyledBrushSnippet(
                    "Do not allow people to dim your shine because they are blinded. " +
                        "Tell them to put some sunglasses on."
                )
            }
        },
        "android_compose_text_annotatedstring_brush" to { CenteredBox { AnnotatedStringBrushSnippet() } },
        "android_compose_text_alpha_brush" to { CenteredBox { AlphaBrushSnippet() } },
        // Outlines the marquee's 400dp-wide Column, so readers can see where the text is clipped.
        // Its static DAC preview is an MP4 recorded from PreviewRecordings.
        "android_compose_text_marquee" to {
            CenteredBox {
                Box(Modifier.border(1.dp, MaterialTheme.colorScheme.outline).padding(vertical = 8.dp)) {
                    BasicMarqueeSample()
                }
            }
        },
        // Value-based animations (AnimationSnippets.kt), also recorded as MP4s.
        "android_compose_animations_animate_as_state" to { ValueAnimationStage { AnimateAsStateSimple() } },
        "android_compose_animations_transitions_animated_visibility" to {
            CenteredBox { Box(Modifier.widthIn(max = 360.dp)) { UpdateTransitionAnimatedVisibility() } }
        },
        "android_compose_animations_infinite_transition_simple" to {
            ValueAnimationStage { RememberInfiniteTransitionSimple() }
        },
        "android_compose_animations_animatable_simple" to { AnimatableSimplePreview() },
    )

    fun getById(id: String): (@Composable () -> Unit)? = snippets[id]
}
