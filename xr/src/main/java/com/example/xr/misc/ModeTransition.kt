/*
 * Copyright 2025 The Android Open Source Project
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

package com.example.xr.misc

import androidx.activity.ComponentActivity
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.painterResource
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.platform.LocalSpatialConfiguration
import androidx.xr.compose.platform.SpaceRequestResult
import androidx.xr.compose.platform.requestFullSpace
import androidx.xr.runtime.Session
import androidx.xr.scenecore.scene
import com.example.xr.R
import kotlinx.coroutines.launch

@Composable
fun ModeTransitionCompose() {
    // [START androidxr_misc_modeTransitionCompose]
    val session = LocalSession.current ?: return
    session.scene.requestHomeSpace()
    // or
    session.scene.requestFullSpace()
    // [END androidxr_misc_modeTransitionCompose]
}

fun modeTransitionScenecore(xrSession: Session) {
    // [START androidxr_misc_modeTransitionScenecore]
    xrSession.scene.requestHomeSpace()
    // [END androidxr_misc_modeTransitionScenecore]
}

// [START androidxr_misc_modeTransitionToggleButton]
@Composable
fun TopBarSpaceToggle() {
    if (!LocalSpatialConfiguration.current.hasXrSpatialFeature) return
    val session = LocalSession.current ?: return
    val isFullSpace = LocalSpatialCapabilities.current.isSpatialUiEnabled

    IconToggleButton(
        checked = isFullSpace,
        onCheckedChange = { enterFullSpace ->
            if (enterFullSpace) {
                session.scene.requestFullSpace()
            } else {
                session.scene.requestHomeSpace()
            }
        }
    ) {
        // Replace with your app's Home Space and Full Space icon resources.
        Icon(
            painter = painterResource(
                if (isFullSpace) R.drawable.ic_home_space else R.drawable.ic_full_space
            ),
            contentDescription = if (isFullSpace) "Enter Home Space" else "Enter Full Space"
        )
    }
}
// [END androidxr_misc_modeTransitionToggleButton]

// [START androidxr_misc_modeTransitionComponentActivity]
@Composable
fun EnterFullSpaceButton(activity: ComponentActivity) {
    val coroutineScope = rememberCoroutineScope()

    Button(
        onClick = {
            coroutineScope.launch {
                when (val result = activity.requestFullSpace()) {
                    SpaceRequestResult.Success -> { /* Entered Full Space */ }
                    SpaceRequestResult.Unsupported -> { /* Non-XR device */ }
                    is SpaceRequestResult.Error -> { /* Handle result.cause */ }
                    else -> { /* Handle unexpected result */ }
                }
            }
        }
    ) {
        Text("Enter Full Space")
    }
}
// [END androidxr_misc_modeTransitionComponentActivity]
