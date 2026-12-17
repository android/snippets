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

package com.example.xr.godot

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialActivityPanel
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.offset
import androidx.xr.compose.subspace.layout.resizable
import androidx.xr.compose.subspace.layout.width
import androidx.xr.compose.subspace.rememberSpatialActivityPanelController
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotActivity
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot

@Composable
private fun GodotSpatialActivityPanelExample() {
    // [START androidxr_godot_spatial_activity_panel]
    val godotController = rememberSpatialActivityPanelController(
        Intent(LocalContext.current, GodotSpatialContainerActivity::class.java),
    )

    Subspace {
        SpatialPanel(
            modifier = SubspaceModifier.width(360.dp).height(420.dp)
                .offset(x = (-560).dp).movable().resizable(),
        ) {
            // Your 2D Compose UI
        }

        SpatialActivityPanel(controller = godotController)
    }
    // [END androidxr_godot_spatial_activity_panel]
}

// [START androidxr_godot_container_activity]
class GodotSpatialContainerActivity : GodotActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (packageManager.hasSystemFeature("android.software.xr.api.openxr")) {
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        }
    }

    override fun getCommandLine(): MutableList<String> =
        super.getCommandLine().toMutableList().apply {
            val flag = if (packageManager.hasSystemFeature("android.software.xr.api.openxr")) {
                "--xr_mode_openxr"
            } else {
                "--xr_mode_regular"
            }
            if (flag !in this) add(flag)
        }
}
// [END androidxr_godot_container_activity]

// [START androidxr_godot_plugin]
class CubeColorPlugin(godot: Godot) : GodotPlugin(godot) {
    private val colorChangedSignal = SignalInfo("color_changed", String::class.java)

    override fun getPluginName(): String = "CubeColorPlugin"
    override fun getPluginSignals(): Set<SignalInfo> = setOf(colorChangedSignal)

    fun emitColorChanged(hexColor: String) = emitSignal(colorChangedSignal, hexColor)

    @UsedByGodot
    fun onSpatialContainerBoundsChanged(boundsMeters: String) {
        // Update your MutableStateFlow for Compose UI
    }
}
// [END androidxr_godot_plugin]
