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
import androidx.compose.ui.graphics.toComposeIntRect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntRect
import androidx.core.view.ViewCompat

// [START android_security_privacy_indicator_bounds]
@Composable
fun PrivacyIndicatorAwareScreen(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    var indicatorBounds by remember { mutableStateOf(IntRect.Zero) }

    DisposableEffect(view, configuration) {
        fun updateBounds() {
            indicatorBounds =
                ViewCompat.getRootWindowInsets(view)
                    ?.privacyIndicatorBounds
                    ?.toComposeIntRect()
                    ?: IntRect.Zero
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

    // Use indicatorBounds (in window coordinates) to avoid placing interactive
    // controls where the privacy indicator can appear (for example, in the top corner).
    val topInset = with(LocalDensity.current) {
        indicatorBounds.bottom.coerceAtLeast(0).toDp()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topInset)
    ) {
        // Place UI elements that shouldn't overlap with privacy indicators.
    }
}
// [END android_security_privacy_indicator_bounds]
