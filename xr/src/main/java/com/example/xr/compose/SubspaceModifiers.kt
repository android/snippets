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

package com.example.xr.compose

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialBox
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.layout.MovePolicy
import androidx.xr.compose.subspace.layout.ResizePolicy
import androidx.xr.compose.subspace.layout.SpatialResizeEventType
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.offset
import androidx.xr.compose.subspace.layout.resizable
import androidx.xr.compose.subspace.layout.rotate
import androidx.xr.compose.subspace.layout.width
import androidx.xr.compose.unit.DpVolumeSize
import androidx.xr.runtime.math.Quaternion

@Composable
private fun SubspaceModifiersOffset() {
    Subspace {
        // [START androidxr_compose_SubspaceModifiersOffset]
        SpatialBox {
            SpatialPanel(
                modifier = SubspaceModifier
                    .width(420.dp)
                    .height(720.dp)
                    .offset(x = (-320).dp, y = 0.dp, z = 0.dp)
                    .movable(movePolicy = MovePolicy.system())
            ) {
                StartPanelContent()
            }
            SpatialPanel(
                modifier = SubspaceModifier
                    .width(640.dp)
                    .height(720.dp)
                    .offset(x = 240.dp, y = 0.dp, z = 0.dp)
                    .movable(movePolicy = MovePolicy.system())
            ) {
                DetailPanelContent()
            }
        }
        // [END androidxr_compose_SubspaceModifiersOffset]
    }
}

@Composable
private fun SubspaceModifiersMovableSystem() {
    Subspace {
        // [START androidxr_compose_SubspaceModifiersMovableSystem]
        SpatialPanel(
            modifier = SubspaceModifier.movable(
                enabled = true,
                movePolicy = MovePolicy.system(scaleWithDistance = true)
            )
        ) {
            Text("The user can move me around!")
        }
        // [END androidxr_compose_SubspaceModifiersMovableSystem]
    }
}

@Composable
private fun SubspaceModifiersMovableCustom() {
    Subspace {
        // [START androidxr_compose_SubspaceModifiersMovableCustom]
        var offsetX by remember { mutableStateOf(0.dp) }
        var offsetY by remember { mutableStateOf(0.dp) }
        var offsetZ by remember { mutableStateOf(0.dp) }
        var rotation by remember { mutableStateOf(Quaternion.Identity) }
        val density = LocalDensity.current

        SpatialPanel(
            modifier = SubspaceModifier
                .movable(
                    enabled = true,
                    movePolicy = MovePolicy.custom { moveEvent ->
                        offsetX = with(density) { moveEvent.pose.translation.x.toDp() }
                        offsetY = with(density) { moveEvent.pose.translation.y.toDp() }
                        offsetZ = with(density) { moveEvent.pose.translation.z.toDp() }
                        rotation = moveEvent.pose.rotation
                    }
                )
                .offset(x = offsetX, y = offsetY, z = offsetZ)
                .rotate(rotation)
        ) {
            Text("Custom movable panel")
        }
        // [END androidxr_compose_SubspaceModifiersMovableCustom]
    }
}

@Composable
private fun SubspaceModifiersResizable() {
    Subspace {
        // [START androidxr_compose_SubspaceModifiersResizable]
        // System-handled resizing with size limits
        SpatialPanel(
            modifier = SubspaceModifier.resizable(
                minimumSize = DpVolumeSize(150.dp, 150.dp, 0.dp),
                maximumSize = DpVolumeSize(800.dp, 800.dp, 0.dp),
                resizePolicy = ResizePolicy.Default
            )
        ) {
            Text("Basic Resizable")
        }

        // Custom resizing that updates layout state when the gesture ends
        val density = LocalDensity.current
        var panelWidth by remember { mutableStateOf(400.dp) }
        var panelHeight by remember { mutableStateOf(300.dp) }

        SpatialPanel(
            modifier = SubspaceModifier
                .width(panelWidth)
                .height(panelHeight)
                .resizable(
                    resizePolicy = ResizePolicy.custom { event ->
                        if (event.type == SpatialResizeEventType.End) {
                            with(density) {
                                panelWidth = event.size.width.toDp()
                                panelHeight = event.size.height.toDp()
                            }
                        }
                    }
                )
        ) {
            Text("Resizable with layout state")
        }
        // [END androidxr_compose_SubspaceModifiersResizable]
    }
}

@Composable
private fun DetailPanelContent() {}

@Composable
private fun StartPanelContent() {}
