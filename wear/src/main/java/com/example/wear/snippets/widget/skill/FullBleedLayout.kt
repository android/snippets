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

package com.example.wear.snippets.widget.skill

// [START android_wear_widget_skill_full_bleed]
import android.graphics.Bitmap
import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteArrangement
import androidx.compose.remote.creation.compose.layout.RemoteBox
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteContentScale
import androidx.compose.remote.creation.compose.layout.RemoteImage
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.background
import androidx.compose.remote.creation.compose.modifier.fillMaxSize
import androidx.compose.remote.creation.compose.state.RemoteImageBitmap
import androidx.compose.remote.creation.compose.state.rc
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.glance.wear.WearWidgetData
import androidx.glance.wear.WearWidgetDocument

fun fullBleedBackgroundDocument(
    backgroundBitmap: Bitmap?,
    content: @RemoteComposable @Composable () -> Unit,
): WearWidgetData =
    WearWidgetDocument(
        background = {
            if (backgroundBitmap != null) {
                RemoteImage(
                    bitmap =
                    RemoteImageBitmap(backgroundBitmap.asImageBitmap()),
                    contentDescription = null,
                    modifier = RemoteModifier.fillMaxSize(),
                    contentScale = RemoteContentScale.Crop,
                )
            } else {
                RemoteBox(
                    modifier =
                    RemoteModifier.fillMaxSize()
                        .background(Color(0xFF1C1B1F).rc)
                )
            }
        }
    ) {
        RemoteColumn(
            modifier = RemoteModifier.fillMaxSize(),
            verticalArrangement = RemoteArrangement.Center,
            horizontalAlignment = RemoteAlignment.CenterHorizontally,
        ) {
            content()
        }
    }
// [END android_wear_widget_skill_full_bleed]
