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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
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

    var stageSizePx by remember { mutableStateOf(IntSize.Zero) }
    val measurements = remember { mutableStateMapOf<Int, MeasuredFlexItem>() }
    val density = LocalDensity.current

    fun applyPreset(preset: FlexBoxPreset) {
        activePreset = preset
        direction = preset.direction
        wrap = preset.wrap
        justifyContent = preset.justifyContent
        alignItems = preset.alignItems
        items = preset.items
        measurements.clear()
    }

    val isRow = direction == FlexDirection.Row || direction == FlexDirection.RowReverse
    val stageWidthDp = with(density) { stageSizePx.width.toDp().value.roundToInt() }
    val stageHeightDp = with(density) { stageSizePx.height.toDp().value.roundToInt() }
    val containerMainDp = if (isRow) stageWidthDp else stageHeightDp
    val containerMainPx = if (isRow) stageSizePx.width else stageSizePx.height

    val activeMeasurements = items.mapNotNull { item -> measurements[item.id]?.let { item to it } }
    val totalBasisMainDp = items.sumOf { if (isRow) it.baseWidthDp else it.baseHeightDp }
    val totalActualMainPx = activeMeasurements.sumOf { (_, m) -> if (isRow) m.widthPx else m.heightPx }
    val totalActualMainDp = with(density) { totalActualMainPx.toDp().value.roundToInt() }

    val collapsedItems = activeMeasurements
        .filter { (_, m) -> (if (isRow) m.widthPx else m.heightPx) == 0 }
        .map { (item, _) -> item.id }

    val minClampedItems = activeMeasurements
        .filter { (item, m) ->
            val minMain = if (isRow) item.minWidthDp else item.minHeightDp
            val baseMain = if (isRow) item.baseWidthDp else item.baseHeightDp
            val actualMain = if (isRow) m.widthDp else m.heightDp
            minMain > 0 && actualMain in 1..minMain && (baseMain > minMain || totalBasisMainDp > containerMainDp)
        }
        .map { (item, m) -> item.id to (if (isRow) m.widthDp else m.heightDp) }

    val edgeOverflowPx = if (stageSizePx.width <= 0 || stageSizePx.height <= 0 || activeMeasurements.isEmpty()) {
        0
    } else if (isRow) {
        val maxRight = activeMeasurements.maxOf { (_, m) -> m.leftPx + m.widthPx }
        val minLeft = activeMeasurements.minOf { (_, m) -> m.leftPx }
        maxOf(0, maxRight - stageSizePx.width, -minLeft)
    } else {
        val maxBottom = activeMeasurements.maxOf { (_, m) -> m.topPx + m.heightPx }
        val minTop = activeMeasurements.minOf { (_, m) -> m.topPx }
        maxOf(0, maxBottom - stageSizePx.height, -minTop)
    }

    val rawOverflowPx = maxOf(
        edgeOverflowPx,
        if (wrap == FlexWrap.NoWrap && containerMainPx > 0) {
            maxOf(0, totalActualMainPx - containerMainPx)
        } else {
            0
        },
    )
    // Ignore sub-dp pixel rounding differences when FlexBox shrinks items tightly to fit.
    val overflowDp = if (rawOverflowPx > density.density) {
        with(density) { rawOverflowPx.toDp().value.roundToInt() }
    } else {
        0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Preset strip and description
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        modifier = Modifier.height(30.dp),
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Text(
                text = activePreset?.description
                    ?: "Custom layout. Adjust container controls or add and remove boxes, or pick a preset to reset.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Container controls and item count stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            CompactOptionDropdown(
                label = "direction",
                selectedLabel = directionOptionLabel(direction),
                options = FlexDirectionOptions,
                onOptionSelected = {
                    direction = it
                    activePreset = null
                },
                modifier = Modifier.weight(1.05f),
            )
            CompactOptionDropdown(
                label = "wrap",
                selectedLabel = wrapOptionLabel(wrap),
                options = FlexWrapOptions,
                onOptionSelected = {
                    wrap = it
                    activePreset = null
                },
                modifier = Modifier.weight(0.95f),
            )
            CompactOptionDropdown(
                label = "justifyContent",
                selectedLabel = justifyOptionLabel(justifyContent),
                options = FlexJustifyOptions,
                onOptionSelected = {
                    justifyContent = it
                    activePreset = null
                },
                modifier = Modifier.weight(1.15f),
            )
            CompactOptionDropdown(
                label = "alignItems",
                selectedLabel = alignOptionLabel(alignItems),
                options = FlexAlignOptions,
                onOptionSelected = {
                    alignItems = it
                    activePreset = null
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
                        measurements.remove(removed.id)
                        activePreset = null
                    }
                },
                onAdd = {
                    if (items.size < MaxSimulatorItems) {
                        val nextId = (items.maxOfOrNull { it.id } ?: 0) + 1
                        val template = AdditionalItemTemplates[(nextId - 1) % AdditionalItemTemplates.size]
                        items = items + template.copy(id = nextId)
                        activePreset = null
                    }
                },
            )
        }

        // Real Compose FlexBox stage, clipped cleanly at the container border
        val stageShape = RoundedCornerShape(10.dp)
        val stageBorderColor = if (overflowDp > 0) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.outline
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(stageShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(1.5.dp, stageBorderColor, stageShape)
                .clipToBounds()
                .onSizeChanged { stageSizePx = it },
        ) {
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
                    val basisMainDp = if (isRow) item.baseWidthDp else item.baseHeightDp
                    val minMainDp = if (isRow) item.minWidthDp else item.minHeightDp
                    val isStretch = alignItems == FlexAlignItems.Stretch
                    val measurement = measurements[item.id]
                    val actualW = measurement?.widthDp ?: item.baseWidthDp
                    val actualH = measurement?.heightDp ?: item.baseHeightDp
                    val actualMain = if (isRow) actualW else actualH
                    val isMinClamped = minMainDp > 0 &&
                        actualMain in 1..minMainDp &&
                        (basisMainDp > minMainDp || totalBasisMainDp > containerMainDp)

                    var childModifier: Modifier = Modifier.flex {
                        basis(basisMainDp.dp)
                        if (item.grow > 0f) {
                            grow(item.grow)
                        }
                        shrink(item.shrink)
                    }

                    childModifier = if (isRow) {
                        val withMin = if (item.minWidthDp > 0) {
                            childModifier.widthIn(min = item.minWidthDp.dp)
                        } else {
                            childModifier
                        }
                        if (isStretch) {
                            withMin.heightIn(min = item.baseHeightDp.dp)
                        } else {
                            withMin.height(item.baseHeightDp.dp)
                        }
                    } else {
                        val withMin = if (item.minHeightDp > 0) {
                            childModifier.heightIn(min = item.minHeightDp.dp)
                        } else {
                            childModifier
                        }
                        if (isStretch) {
                            withMin.widthIn(min = item.baseWidthDp.dp)
                        } else {
                            withMin.width(item.baseWidthDp.dp)
                        }
                    }

                    ZeroIntrinsicBox(
                        modifier = childModifier
                            .clipToBounds()
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInParent()
                                val next = MeasuredFlexItem(
                                    widthPx = coords.size.width,
                                    heightPx = coords.size.height,
                                    leftPx = pos.x.roundToInt(),
                                    topPx = pos.y.roundToInt(),
                                    widthDp = with(density) { coords.size.width.toDp().value.roundToInt() },
                                    heightDp = with(density) { coords.size.height.toDp().value.roundToInt() },
                                )
                                if (measurements[item.id] != next) {
                                    measurements[item.id] = next
                                }
                            },
                    ) {
                        if (actualW > 0 && actualH > 0) {
                            FlexItemCard(
                                item = item,
                                colorIndex = index,
                                widthDp = actualW,
                                heightDp = actualH,
                                minMainDp = minMainDp,
                                isMinClamped = isMinClamped,
                            )
                        }
                    }
                }
            }
        }

        // Compact status summary strip
        StatusSummaryStrip(
            stageWidthDp = stageWidthDp,
            stageHeightDp = stageHeightDp,
            totalBasisMainDp = totalBasisMainDp,
            totalActualMainDp = totalActualMainDp,
            isNoWrap = wrap == FlexWrap.NoWrap,
            collapsedItems = collapsedItems,
            minClampedItems = minClampedItems,
            overflowDp = overflowDp,
        )
    }
}
// [END android_compose_layouts_flexbox_simulator]

private const val MinSimulatorItems = 1
private const val MaxSimulatorItems = 8

private data class FlexBoxSimItem(
    val id: Int,
    val baseWidthDp: Int,
    val baseHeightDp: Int,
    val minWidthDp: Int = 0,
    val minHeightDp: Int = 0,
    val grow: Float = 0f,
    val shrink: Float = 1f,
)

private data class MeasuredFlexItem(
    val widthPx: Int,
    val heightPx: Int,
    val leftPx: Int,
    val topPx: Int,
    val widthDp: Int,
    val heightDp: Int,
)

private data class DropdownOption<T>(
    val label: String,
    val value: T,
)

private enum class FlexBoxPreset(
    val label: String,
    val description: String,
    val direction: FlexDirection,
    val wrap: FlexWrap,
    val justifyContent: FlexJustifyContent,
    val alignItems: FlexAlignItems,
    val items: List<FlexBoxSimItem>,
) {
    Default(
        label = "Default",
        description = "3 items totaling 440dp fit with spare space. Try changing justifyContent or alignItems.",
        direction = FlexDirection.Row,
        wrap = FlexWrap.NoWrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Start,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 150, baseHeightDp = 68),
            FlexBoxSimItem(id = 2, baseWidthDp = 120, baseHeightDp = 112),
            FlexBoxSimItem(id = 3, baseWidthDp = 170, baseHeightDp = 84),
        ),
    ),
    Grow(
        label = "Grow",
        description = "Extra space is distributed in a 1:2:1 ratio using grow(1f), grow(2f), and grow(1f).",
        direction = FlexDirection.Row,
        wrap = FlexWrap.NoWrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Center,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 100, baseHeightDp = 76, grow = 1f),
            FlexBoxSimItem(id = 2, baseWidthDp = 100, baseHeightDp = 108, grow = 2f),
            FlexBoxSimItem(id = 3, baseWidthDp = 100, baseHeightDp = 76, grow = 1f),
        ),
    ),
    Wrap(
        label = "Wrap",
        description = "5 items exceed one row, so FlexWrap.Wrap flows items 4 and 5 onto a second line.",
        direction = FlexDirection.Row,
        wrap = FlexWrap.Wrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Start,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 190, baseHeightDp = 72),
            FlexBoxSimItem(id = 2, baseWidthDp = 210, baseHeightDp = 88),
            FlexBoxSimItem(id = 3, baseWidthDp = 180, baseHeightDp = 72),
            FlexBoxSimItem(id = 4, baseWidthDp = 220, baseHeightDp = 80),
            FlexBoxSimItem(id = 5, baseWidthDp = 170, baseHeightDp = 72),
        ),
    ),
    ShrinkMin(
        label = "Shrink & Min",
        description = "Item 1 stops at its 300dp min width while Item 3 (shrink = 6) collapses to 0dp.",
        direction = FlexDirection.Row,
        wrap = FlexWrap.NoWrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Start,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 340, baseHeightDp = 88, minWidthDp = 300, shrink = 1f),
            FlexBoxSimItem(id = 2, baseWidthDp = 500, baseHeightDp = 112, shrink = 0.5f),
            FlexBoxSimItem(id = 3, baseWidthDp = 320, baseHeightDp = 88, shrink = 6f),
        ),
    ),
    Overflow(
        label = "Overflow",
        description = "All 3 items hit their 280dp min width (840dp total) and overflow the NoWrap container.",
        direction = FlexDirection.Row,
        wrap = FlexWrap.NoWrap,
        justifyContent = FlexJustifyContent.Start,
        alignItems = FlexAlignItems.Start,
        items = listOf(
            FlexBoxSimItem(id = 1, baseWidthDp = 320, baseHeightDp = 88, minWidthDp = 280, shrink = 1f),
            FlexBoxSimItem(id = 2, baseWidthDp = 320, baseHeightDp = 112, minWidthDp = 280, shrink = 1f),
            FlexBoxSimItem(id = 3, baseWidthDp = 320, baseHeightDp = 88, minWidthDp = 280, shrink = 1f),
        ),
    ),
}

private val AdditionalItemTemplates = listOf(
    FlexBoxSimItem(id = 0, baseWidthDp = 130, baseHeightDp = 76),
    FlexBoxSimItem(id = 0, baseWidthDp = 160, baseHeightDp = 96),
    FlexBoxSimItem(id = 0, baseWidthDp = 110, baseHeightDp = 68),
    FlexBoxSimItem(id = 0, baseWidthDp = 145, baseHeightDp = 84),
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

private data class FlexItemColors(
    val container: Color,
    val content: Color,
    val border: Color,
)

@Composable
private fun flexItemColors(index: Int): FlexItemColors {
    val scheme = MaterialTheme.colorScheme
    return when (index % 6) {
        0 -> FlexItemColors(scheme.primary, scheme.onPrimary, scheme.primary)
        1 -> FlexItemColors(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.outline)
        2 -> FlexItemColors(scheme.secondary, scheme.onSecondary, scheme.secondary)
        3 -> FlexItemColors(scheme.tertiaryContainer, scheme.onTertiaryContainer, scheme.outline)
        4 -> FlexItemColors(scheme.tertiary, scheme.onTertiary, scheme.tertiary)
        else -> FlexItemColors(scheme.secondaryContainer, scheme.onSecondaryContainer, scheme.outline)
    }
}

@Composable
private fun FlexItemCard(
    item: FlexBoxSimItem,
    colorIndex: Int,
    widthDp: Int,
    heightDp: Int,
    minMainDp: Int,
    isMinClamped: Boolean,
) {
    val colors = flexItemColors(colorIndex)
    val shape = RoundedCornerShape(8.dp)
    val borderColor = if (isMinClamped) MaterialTheme.colorScheme.error else colors.border
    val borderWidth = if (isMinClamped) 2.dp else 1.dp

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
            .padding(2.dp)
            .clip(shape)
            .background(colors.container)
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
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                Text(
                    text = "${widthDp}×${heightDp}dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.content.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                if (badgeText != null && heightDp >= 74 && widthDp >= 86) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isMinClamped) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            colors.content.copy(alpha = 0.16f)
                        },
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMinClamped) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                colors.content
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
                    color = colors.content,
                    maxLines = 1,
                )
                Text(
                    text = "${widthDp}×${heightDp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.content.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
        } else if (widthDp >= 20 && heightDp >= 20) {
            Text(
                text = "${item.id}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.content,
                maxLines = 1,
            )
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = true },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 8.dp, end = 4.dp),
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
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(18.dp),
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
                    modifier = Modifier.size(16.dp),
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
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = Modifier
            .size(32.dp)
            .clip(shape)
            .clickable(enabled = enabled, onClickLabel = contentDescription, onClick = onClick),
        shape = shape,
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
private fun StatusSummaryStrip(
    stageWidthDp: Int,
    stageHeightDp: Int,
    totalBasisMainDp: Int,
    totalActualMainDp: Int,
    isNoWrap: Boolean,
    collapsedItems: List<Int>,
    minClampedItems: List<Pair<Int, Int>>,
    overflowDp: Int,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val baseMetrics = buildString {
                append("Container: ${stageWidthDp}×${stageHeightDp}dp")
                append("  •  Basis: ${totalBasisMainDp}dp")
                if (isNoWrap && totalActualMainDp > 0) {
                    append("  •  Actual: ${totalActualMainDp}dp")
                }
            }
            Text(
                text = baseMetrics,
                style = MaterialTheme.typography.labelSmall,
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
 * Custom layout whose intrinsic min/max dimensions are 0 so [FlexBox] resolves flexible item
 * sizes solely from `Modifier.flex` and explicit `widthIn`/`heightIn` constraints rather than
 * child [Text] intrinsic widths.
 */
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

private fun formatFactor(value: Float): String {
    val rounded = value.toInt()
    return if (value == rounded.toFloat()) {
        rounded.toString()
    } else {
        ((value * 10f).roundToInt() / 10f).toString()
    }
}

@Preview(widthDp = 768, heightDp = 432, showBackground = true)
@Composable
private fun FlexBoxSimulatorPreview() {
    FlexBoxSimulator()
}
