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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlexAlignContent
import androidx.compose.foundation.layout.FlexAlignItems
import androidx.compose.foundation.layout.FlexAlignSelf
import androidx.compose.foundation.layout.FlexBasis
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.FlexJustifyContent
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.compose.snippets.layouts.content.BlueRoundedBox
import com.example.compose.snippets.layouts.content.GreenRoundedBox
import com.example.compose.snippets.layouts.content.OrangeRoundedBox
import com.example.compose.snippets.layouts.content.PinkRoundedBox
import com.example.compose.snippets.layouts.content.RedRoundedBox
import com.example.compose.snippets.ui.theme.PastelBlue
import com.example.compose.snippets.ui.theme.PastelGreen
import com.example.compose.snippets.ui.theme.PastelMauve
import com.example.compose.snippets.ui.theme.PastelOrange
import com.example.compose.snippets.ui.theme.PastelPurple
import com.example.compose.snippets.ui.theme.PastelRed

@Preview(showBackground = true)
@Composable
fun HelloWorld() {
    // [START android_compose_layouts_flexbox_basic_1]
    FlexBox(
        config = {
            direction(FlexDirection.Column)
            alignItems(FlexAlignItems.Center)
        }
    ) {
        Text(text = "Hello", fontSize = 48.sp)
        Text(text = "World!", fontSize = 48.sp)
    }
    // [END android_compose_layouts_flexbox_basic_1]
}

/**
 * A FlexBox that wraps with variable width items that grow equally to fill the available space
 */
@Preview(widthDp = 1200, showBackground = true, backgroundColor = 0xFF777777)
@Preview(widthDp = 420, showBackground = true, backgroundColor = 0xFF777777)
@Preview(widthDp = 350, showBackground = false, backgroundColor = 0xFF777777)
@Composable
fun WrapWithGrow() {
    // [START android_compose_layouts_flexbox_basic_2]
    FlexBox(
        config = {
            wrap(FlexWrap.Wrap)
            gap(8.dp)
        }
    ) {
        // All boxes have an intrinsic width of 100.dp
        // Some grow to fill any remaining space on the row.
        RedRoundedBox()
        BlueRoundedBox()
        GreenRoundedBox(modifier = Modifier.flex { grow(1.0f) })
        OrangeRoundedBox(modifier = Modifier.flex { grow(1.0f) })
        PinkRoundedBox(modifier = Modifier.flex { grow(1.0f) })
    }
    // [END android_compose_layouts_flexbox_basic_2]
}

@Preview
@Composable
fun ContainerSnippet(){
    // [START android_compose_layouts_flexbox_container_1]
    FlexBox(
        config = {
            direction(FlexDirection.Column)
            wrap(FlexWrap.Wrap)
            alignItems(FlexAlignItems.Center)
            alignContent(FlexAlignContent.SpaceAround)
            justifyContent(FlexJustifyContent.Center)
            gap(16.dp)
        }
    ) { // child items
    }
    // [END android_compose_layouts_flexbox_container_1]
}

@Preview
@Composable
fun ItemSnippet(){
    // [START android_compose_layouts_flexbox_item_1]
    FlexBox {
        RedRoundedBox(
            modifier = Modifier.flex {
                basis(FlexBasis.Auto)
                grow(1.0f)
                shrink(0.5f)
            }
        )
    }
    // [END android_compose_layouts_flexbox_item_1]
}

@Preview(showBackground = true, widthDp = 600, backgroundColor = 0xFF777777)
annotation class FlexBasisPreview

@FlexBasisPreview
@Composable
fun BasisAuto() {
    // [START android_compose_layouts_flexbox_item_basis_1]
    FlexBox {
        RedRoundedBox(
            Modifier.flex { basis(FlexBasis.Auto) }
        )
        BlueRoundedBox(
            Modifier.flex { basis(FlexBasis.Auto) }
        )
    }
    // [END android_compose_layouts_flexbox_item_basis_1]
}

@FlexBasisPreview
@Composable
fun BasisDp() {
    // [START android_compose_layouts_flexbox_item_basis_2]
    FlexBox {
        RedRoundedBox(
            Modifier.flex { basis(200.dp) }
        )
        BlueRoundedBox(
            Modifier.flex { basis(100.dp) }
        )
    }
    // [END android_compose_layouts_flexbox_item_basis_2]
}

@FlexBasisPreview
@Composable
fun BasisPercent() {
    // [START android_compose_layouts_flexbox_item_basis_3]
    FlexBox {
        RedRoundedBox(
            Modifier.flex { basis(0.7f) }
        )
        BlueRoundedBox(
            Modifier.flex { basis(0.3f) }
        )
    }
    // [END android_compose_layouts_flexbox_item_basis_3]
}


@Preview(showBackground = true, widthDp = 600, backgroundColor = 0xFF777777)
annotation class FlexGrowPreview

@FlexGrowPreview
@Composable
fun FlexGrowSingleBefore() {
    FlexBox {
        RedRoundedBox(title = "100dp")
        BlueRoundedBox(title = "100dp")
        GreenRoundedBox(title = "100dp")
    }
}

@FlexGrowPreview
@Composable
fun FlexGrowSingle() {
    // [START android_compose_layouts_flexbox_item_grow_1]
    FlexBox {
        RedRoundedBox(
            title = "400dp",
            modifier = Modifier.flex { grow(1f) }
        )
        BlueRoundedBox(title = "100dp")
        GreenRoundedBox(title = "100dp")
    }
    // [END android_compose_layouts_flexbox_item_grow_1]
}


@FlexGrowPreview
@Composable
fun FlexGrowMultiple() {
    // [START android_compose_layouts_flexbox_item_grow_2]
    FlexBox {
        RedRoundedBox(
            title = "150dp",
            modifier = Modifier.flex { grow(1f) }
        )
        BlueRoundedBox(
            title = "200dp",
            modifier = Modifier.flex { grow(2f) }
        )
        GreenRoundedBox(
            title = "250dp",
            modifier = Modifier.flex { grow(3f) }
        )
    }
    // [END android_compose_layouts_flexbox_item_grow_2]
}

@Preview(showBackground = true, widthDp = 700, backgroundColor = 0xFF777777)
@Preview(showBackground = true, widthDp = 500, backgroundColor = 0xFF777777)
@Preview(showBackground = true, widthDp = 450, backgroundColor = 0xFF777777)
@Composable
fun FlexShrink() {
    // [START android_compose_layouts_flexbox_item_shrink_1]
    FlexBox {
        Text(
            "The quick brown fox",
            fontSize = 36.sp,
            modifier = Modifier
                .background(PastelRed)
                .flex { shrink(1f) }
        )
        Text(
            "The quick brown fox",
            fontSize = 36.sp,
            modifier = Modifier
                .background(PastelBlue)
                .flex { shrink(0f) }
        )
    }
    // [END android_compose_layouts_flexbox_item_shrink_1]
}

@Preview(showBackground = true, widthDp = 500, heightDp = 200, backgroundColor = 0xFF777777)
@Composable
fun AlignSelfOverride() {
    // [START android_compose_layouts_flexbox_item_align_1]
    FlexBox(
        config = {
            alignItems(FlexAlignItems.Start)
        }
    ) {
        RedRoundedBox()
        BlueRoundedBox(modifier = Modifier.flex { alignSelf(FlexAlignSelf.Center) })
        GreenRoundedBox(modifier = Modifier.flex { alignSelf(FlexAlignSelf.End) })
        PinkRoundedBox(modifier = Modifier.flex { alignSelf(FlexAlignSelf.Stretch) })
        OrangeRoundedBox(modifier = Modifier.flex { alignSelf(FlexAlignSelf.Baseline) })
    }
    // [END android_compose_layouts_flexbox_item_align_1]
}

@Preview(showBackground = true, backgroundColor = 0xFF777777)
@Composable
fun OrderDefault() {
    // [START android_compose_layouts_flexbox_item_order_1]
    FlexBox {
        // Declared first, but will be placed after visually
        RedRoundedBox(
            title = "World"
        )

        // Declared second, but will be placed first visually
        BlueRoundedBox(
            title = "Hello",
            modifier = Modifier.flex {
                order(-1)
            }
        )
    }
    // [END android_compose_layouts_flexbox_item_order_1]
}

@Preview(showBackground = true)
@Composable
private fun FlexWrapVsShrink() {
    // [START android_compose_layouts_flexbox_item_wrap_vs_shrink]
    FlexBox(
        config = {
            wrap(FlexWrap.Wrap)
            gap(8.dp)
        },
        modifier = Modifier
            .width(250.dp)
            .padding(16.dp)
            .border(1.dp, Color.Blue)
    ) {
        Box(
            modifier = Modifier
                .flex {
                    basis(150.dp)
                    shrink(1f)
                }
                .height(100.dp)
                .background(PastelPurple),
            contentAlignment = Alignment.Center
        ) {
            Text("Box 1")
        }
        Box(
            modifier = Modifier
                .flex {
                    basis(150.dp)
                    shrink(1f)
                }
                .height(100.dp)
                .background(PastelMauve),
            contentAlignment = Alignment.Center
        ) {
            Text("Box 2")
        }
    }
    // [END android_compose_layouts_flexbox_item_wrap_vs_shrink]
}

@Preview(showBackground = true)
@Composable
private fun FlexWidthVsBasis() {
    // [START android_compose_layouts_flexbox_item_width_vs_basis]
    FlexBox(
        config = { gap(8.dp) },
        modifier = Modifier
            .width(250.dp)
            .padding(16.dp)
            .border(1.dp, Color.Red)
    ) {
        // Rigid: Does not shrink below 150dp, forcing Blue to absorb the deficit
        Box(
            modifier = Modifier
                .width(150.dp)
                .flex { shrink(1f) }
                .height(100.dp)
                .background(PastelRed),
            contentAlignment = Alignment.Center
        ) {
            Text("Red")
        }
        // Cooperative: Prefers 150dp but shrinks to fit the remaining space
        Box(
            modifier = Modifier
                .flex {
                    basis(150.dp)
                    shrink(1f)
                }
                .height(100.dp)
                .background(PastelBlue),
            contentAlignment = Alignment.Center
        ) {
            Text("Blue")
        }
    }
    // [END android_compose_layouts_flexbox_item_width_vs_basis]
}

@Preview(showBackground = true, widthDp = 450)
@Composable
private fun FlexFillMaxWidthVsGrow() {
    // [START android_compose_layouts_flexbox_item_fillmaxwidth_vs_grow]
    FlexBox(
        config = { gap(8.dp) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(1.dp, Color.Gray)
    ) {
        // Acts as an implicit grow(1f) when grow isn't set
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .background(PastelRed)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Red")
        }
        // Explicitly sets grow(1f), splitting remaining space equally with Red
        Box(
            modifier = Modifier
                .flex { grow(1f) }
                .height(100.dp)
                .background(PastelOrange),
            contentAlignment = Alignment.Center
        ) {
            Text("Orange")
        }
    }
    // [END android_compose_layouts_flexbox_item_fillmaxwidth_vs_grow]
}

@Preview(showBackground = true, widthDp = 450)
@Preview(showBackground = true, widthDp = 250)
@Composable
private fun FlexWidthInBounds() {
    // [START android_compose_layouts_flexbox_item_width_in]
    FlexBox(
        config = { gap(8.dp) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(1.dp, Color.Gray)
    ) {
        // Respects min (150dp) as a hard shrink floor, while grow can expand beyond max
        Box(
            modifier = Modifier
                .widthIn(min = 150.dp, max = 250.dp)
                .flex {
                    basis(200.dp)
                    shrink(1f)
                    grow(1f)
                }
                .height(100.dp)
                .background(PastelGreen),
            contentAlignment = Alignment.Center
        ) {
            Text("Bounded")
        }
        Box(
            modifier = Modifier
                .flex {
                    basis(150.dp)
                    shrink(1f)
                }
                .height(100.dp)
                .background(PastelBlue),
            contentAlignment = Alignment.Center
        ) {
            Text("Flexible")
        }
    }
    // [END android_compose_layouts_flexbox_item_width_in]
}

