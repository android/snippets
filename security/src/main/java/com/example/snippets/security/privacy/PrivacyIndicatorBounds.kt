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

package com.example.snippets.security.privacy

import android.graphics.Rect
import android.os.Build
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView

// [START android_security_privacy_indicator_bounds]
@Composable
fun PrivacyIndicatorAwareScreen(modifier: Modifier = Modifier) {
    val view = LocalView.current
    var indicatorBounds by remember { mutableStateOf(Rect()) }

    DisposableEffect(view) {
        fun updateBounds() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.rootWindowInsets?.getPrivacyIndicatorBounds()?.let { bounds ->
                    indicatorBounds = bounds
                }
            }
        }

        updateBounds()
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateBounds()
        }
        view.addOnLayoutChangeListener(listener)

        onDispose {
            view.removeOnLayoutChangeListener(listener)
        }
    }

    val topPadding = with(LocalDensity.current) { indicatorBounds.bottom.toDp() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topPadding)
    ) {
        // Place UI elements that shouldn't overlap with privacy indicators.
    }
}
// [END android_security_privacy_indicator_bounds]
