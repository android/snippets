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

package com.example.compose.snippets.components

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable

@Composable
private fun AppBarNavigationNavDisplay() {
    // [START android_compose_components_navigation_navdisplay]
    val backStack = rememberNavBackStack(Home)

    NavDisplay(
        backStack = backStack,
        entryProvider = entryProvider {
            entry<Home> {
                HomeScreen(
                    onNavigateToDetails = { backStack.add(Details) },
                    // [START_EXCLUDE]
                    modifier = Modifier,
                    // [END_EXCLUDE]
                )
            }
            entry<Details> {
                TopBarNavigationExample(
                    navigateBack = { backStack.removeLastOrNull() }
                )
            }
        }
    )
    // [END android_compose_components_navigation_navdisplay]
}

@Composable
private fun HomeScreen(
    onNavigateToDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onNavigateToDetails,
        modifier = modifier,
    ) {
        Text("View details")
    }
}

@Serializable
private data object Home : NavKey

@Serializable
private data object Details : NavKey
