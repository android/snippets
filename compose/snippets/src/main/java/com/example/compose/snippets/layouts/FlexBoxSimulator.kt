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

package com.example.compose.snippets.layouts

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.animateBounds
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.FlexAlignItems
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.FlexJustifyContent
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.example.compose.snippets.components.AppIcons
import kotlin.math.roundToInt

// [START android_compose_layouts_flexbox_simulator]
@Composable
fun FlexBoxSimulator() {
    var activePreset by remember { mutableStateOf<FlexBoxPreset?>(FlexBoxPreset.Default) }
    var direction by remember { mutableStateOf(FlexBoxPreset.Default.direction) }
    var wrap by remember { mutableStateOf(FlexBoxPreset.Default.wrap) }
    var justifyContent by remember { mutableStateOf(FlexBoxPreset.Default.justifyContent) }
    var alignItems by remember { mutableStateOf(FlexBoxPreset.Default.alignItems) }
    var items by remember { mutableStateOf(FlexBoxPreset.Default.items) }
    var lastChangedToken by remember { mutableStateOf<ConfigToken?>(null) }
    var lastAddedItemId by remember { mutableStateOf<Int?>(null) }

    // Layout metrics live in a dedicated holder and are never read in this root composable,
    // avoiding backwards writes and keeping recompositions scoped to leaf status readers.
    val metricsState = remember { FlexStageMetricsState() }
    val density = LocalDensity.current

    fun applyPreset(preset: FlexBoxPreset) {
        activePreset = preset
        direction = preset.direction
        wrap = preset.wrap
        justifyContent = preset.justifyContent
        alignItems = preset.alignItems
        items = preset.items
        lastChangedToken = preset.highlightedToken
        lastAddedItemId = null
        val activeIds = preset.items.map { it.id }.toSet()
        metricsState.targetItemSizes.keys.retainAll(activeIds)
    }

    val isRow = direction == FlexDirection.Row || direction == FlexDirection.RowReverse
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val errorColor = MaterialTheme.colorScheme.error
    val outlineColor = MaterialTheme.colorScheme.outline
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Preset chips and description
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlexBoxPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = activePreset == preset,
                        onClick = { applyPreset(preset) },
                        label = {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (activePreset == null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = "Custom",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Text(
                text = activePreset?.description
                    ?: "Custom layout. Adjust controls or add and remove boxes, or pick a preset to reset.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // One-tap connected controls for direction and wrap, dropdowns for justify/align, and stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            DirectionToggleGroup(
                selected = direction,
                onSelected = {
                    direction = it
                    activePreset = null
                    lastChangedToken = ConfigToken.Direction
                },
            )
            WrapToggleGroup(
                selected = wrap,
                onSelected = {
                    wrap = it
                    activePreset = null
                    lastChangedToken = ConfigToken.Wrap
                },
            )
            CompactOptionDropdown(
                label = "justifyContent",
                selectedLabel = justifyOptionLabel(justifyContent),
                options = FlexJustifyOptions,
                onOptionSelected = {
                    justifyContent = it
                    activePreset = null
                    lastChangedToken = ConfigToken.JustifyContent
                },
                modifier = Modifier.weight(1.1f),
            )
            CompactOptionDropdown(
                label = "alignItems",
                selectedLabel = alignOptionLabel(alignItems),
                options = FlexAlignOptions,
                onOptionSelected = {
                    alignItems = it
                    activePreset = null
                    lastChangedToken = ConfigToken.AlignItems
                },
                modifier = Modifier.weight(0.85f),
            )
            ItemCountStepper(
                count = items.size,
                minCount = MinSimulatorItems,
                maxCount = MaxSimulatorItems,
                onRemove = {
                    if (items.size > MinSimulatorItems) {
                        val removed = items.last()
                        items = items.dropLast(1)
                        metricsState.targetItemSizes.remove(removed.id)
                        if (lastAddedItemId == removed.id) {
                            lastAddedItemId = null
                        }
                        activePreset = null
                    }
                },
                onAdd = {
                    if (items.size < MaxSimulatorItems) {
                        val nextId = (items.maxOfOrNull { it.id } ?: 0) + 1
                        val template = AdditionalItemTemplates[(nextId - 1) % AdditionalItemTemplates.size]
                        items = items + template.copy(id = nextId)
                        lastAddedItemId = nextId
                        activePreset = null
                    }
                },
            )
        }

        // Real Compose FlexBox stage with smooth LookaheadScope + animateBounds transitions,
        // subtle axis guide arrows, and draw-phase overflow hatch and border.
        val stageShape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(stageShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .onSizeChanged { metricsState.stageSizePx = it }
                .drawBehind {
                    drawAxisGuides(
                        direction = direction,
                        wrap = wrap,
                        color = axisColor,
                    )
                }
                .drawWithContent {
                    drawContent()
                    val overflowPx = computeOverflowPx(
                        items = items,
                        targetSizes = metricsState.targetItemSizes,
                        stageSizePx = metricsState.stageSizePx,
                        isRow = isRow,
                        isNoWrap = wrap == FlexWrap.NoWrap,
                    )
                    val hasOverflow = overflowPx > density.density
                    if (hasOverflow) {
                        drawOverflowEdgeHatch(
                            direction = direction,
                            errorColor = errorColor,
                        )
                    }
                    val strokeWidth = if (hasOverflow) 2.dp.toPx() else 1.5.dp.toPx()
                    val halfStroke = strokeWidth / 2f
                    val radius = (10.dp.toPx() - halfStroke).coerceAtLeast(0f)
                    drawRoundRect(
                        color = if (hasOverflow) errorColor else outlineColor,
                        topLeft = Offset(halfStroke, halfStroke),
                        size = Size(size.width - strokeWidth, size.height - strokeWidth),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = strokeWidth),
                    )
                },
        ) {
            AxisLegendOverlay(
                direction = direction,
                wrap = wrap,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )

            LookaheadScope {
                FlexBox(
                    modifier = Modifier.fillMaxSize(),
                    config = {
                        direction(direction)
                        wrap(wrap)
                        justifyContent(justifyContent)
                        alignItems(alignItems)
                    },
                ) {
                    items.forEachIndexed { index, item ->
                        key(item.id) {
                            val basisMainDp = if (isRow) item.baseWidthDp else item.baseHeightDp
                            val minMainDp = if (isRow) item.minWidthDp else item.minHeightDp
                            val isStretch = alignItems == FlexAlignItems.Stretch

                            val mainAxisMinModifier = if (isRow && item.minWidthDp > 0) {
                                Modifier.widthIn(min = item.minWidthDp.dp)
                            } else if (!isRow && item.minHeightDp > 0) {
                                Modifier.heightIn(min = item.minHeightDp.dp)
                            } else {
                                Modifier
                            }

                            val crossAxisSizeModifier = if (isRow) {
                                if (isStretch) {
                                    Modifier.heightIn(min = item.baseHeightDp.dp)
                                } else {
                                    Modifier.height(item.baseHeightDp.dp)
                                }
                            } else {
                                if (isStretch) {
                                    Modifier.widthIn(min = item.baseWidthDp.dp)
                                } else {
                                    Modifier.width(item.baseWidthDp.dp)
                                }
                            }

                            ZeroIntrinsicBox(
                                modifier = Modifier
                                    .flex {
                                        basis(basisMainDp.dp)
                                        if (item.grow > 0f) {
                                            grow(item.grow)
                                        }
                                        shrink(item.shrink)
                                    }
                                    // Keep main-axis min constraint outside zero-intrinsics so FlexBox
                                    // honors min width/height while shrinking.
                                    .then(mainAxisMinModifier)
                                    .then(ZeroIntrinsicsModifier)
                                    // Record the final lookahead target size once per layout change so
                                    // animations never flash stale overflow or recompose every frame.
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(constraints)
                                        if (isLookingAhead) {
                                            val next = IntSize(placeable.width, placeable.height)
                                            if (metricsState.targetItemSizes[item.id] != next) {
                                                metricsState.targetItemSizes[item.id] = next
                                            }
                                        }
                                        layout(placeable.width, placeable.height) {
                                            placeable.place(0, 0)
                                        }
                                    }
                                    .animateBounds(
                                        lookaheadScope = this@LookaheadScope,
                                        modifier = crossAxisSizeModifier,
                                        boundsTransform = NoBounceBoundsTransform,
                                    ),
                            ) {
                                FlexItemCard(
                                    item = item,
                                    colorIndex = index,
                                    isDarkTheme = isDarkTheme,
                                    isRow = isRow,
                                    minMainDp = minMainDp,
                                    basisMainDp = basisMainDp,
                                    animateEntrance = item.id == lastAddedItemId,
                                    targetSizeProvider = { metricsState.targetItemSizes[item.id] },
                                )
                            }
                        }
                    }
                }
            }

            OverflowEdgeBadge(
                items = items,
                direction = direction,
                isNoWrap = wrap == FlexWrap.NoWrap,
                metricsState = metricsState,
                modifier = Modifier.align(overflowBadgeAlignment(direction)),
            )
        }

        // One-line live FlexBox config readout highlighting the most recently changed token
        LiveConfigReadout(
            direction = direction,
            wrap = wrap,
            justifyContent = justifyContent,
            alignItems = alignItems,
            highlightedToken = lastChangedToken,
            presetNote = activePreset?.codeNote,
        )

        // Compact Basis vs Actual summary bar and edge-case badges
        StatusSummaryStrip(
            items = items,
            isRow = isRow,
            isNoWrap = wrap == FlexWrap.NoWrap,
            metricsState = metricsState,
        )
    }
}
// [END android_compose_layouts_flexbox_simulator]

private const val MinSimulatorItems = 1
private const val MaxSimulatorItems = 8

// Critically damped spring (no bounce) so items collapsing to 0dp never overshoot to negative size.
private val NoBounceBoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 380f,
    )
}

@Stable
private class FlexStageMetricsState {
    var stageSizePx by mutableStateOf(IntSize.Zero)
    val targetItemSizes = mutableStateMapOf<Int, IntSize>()
}

private enum class ConfigToken {
    Direction,
    Wrap,
    JustifyContent,
    AlignItems,
}

private data class FlexBoxSimItem(
    val id: Int,
    val baseWidthDp: Int,
    val baseHeightDp: Int,
    val minWidthDp: Int = 0,
    val minHeightDp: Int = 0,
    val grow: Float = 0f,
    val shrink: Float = 1f,
)

private data class DropdownOption<T>(
    val label: String,
    val value: T,
)

private enum class FlexBoxPreset(
    val label: String,
    val description: String,
    val codeNote: String?,
    val highlightedToken: ConfigToken?,
    val direction: FlexDirection,
    val wrap: FlexWrap,
    val justifyContent: FlexJustifyContent,
    val alignItems: FlexAlignItems,
    val items: List<FlexBoxSimItem>,
) {
    Default(
        label = "Default",
        description = "3 items totaling 500dp fit with spare space. Try changing direction, justifyContent, or alignItems.",
        codeNote = null,
        highlightedToken = null,
        direction = FlexDirection.Row,
        wrap = FlexWrap.NoWrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Start,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 170, baseHeightDp = 72),
            FlexBoxSimItem(id = 2, baseWidthDp = 140, baseHeightDp = 116),
            FlexBoxSimItem(id = 3, baseWidthDp = 190, baseHeightDp = 88),
        ),
    ),
    Grow(
        label = "Grow",
        description = "Extra space is split 1:2:1 using Modifier.flex { grow(1f) / grow(2f) / grow(1f) }.",
        codeNote = "// grow(1f, 2f, 1f)",
        highlightedToken = ConfigToken.AlignItems,
        direction = FlexDirection.Row,
        wrap = FlexWrap.NoWrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Center,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 110, baseHeightDp = 76, grow = 1f),
            FlexBoxSimItem(id = 2, baseWidthDp = 110, baseHeightDp = 112, grow = 2f),
            FlexBoxSimItem(id = 3, baseWidthDp = 110, baseHeightDp = 76, grow = 1f),
        ),
    ),
    Wrap(
        label = "Wrap",
        description = "5 items exceed one row, so FlexWrap.Wrap flows items 4 and 5 onto a second line.",
        codeNote = null,
        highlightedToken = ConfigToken.Wrap,
        direction = FlexDirection.Row,
        wrap = FlexWrap.Wrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Start,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 230, baseHeightDp = 76),
            FlexBoxSimItem(id = 2, baseWidthDp = 250, baseHeightDp = 92),
            FlexBoxSimItem(id = 3, baseWidthDp = 210, baseHeightDp = 76),
            FlexBoxSimItem(id = 4, baseWidthDp = 260, baseHeightDp = 84),
            FlexBoxSimItem(id = 5, baseWidthDp = 210, baseHeightDp = 76),
        ),
    ),
    ShrinkMin(
        label = "Shrink & Min",
        description = "Item 1 freezes at its 340dp min width while Item 3 (shrink = 6) collapses to 0dp.",
        codeNote = "// min 340dp, shrink(6f)",
        highlightedToken = ConfigToken.Wrap,
        direction = FlexDirection.Row,
        wrap = FlexWrap.NoWrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Start,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 400, baseHeightDp = 92, minWidthDp = 340, shrink = 1f),
            FlexBoxSimItem(id = 2, baseWidthDp = 620, baseHeightDp = 116, shrink = 0.5f),
            FlexBoxSimItem(id = 3, baseWidthDp = 360, baseHeightDp = 92, shrink = 6f),
        ),
    ),
    Overflow(
        label = "Overflow",
        description = "All 3 items hit their 330dp min width (990dp total) and overflow the NoWrap container.",
        codeNote = "// min 330dp each",
        highlightedToken = ConfigToken.Wrap,
        direction = FlexDirection.Row,
        wrap = FlexWrap.NoWrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Start,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 380, baseHeightDp = 92, minWidthDp = 330, shrink = 1f),
            FlexBoxSimItem(id = 2, baseWidthDp = 380, baseHeightDp = 116, minWidthDp = 330, shrink = 1f),
            FlexBoxSimItem(id = 3, baseWidthDp = 380, baseHeightDp = 92, minWidthDp = 330, shrink = 1f),
        ),
    ),
}

private val AdditionalItemTemplates = listOf(
    FlexBoxSimItem(id = 0, baseWidthDp = 150, baseHeightDp = 76),
    FlexBoxSimItem(id = 0, baseWidthDp = 180, baseHeightDp = 96),
    FlexBoxSimItem(id = 0, baseWidthDp = 130, baseHeightDp = 72),
    FlexBoxSimItem(id = 0, baseWidthDp = 165, baseHeightDp = 88),
)

private val FlexDirectionOptions = listOf(
    DropdownOption("Row", FlexDirection.Row),
    DropdownOption("RowReverse", FlexDirection.RowReverse),
    DropdownOption("Column", FlexDirection.Column),
    DropdownOption("ColumnReverse", FlexDirection.ColumnReverse),
)

private val FlexWrapOptions = listOf(
    DropdownOption("NoWrap", FlexWrap.NoWrap),
    DropdownOption("Wrap", FlexWrap.Wrap),
    DropdownOption("WrapReverse", FlexWrap.WrapReverse),
)

private val FlexJustifyOptions = listOf(
    DropdownOption("Start", FlexJustifyContent.Start),
    DropdownOption("End", FlexJustifyContent.End),
    DropdownOption("Center", FlexJustifyContent.Center),
    DropdownOption("SpaceBetween", FlexJustifyContent.SpaceBetween),
    DropdownOption("SpaceAround", FlexJustifyContent.SpaceAround),
    DropdownOption("SpaceEvenly", FlexJustifyContent.SpaceEvenly),
)

private val FlexAlignOptions = listOf(
    DropdownOption("Start", FlexAlignItems.Start),
    DropdownOption("End", FlexAlignItems.End),
    DropdownOption("Center", FlexAlignItems.Center),
    DropdownOption("Stretch", FlexAlignItems.Stretch),
)

private fun directionOptionLabel(value: FlexDirection): String =
    FlexDirectionOptions.firstOrNull { it.value == value }?.label ?: "Row"

private fun wrapOptionLabel(value: FlexWrap): String =
    FlexWrapOptions.firstOrNull { it.value == value }?.label ?: "NoWrap"

private fun justifyOptionLabel(value: FlexJustifyContent): String =
    FlexJustifyOptions.firstOrNull { it.value == value }?.label ?: "Start"

private fun alignOptionLabel(value: FlexAlignItems): String =
    FlexAlignOptions.firstOrNull { it.value == value }?.label ?: "Start"

private data class FlexItemPalette(
    val container: Color,
    val content: Color,
    val border: Color,
)

private val LightItemPalettes = listOf(
    FlexItemPalette(container = Color(0xFFD3E3FD), content = Color(0xFF041E49), border = Color(0xFF1B6EF3)),
    FlexItemPalette(container = Color(0xFFC4EED0), content = Color(0xFF072711), border = Color(0xFF146C2E)),
    FlexItemPalette(container = Color(0xFFFEEFC3), content = Color(0xFF3B1E00), border = Color(0xFFB06000)),
    FlexItemPalette(container = Color(0xFFFAD2CF), content = Color(0xFF410E0B), border = Color(0xFFC5221F)),
    FlexItemPalette(container = Color(0xFFE8DEF8), content = Color(0xFF21005D), border = Color(0xFF6750A4)),
    FlexItemPalette(container = Color(0xFFCBEFF4), content = Color(0xFF001F24), border = Color(0xFF006874)),
)

private val DarkItemPalettes = listOf(
    FlexItemPalette(container = Color(0xFF0842A0), content = Color(0xFFD3E3FD), border = Color(0xFF7CACF8)),
    FlexItemPalette(container = Color(0xFF0F5223), content = Color(0xFFC4EED0), border = Color(0xFF6DD58C)),
    FlexItemPalette(container = Color(0xFF5E3800), content = Color(0xFFFEEFC3), border = Color(0xFFFCD663)),
    FlexItemPalette(container = Color(0xFF601410), content = Color(0xFFFAD2CF), border = Color(0xFFF28B82)),
    FlexItemPalette(container = Color(0xFF4F378B), content = Color(0xFFE8DEF8), border = Color(0xFFD0BCFF)),
    FlexItemPalette(container = Color(0xFF004F58), content = Color(0xFFCBEFF4), border = Color(0xFF4FD8EB)),
)

private fun flexItemPalette(index: Int, isDarkTheme: Boolean): FlexItemPalette {
    val list = if (isDarkTheme) DarkItemPalettes else LightItemPalettes
    return list[index % list.size]
}

private fun computeOverflowPx(
    items: List<FlexBoxSimItem>,
    targetSizes: Map<Int, IntSize>,
    stageSizePx: IntSize,
    isRow: Boolean,
    isNoWrap: Boolean,
): Int {
    val containerMainPx = if (isRow) stageSizePx.width else stageSizePx.height
    if (containerMainPx <= 0) return 0
    val activeSizes = items.mapNotNull { targetSizes[it.id] }
    if (activeSizes.isEmpty()) return 0
    val requiredMainPx = if (isNoWrap) {
        activeSizes.sumOf { if (isRow) it.width else it.height }
    } else {
        activeSizes.maxOf { if (isRow) it.width else it.height }
    }
    return maxOf(0, requiredMainPx - containerMainPx)
}

private fun overflowDpFromPx(overflowPx: Int, density: Density): Int =
    if (overflowPx > density.density) {
        with(density) { overflowPx.toDp().value.roundToInt() }
    } else {
        0
    }

private fun overflowBadgeAlignment(direction: FlexDirection): Alignment = when (direction) {
    FlexDirection.Row -> Alignment.CenterEnd
    FlexDirection.RowReverse -> Alignment.CenterStart
    FlexDirection.Column -> Alignment.BottomCenter
    FlexDirection.ColumnReverse -> Alignment.TopCenter
    else -> Alignment.CenterEnd
}

private fun DrawScope.drawAxisGuides(
    direction: FlexDirection,
    wrap: FlexWrap,
    color: Color,
) {
    val isRow = direction == FlexDirection.Row || direction == FlexDirection.RowReverse
    val isMainReverse = direction == FlexDirection.RowReverse || direction == FlexDirection.ColumnReverse
    val isWrapReverse = wrap == FlexWrap.WrapReverse

    val inset = 14.dp.toPx()
    // Keep axis guide lines clear of the bottom-right AxisLegendOverlay pill.
    val legendClearanceX = 148.dp.toPx()
    val legendClearanceY = 34.dp.toPx()
    val strokeWidth = 1.25.dp.toPx()
    val headSize = 6.dp.toPx()
    val mainLineColor = color.copy(alpha = 0.24f)
    val crossLineColor = color.copy(alpha = 0.16f)
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)

    if (isRow) {
        val mainY = size.height - inset
        val rightBoundX = (size.width - legendClearanceX).coerceAtLeast(inset + headSize * 2f)
        val mainStartX = if (isMainReverse) rightBoundX else inset
        val mainEndX = if (isMainReverse) inset else rightBoundX
        drawArrow(
            start = Offset(mainStartX, mainY),
            end = Offset(mainEndX, mainY),
            color = mainLineColor,
            strokeWidth = strokeWidth,
            headSize = headSize,
        )

        val crossX = if (isMainReverse) inset else size.width - inset
        val crossBottomY = (size.height - legendClearanceY).coerceAtLeast(inset + headSize * 2f)
        val crossStartY = if (isWrapReverse) crossBottomY else inset
        val crossEndY = if (isWrapReverse) inset else crossBottomY
        drawArrow(
            start = Offset(crossX, crossStartY),
            end = Offset(crossX, crossEndY),
            color = crossLineColor,
            strokeWidth = strokeWidth,
            headSize = headSize,
            pathEffect = dashEffect,
        )
    } else {
        val mainX = size.width - inset
        val bottomBoundY = (size.height - legendClearanceY).coerceAtLeast(inset + headSize * 2f)
        val mainStartY = if (isMainReverse) bottomBoundY else inset
        val mainEndY = if (isMainReverse) inset else bottomBoundY
        drawArrow(
            start = Offset(mainX, mainStartY),
            end = Offset(mainX, mainEndY),
            color = mainLineColor,
            strokeWidth = strokeWidth,
            headSize = headSize,
        )

        val crossY = size.height - inset
        val crossRightX = (size.width - legendClearanceX).coerceAtLeast(inset + headSize * 2f)
        val crossStartX = if (isWrapReverse) crossRightX else inset
        val crossEndX = if (isWrapReverse) inset else crossRightX
        drawArrow(
            start = Offset(crossStartX, crossY),
            end = Offset(crossEndX, crossY),
            color = crossLineColor,
            strokeWidth = strokeWidth,
            headSize = headSize,
            pathEffect = dashEffect,
        )
    }
}

private fun DrawScope.drawArrow(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float,
    headSize: Float,
    pathEffect: PathEffect? = null,
) {
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
        pathEffect = pathEffect,
    )
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (len < 1f) return
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux
    val wing1 = Offset(end.x - ux * headSize + px * headSize * 0.65f, end.y - uy * headSize + py * headSize * 0.65f)
    val wing2 = Offset(end.x - ux * headSize - px * headSize * 0.65f, end.y - uy * headSize - py * headSize * 0.65f)
    drawLine(color = color, start = end, end = wing1, strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(color = color, start = end, end = wing2, strokeWidth = strokeWidth, cap = StrokeCap.Round)
}

private fun DrawScope.drawOverflowEdgeHatch(
    direction: FlexDirection,
    errorColor: Color,
) {
    val bandThickness = 18.dp.toPx()
    val bandTopLeft = when (direction) {
        FlexDirection.Row -> Offset(size.width - bandThickness, 0f)
        FlexDirection.RowReverse -> Offset(0f, 0f)
        FlexDirection.Column -> Offset(0f, size.height - bandThickness)
        FlexDirection.ColumnReverse -> Offset(0f, 0f)
        else -> Offset(size.width - bandThickness, 0f)
    }
    val bandSize = when (direction) {
        FlexDirection.Row, FlexDirection.RowReverse -> Size(bandThickness, size.height)
        else -> Size(size.width, bandThickness)
    }
    clipRect(
        left = bandTopLeft.x,
        top = bandTopLeft.y,
        right = bandTopLeft.x + bandSize.width,
        bottom = bandTopLeft.y + bandSize.height,
    ) {
        drawRect(
            color = errorColor.copy(alpha = 0.14f),
            topLeft = bandTopLeft,
            size = bandSize,
        )
        val step = 10.dp.toPx()
        val maxSpan = bandSize.width + bandSize.height
        var offset = -bandSize.height
        while (offset < maxSpan) {
            drawLine(
                color = errorColor.copy(alpha = 0.42f),
                start = Offset(bandTopLeft.x + offset, bandTopLeft.y),
                end = Offset(bandTopLeft.x + offset + bandSize.height, bandTopLeft.y + bandSize.height),
                strokeWidth = 1.5.dp.toPx(),
            )
            offset += step
        }
    }
}

@Composable
private fun AxisLegendOverlay(
    direction: FlexDirection,
    wrap: FlexWrap,
    modifier: Modifier = Modifier,
) {
    val isRow = direction == FlexDirection.Row || direction == FlexDirection.RowReverse
    val isReverse = direction == FlexDirection.RowReverse || direction == FlexDirection.ColumnReverse
    val isWrapReverse = wrap == FlexWrap.WrapReverse
    val mainArrow = when {
        isRow && !isReverse -> "→"
        isRow -> "←"
        !isReverse -> "↓"
        else -> "↑"
    }
    val crossArrow = when {
        isRow && !isWrapReverse -> "↓"
        isRow -> "↑"
        !isWrapReverse -> "→"
        else -> "←"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Text(
            text = "Main $mainArrow   Cross $crossArrow",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun OverflowEdgeBadge(
    items: List<FlexBoxSimItem>,
    direction: FlexDirection,
    isNoWrap: Boolean,
    metricsState: FlexStageMetricsState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val isRow = direction == FlexDirection.Row || direction == FlexDirection.RowReverse
    val overflowPx = computeOverflowPx(
        items = items,
        targetSizes = metricsState.targetItemSizes,
        stageSizePx = metricsState.stageSizePx,
        isRow = isRow,
        isNoWrap = isNoWrap,
    )
    val overflowDp = overflowDpFromPx(overflowPx, density)
    if (overflowDp > 0) {
        Surface(
            modifier = modifier.padding(6.dp),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
            shadowElevation = 2.dp,
        ) {
            Text(
                text = "+${overflowDp}dp",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun FlexItemCard(
    item: FlexBoxSimItem,
    colorIndex: Int,
    isDarkTheme: Boolean,
    isRow: Boolean,
    minMainDp: Int,
    basisMainDp: Int,
    animateEntrance: Boolean,
    targetSizeProvider: () -> IntSize?,
) {
    val density = LocalDensity.current
    val targetSize = targetSizeProvider()
    val widthDp = targetSize?.let { with(density) { it.width.toDp().value.roundToInt() } } ?: item.baseWidthDp
    val heightDp = targetSize?.let { with(density) { it.height.toDp().value.roundToInt() } } ?: item.baseHeightDp
    val actualMainDp = if (isRow) widthDp else heightDp
    val isMinClamped = minMainDp > 0 && actualMainDp in 1..minMainDp && basisMainDp > minMainDp

    // Newly added items spring in gently via scale and alpha; initial preset items render at 1f
    // immediately so the static screenshot captures crisp full-opacity boxes.
    val entranceScale = remember(item.id) { Animatable(if (animateEntrance) 0.72f else 1f) }
    val entranceAlpha = remember(item.id) { Animatable(if (animateEntrance) 0f else 1f) }
    LaunchedEffect(item.id) {
        if (animateEntrance) {
            entranceAlpha.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
        }
    }
    LaunchedEffect(item.id) {
        if (animateEntrance) {
            entranceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val palette = flexItemPalette(colorIndex, isDarkTheme)
    val shape = RoundedCornerShape(8.dp)
    val borderColor = if (isMinClamped) MaterialTheme.colorScheme.error else palette.border
    val borderWidth = if (isMinClamped) 2.dp else 1.5.dp

    val badgeText = when {
        isMinClamped -> "MIN ${minMainDp}dp"
        item.grow > 0f -> "grow ${formatFactor(item.grow)}"
        item.shrink != 1f -> "shrink ${formatFactor(item.shrink)}"
        minMainDp > 0 -> "min ${minMainDp}dp"
        else -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = entranceScale.value
                scaleY = entranceScale.value
                alpha = entranceAlpha.value
            }
            .drawWithContent {
                if (size.width >= 3f && size.height >= 3f) {
                    drawContent()
                }
            }
            .padding(2.dp)
            .clip(shape)
            .background(palette.container)
            .border(borderWidth, borderColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (widthDp >= 78 && heightDp >= 52) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "Item ${item.id}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                Text(
                    text = "${widthDp}×${heightDp}dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.content.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                if (badgeText != null && heightDp >= 76 && widthDp >= 90) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isMinClamped) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            palette.border.copy(alpha = 0.18f)
                        },
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMinClamped) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                palette.content
                            },
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        } else if (widthDp >= 42 && heightDp >= 32) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "#${item.id}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.content,
                    maxLines = 1,
                )
                Text(
                    text = "${widthDp}×${heightDp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.content.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
        } else if (widthDp >= 20 && heightDp >= 20) {
            Text(
                text = "${item.id}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.content,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DirectionToggleGroup(
    selected: FlexDirection,
    onSelected: (FlexDirection) -> Unit,
) {
    val options = listOf(
        Triple(FlexDirection.Row, "Row", DirectionRowIcon),
        Triple(FlexDirection.RowReverse, "RowReverse", DirectionRowReverseIcon),
        Triple(FlexDirection.Column, "Column", DirectionColumnIcon),
        Triple(FlexDirection.ColumnReverse, "ColumnReverse", DirectionColumnReverseIcon),
    )
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "direction",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, (value, label, icon) ->
                ToggleButton(
                    checked = selected == value,
                    onCheckedChange = { onSelected(value) },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics {
                            role = Role.RadioButton
                            contentDescription = "direction $label"
                        },
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WrapToggleGroup(
    selected: FlexWrap,
    onSelected: (FlexWrap) -> Unit,
) {
    val options = listOf(
        Triple(FlexWrap.NoWrap, "NoWrap", "NoWrap"),
        Triple(FlexWrap.Wrap, "Wrap", "Wrap"),
        Triple(FlexWrap.WrapReverse, "WrapReverse", "Rev"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "wrap",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, (value, fullName, shortLabel) ->
                ToggleButton(
                    checked = selected == value,
                    onCheckedChange = { onSelected(value) },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics {
                            role = Role.RadioButton
                            contentDescription = "wrap $fullName"
                        },
                ) {
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> CompactOptionDropdown(
    label: String,
    selectedLabel: String,
    options: List<DropdownOption<T>>,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box {
            Surface(
                onClick = { expanded = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = AppIcons.ArrowDropDown,
                        contentDescription = "Select $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        onClick = {
                            expanded = false
                            onOptionSelected(option.value)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemCountStepper(
    count: Int,
    minCount: Int,
    maxCount: Int,
    onRemove: () -> Unit,
    onAdd: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Items",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepperActionButton(
                enabled = count > minCount,
                contentDescription = "Remove item",
                onClick = onRemove,
            ) {
                Icon(
                    imageVector = AppIcons.Remove,
                    contentDescription = "Remove item",
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(20.dp),
                textAlign = TextAlign.Center,
            )
            StepperActionButton(
                enabled = count < maxCount,
                contentDescription = "Add item",
                onClick = onAdd,
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = "Add item",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun StepperActionButton(
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .semantics { this.contentDescription = contentDescription },
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.4f)
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            icon()
        }
    }
}

@Composable
private fun LiveConfigReadout(
    direction: FlexDirection,
    wrap: FlexWrap,
    justifyContent: FlexJustifyContent,
    alignItems: FlexAlignItems,
    highlightedToken: ConfigToken?,
    presetNote: String?,
) {
    val highlightStyle = SpanStyle(
        background = MaterialTheme.colorScheme.primaryContainer,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        fontWeight = FontWeight.Bold,
    )
    val normalStyle = SpanStyle(color = MaterialTheme.colorScheme.onSurface)
    val mutedStyle = SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)

    val tokens = listOf(
        ConfigToken.Direction to "direction(${directionOptionLabel(direction)})",
        ConfigToken.Wrap to "wrap(${wrapOptionLabel(wrap)})",
        ConfigToken.JustifyContent to "justifyContent(${justifyOptionLabel(justifyContent)})",
        ConfigToken.AlignItems to "alignItems(${alignOptionLabel(alignItems)})",
    )

    val codeLine = buildAnnotatedString {
        withStyle(mutedStyle) { append("FlexBox(config = { ") }
        tokens.forEachIndexed { idx, (token, text) ->
            if (idx > 0) {
                withStyle(mutedStyle) { append("; ") }
            }
            if (token == highlightedToken) {
                withStyle(highlightStyle) { append(" $text ") }
            } else {
                withStyle(normalStyle) { append(text) }
            }
        }
        withStyle(mutedStyle) { append(" })") }
        if (presetNote != null) {
            withStyle(mutedStyle) { append("  $presetNote") }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = codeLine,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun StatusSummaryStrip(
    items: List<FlexBoxSimItem>,
    isRow: Boolean,
    isNoWrap: Boolean,
    metricsState: FlexStageMetricsState,
) {
    val density = LocalDensity.current
    val stageSizePx = metricsState.stageSizePx
    val stageWidthDp = with(density) { stageSizePx.width.toDp().value.roundToInt() }
    val stageHeightDp = with(density) { stageSizePx.height.toDp().value.roundToInt() }
    val containerMainDp = if (isRow) stageWidthDp else stageHeightDp

    val activePairs = items.mapNotNull { item ->
        metricsState.targetItemSizes[item.id]?.let { item to it }
    }
    val totalBasisMainDp = items.sumOf { if (isRow) it.baseWidthDp else it.baseHeightDp }
    val totalActualMainPx = activePairs.sumOf { (_, sz) -> if (isRow) sz.width else sz.height }
    val totalActualMainDp = with(density) { totalActualMainPx.toDp().value.roundToInt() }

    val collapsedItems = activePairs
        .filter { (_, sz) -> (if (isRow) sz.width else sz.height) == 0 }
        .map { (item, _) -> item.id }

    val minClampedItems = activePairs
        .filter { (item, sz) ->
            val minMain = if (isRow) item.minWidthDp else item.minHeightDp
            val baseMain = if (isRow) item.baseWidthDp else item.baseHeightDp
            val actualMain = with(density) { (if (isRow) sz.width else sz.height).toDp().value.roundToInt() }
            minMain > 0 && actualMain in 1..minMain && (baseMain > minMain || totalBasisMainDp > containerMainDp)
        }
        .map { (item, sz) ->
            val actualMain = with(density) { (if (isRow) sz.width else sz.height).toDp().value.roundToInt() }
            item.id to actualMain
        }

    val overflowPx = computeOverflowPx(
        items = items,
        targetSizes = metricsState.targetItemSizes,
        stageSizePx = stageSizePx,
        isRow = isRow,
        isNoWrap = isNoWrap,
    )
    val overflowDp = overflowDpFromPx(overflowPx, density)
    val fillRatio = if (containerMainDp > 0 && isNoWrap) {
        (totalActualMainDp.toFloat() / containerMainDp.toFloat()).coerceIn(0f, 1f)
    } else if (containerMainDp > 0) {
        (totalBasisMainDp.toFloat() / containerMainDp.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Tiny Basis vs Actual fill indicator bar
        Box(
            modifier = Modifier
                .width(72.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fillRatio)
                    .background(
                        if (overflowDp > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    ),
            )
        }

        val summaryText = if (isNoWrap && totalActualMainDp > 0) {
            "Basis ${totalBasisMainDp}dp -> Actual ${totalActualMainDp}dp / ${containerMainDp}dp"
        } else {
            "Basis ${totalBasisMainDp}dp  |  Container ${stageWidthDp}×${stageHeightDp}dp"
        }
        Text(
            text = summaryText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (minClampedItems.isNotEmpty()) {
            val minLabel = if (minClampedItems.size == 1) {
                val (id, size) = minClampedItems.first()
                "Item $id: min ${size}dp"
            } else {
                "${minClampedItems.size} items at min"
            }
            StatusBadge(
                text = minLabel,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }

        if (collapsedItems.isNotEmpty()) {
            val collapsedLabel = if (collapsedItems.size == 1) {
                "Item ${collapsedItems.first()}: 0dp"
            } else {
                "Items ${collapsedItems.joinToString(",")}: 0dp"
            }
            StatusBadge(
                text = collapsedLabel,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        }

        if (overflowDp > 0) {
            StatusBadge(
                text = "Overflow +${overflowDp}dp",
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/**
 * Reports 0 intrinsic width/height so [FlexBox] never queries the animating `animateBounds` node
 * or child [Text] intrinsic widths, while still respecting any `widthIn`/`heightIn(min)` placed
 * outside this modifier.
 */
private val ZeroIntrinsicsModifier = object : LayoutModifier {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.place(0, 0)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurable: IntrinsicMeasurable,
        height: Int,
    ): Int = 0

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurable: IntrinsicMeasurable,
        height: Int,
    ): Int = 0

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurable: IntrinsicMeasurable,
        width: Int,
    ): Int = 0

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurable: IntrinsicMeasurable,
        width: Int,
    ): Int = 0
}

@Composable
private fun ZeroIntrinsicBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
        measurePolicy = ZeroIntrinsicMeasurePolicy,
    )
}

private val ZeroIntrinsicMeasurePolicy = object : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        val width = constraints.constrainWidth(placeables.maxOfOrNull { it.width } ?: 0)
        val height = constraints.constrainHeight(placeables.maxOfOrNull { it.height } ?: 0)
        return layout(width, height) {
            placeables.forEach {
                it.placeRelative(
                    x = (width - it.width) / 2,
                    y = (height - it.height) / 2,
                )
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int = 0

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int = 0

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ): Int = 0

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ): Int = 0
}

private fun createDirectionIcon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f,
    ).addPath(
        pathData = PathParser().parsePathString(pathData).toNodes(),
        fill = SolidColor(Color.Black),
    ).build()

private val DirectionRowIcon: ImageVector by lazy {
    createDirectionIcon("DirectionRow", "M647,520L160,520L160,440L647,440L423,216L480,160L800,480L480,800L423,744L647,520Z")
}

private val DirectionRowReverseIcon: ImageVector by lazy {
    createDirectionIcon("DirectionRowReverse", "M313,520L537,744L480,800L160,480L480,160L537,216L313,440L800,440L800,520L313,520Z")
}

private val DirectionColumnIcon: ImageVector by lazy {
    createDirectionIcon("DirectionColumn", "M440,160L440,647L216,423L160,480L480,800L800,480L744,423L520,647L520,160L440,160Z")
}

private val DirectionColumnReverseIcon: ImageVector by lazy {
    createDirectionIcon("DirectionColumnReverse", "M440,800L440,313L216,537L160,480L480,160L800,480L744,537L520,313L520,800L440,800Z")
}

private fun formatFactor(value: Float): String {
    val rounded = value.toInt()
    return if (value == rounded.toFloat()) {
        rounded.toString()
    } else {
        ((value * 10f).roundToInt() / 10f).toString()
    }
}

@Preview(widthDp = 896, heightDp = 504, showBackground = true)
@Composable
private fun FlexBoxSimulatorPreview() {
    FlexBoxSimulator()
}
