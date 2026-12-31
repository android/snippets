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

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.invoke
import androidx.navigation3.runtime.deeplink.withBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import com.example.compose.snippets.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer

// [START android_compose_navigation3_migrate_fragments_home_screen]
@Composable
fun HomeScreen(
    onPlayClick: () -> Unit,
    onProfileClick: (userName: String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stringResource(R.string.trivia))
        OutlinedButton(onClick = onPlayClick) {
            Text(text = stringResource(R.string.play))
        }
        TextButton(onClick = { onProfileClick("Flo") }) {
            Text(text = stringResource(R.string.profile))
        }
    }
}
// [END android_compose_navigation3_migrate_fragments_home_screen]

// [START android_compose_navigation3_migrate_fragments_routes]
@Serializable
data object HomeRoute : NavKey

@Serializable
data object QuizRoute : NavKey

@Serializable
data class ResultRoute(val won: Boolean) : NavKey

@Serializable
data class ProfileRoute(val userName: String = "Guest") : NavKey
// [END android_compose_navigation3_migrate_fragments_routes]

// [START android_compose_navigation3_migrate_fragments_nav_display]
@Composable
fun App() {
    val backStack: NavBackStack<NavKey> = rememberNavBackStack(HomeRoute)
    NavDisplay(
        backStack = backStack,
        onBack = backStack::removeLastOrNull,
        entryProvider = entryProvider {
            entry<HomeRoute> {
                HomeScreen(
                    onPlayClick = { backStack.add(QuizRoute) },
                    onProfileClick = { userName -> backStack.add(ProfileRoute(userName)) },
                )
            }
            entry<QuizRoute> {
                QuizScreen(
                    onAnswerSelected = { won ->
                        backStack.popUpTo<HomeRoute>()
                        backStack.add(ResultRoute(won))
                    },
                )
            }
            entry<ResultRoute> { route ->
                ResultScreen(
                    won = route.won,
                    onPlayAgainClick = {
                        backStack.popUpTo<HomeRoute>()
                        backStack.add(QuizRoute)
                    },
                    onHomeClick = { backStack.popUpTo<HomeRoute>() },
                )
            }
            entry<ProfileRoute> { route ->
                ProfileScreen(userName = route.userName)
            }
        },
    )
}

private inline fun <reified T : NavKey> MutableList<NavKey>.popUpTo(
    inclusive: Boolean = false,
) {
    val targetIndex = indexOfLast { it is T }
    if (targetIndex >= 0) {
        val fromIndex = if (inclusive) targetIndex else targetIndex + 1
        subList(fromIndex, size).clear()
    }
}
// [END android_compose_navigation3_migrate_fragments_nav_display]

@Composable
private fun ViewModelDecoratorExample() {
    val backStack: NavBackStack<NavKey> = rememberNavBackStack(HomeRoute)
    // [START android_compose_navigation3_migrate_fragments_viewmodel_decorator]
    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        onBack = backStack::removeLastOrNull,
        entryProvider = entryProvider {
            // [START_EXCLUDE]
            entry<HomeRoute> {}
            // [END_EXCLUDE]
        },
    )
    // [END android_compose_navigation3_migrate_fragments_viewmodel_decorator]
}

@Composable
private fun TransitionsExample() {
    val backStack: NavBackStack<NavKey> = rememberNavBackStack(HomeRoute)
    // [START android_compose_navigation3_migrate_fragments_transitions]
    NavDisplay(
        backStack = backStack,
        onBack = backStack::removeLastOrNull,
        transitionSpec = {
            slideInHorizontally { it } togetherWith slideOutHorizontally { -it }
        },
        popTransitionSpec = {
            slideInHorizontally { -it } togetherWith slideOutHorizontally { it }
        },
        predictivePopTransitionSpec = { swipeEdge ->
            if (swipeEdge == NavigationEvent.EDGE_RIGHT) {
                slideInHorizontally { it } togetherWith slideOutHorizontally { -it }
            } else {
                slideInHorizontally { -it } togetherWith slideOutHorizontally { it }
            }
        },
        entryProvider = entryProvider {
            // Uses NavDisplay's default horizontal slide transition
            entry<HomeRoute> {
                // [START_EXCLUDE]
                HomeScreen(onPlayClick = {}, onProfileClick = {})
                // [END_EXCLUDE]
            }

            // Overrides forward enter and exit with a fade transition
            entry<ResultRoute>(
                metadata = metadata {
                    put(NavDisplay.TransitionKey) {
                        fadeIn() togetherWith fadeOut()
                    }
                },
            ) { route ->
                ResultScreen(
                    won = route.won,
                    onPlayAgainClick = {
                        backStack.popUpTo<HomeRoute>()
                        backStack.add(QuizRoute)
                    },
                    onHomeClick = { backStack.popUpTo<HomeRoute>() },
                )
            }
        },
    )
    // [END android_compose_navigation3_migrate_fragments_transitions]
}

private object BasicActivityHost {
    // [START android_compose_navigation3_migrate_fragments_main_activity]
    class MainActivity : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            enableEdgeToEdge()
            setContent {
                App()
            }
        }
    }
    // [END android_compose_navigation3_migrate_fragments_main_activity]
}

// [START android_compose_navigation3_migrate_fragments_host_fragment]
class HostFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ) = content {
        App()
    }
}
// [END android_compose_navigation3_migrate_fragments_host_fragment]

private object DeepLinkActivityHost {
    // [START android_compose_navigation3_migrate_fragments_deep_links]
    class MainActivity : ComponentActivity() {
        private val profileMatcher = UriDeepLinkMatcher(
            uriPattern = DeepLinkUri("www.example.com/user/{userName}"),
            serializer = serializer<ProfileRoute>(),
        ).withBackStack { matchResult ->
            listOf(HomeRoute, matchResult.key)
        }

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            enableEdgeToEdge()
            val initialKeys = intent.data?.let {
                profileMatcher.match(DeepLinkRequest(intent))?.backStack
            } ?: listOf(HomeRoute)
            setContent {
                App(initialKeys = initialKeys)
            }
        }
    }

    @Composable
    fun App(initialKeys: List<NavKey> = listOf(HomeRoute)) {
        val backStack = rememberNavBackStack(*initialKeys.toTypedArray())

        NavDisplay(
            backStack = backStack,
            // [START_EXCLUDE]
            onBack = backStack::removeLastOrNull,
            entryProvider = entryProvider {
                entry<HomeRoute> {}
            },
            // [END_EXCLUDE]
        )
    }
    // [END android_compose_navigation3_migrate_fragments_deep_links]
}

@Composable
private fun QuizScreen(onAnswerSelected: (won: Boolean) -> Unit) {
    OutlinedButton(
        onClick = { onAnswerSelected(true) },
        modifier = Modifier.safeDrawingPadding(),
    ) {
        Text(text = "42")
    }
}

@Composable
private fun ResultScreen(
    won: Boolean,
    onPlayAgainClick: () -> Unit,
    onHomeClick: () -> Unit,
) {
    Column(modifier = Modifier.safeDrawingPadding()) {
        Text(text = if (won) "Congratulations!" else "Game Over")
        OutlinedButton(onClick = onPlayAgainClick) {
            Text(text = "Play again")
        }
        TextButton(onClick = onHomeClick) {
            Text(text = "Home")
        }
    }
}

@Composable
private fun ProfileScreen(userName: String) {
    Text(text = userName)
}
