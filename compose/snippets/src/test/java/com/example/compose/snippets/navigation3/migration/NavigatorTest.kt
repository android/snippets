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

package com.example.compose.snippets.navigation3.migration

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Test

// [START android_compose_navigation3_migration_navigator_test]
class NavigatorTest {
    // [START_EXCLUDE]
    @Serializable private data object HomeRoute : NavKey
    @Serializable private data object BookmarksRoute : NavKey
    // [END_EXCLUDE]

    private fun createNavigator(): Pair<NavigationState, Navigator> {
        val topLevelRoutes = setOf(HomeRoute, BookmarksRoute)
        val state = NavigationState(
            startRoute = HomeRoute,
            topLevelRoute = mutableStateOf(HomeRoute),
            backStacks = topLevelRoutes.associateWith { key -> NavBackStack(key) },
        )
        return state to Navigator(state)
    }

    @Test
    fun switchTabsAndPreserveSubStackState() {
        val (state, navigator) = createNavigator()

        navigator.navigate(TopicRoute("compose"))
        navigator.navigate(BookmarksRoute)
        assertEquals(BookmarksRoute, state.currentKey)

        navigator.navigate(HomeRoute)
        assertEquals(TopicRoute("compose"), state.currentKey)
    }

    @Test
    fun goBackPopsChildThenReturnsToStartRoute() {
        val (state, navigator) = createNavigator()

        navigator.navigate(BookmarksRoute)
        navigator.navigate(TopicRoute("nav3"))
        navigator.goBack()
        assertEquals(BookmarksRoute, state.currentKey)

        navigator.goBack()
        assertEquals(HomeRoute, state.topLevelRoute)
    }
}
// [END android_compose_navigation3_migration_navigator_test]
