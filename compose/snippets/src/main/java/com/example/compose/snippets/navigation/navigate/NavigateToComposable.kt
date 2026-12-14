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

package com.example.compose.snippets.navigation.navigate

import androidx.navigation.NavController
import com.example.compose.snippets.navigation.navigate.NavigateToComposableSnippet.FriendsList
import kotlinx.serialization.Serializable

// FriendsList is wrapped so it doesn't collide with the FriendsList route in Navigate.kt.
private object NavigateToComposableSnippet {
    // [START android_compose_navigation_navigate_to_composable]
    @Serializable
    object FriendsList

    // [START_EXCLUDE silent]
}

private fun navigateToFriendsList(navController: NavController) {
    // [END_EXCLUDE]
    navController.navigate(route = FriendsList)
    // [END android_compose_navigation_navigate_to_composable]
}
