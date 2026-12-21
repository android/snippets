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

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.NavOptions
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatchResult
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.invoke
import androidx.navigation3.runtime.deeplink.withBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer

// Dummy screens for compilation
@Composable private fun ScreenA(title: String) {}
@Composable private fun ScreenB() {}
@Composable private fun ScreenD() {}

private object Snippet4 {
    // [START android_compose_navigation3_route_a_after]
    @Serializable data object RouteA : NavKey
    // [END android_compose_navigation3_route_a_after]
}

private object Snippet7 {
    @Serializable data object RouteA : NavKey

    @Composable
    fun SetupSnippet() {
        // [START android_compose_navigation3_remember_navigation_state]
        val navigationState = rememberNavigationState(
            // [START_EXCLUDE]
            startRoute = RouteA,
            topLevelRoutes = setOf(RouteA)
            /*
            // [END_EXCLUDE]
            startRoute = <Insert your starting route>,
            topLevelRoutes = <Insert your set of top level routes>
            // [START_EXCLUDE]
            */
            // [END_EXCLUDE]
        )

        val navigator = remember { Navigator(navigationState) }
        // [END android_compose_navigation3_remember_navigation_state]
    }
}

private object Snippet9 {
    @Serializable data object RouteA : NavKey

    fun IsSelectedAfterSnippet(navigationState: NavigationState) {
        val key = RouteA
        // [START android_compose_navigation3_is_selected_after]
        val isSelected = key == navigationState.topLevelRoute
        // [END android_compose_navigation3_is_selected_after]
    }
}

private object Snippet10 {
    fun EntryProviderSnippet() {
        // [START android_compose_navigation3_entry_provider]
        val entryProvider = entryProvider<NavKey> {

        }
        // [END android_compose_navigation3_entry_provider]
    }
}

private object Snippet12 {
    // [START android_compose_navigation3_nav_host_after]
    // [START_EXCLUDE]
    /*
    // [END_EXCLUDE]
    import androidx.navigation3.runtime.EntryProviderScope
    import androidx.navigation3.runtime.NavKey
    import androidx.navigation3.runtime.entryProvider
    import androidx.navigation3.scene.DialogSceneStrategy
    // [START_EXCLUDE]
    */
    // [END_EXCLUDE]

    @Serializable data class RouteA(val id: String) : NavKey
    @Serializable data object RouteB : NavKey
    @Serializable data object RouteD : NavKey

    val entryProvider = entryProvider {
        entry<RouteA>{ key -> ScreenA(title = "Screen has ID: ${key.id}") }
        featureBSection()
        entry<RouteD>(metadata = DialogSceneStrategy.dialog()){ ScreenD() }
    }

    fun EntryProviderScope<NavKey>.featureBSection() {
        entry<RouteB> { ScreenB() }
    }
    // [END android_compose_navigation3_nav_host_after]
}

private object Snippet13 {
    @Serializable data object RouteA : NavKey
    val entryProvider = entryProvider<NavKey> { }
    val navigationState = NavigationState(RouteA, mutableStateOf(RouteA), emptyMap())
    val navigator = Navigator(navigationState)

    @Composable
    fun NavDisplaySnippet() {
        // [START android_compose_navigation3_nav_display]
        NavDisplay(
            entries = navigationState.toEntries(entryProvider),
            onBack = { navigator.goBack() },
            sceneStrategies = remember { listOf(DialogSceneStrategy()) }
        )
        // [END android_compose_navigation3_nav_display]
    }
}

private object SnippetLifecycleAfter {
    @Composable
    fun LifecycleSnippet(flow: StateFlow<String>) {
        // [START android_compose_navigation3_lifecycle_after]
        // Inside the destination composable
        val state by flow.collectAsStateWithLifecycle()
        // [END android_compose_navigation3_lifecycle_after]
    }
}

private object SnippetResultAfter {
    @Serializable data object ContactPickerRoute : NavKey
    data class Contact(val name: String = "")
    class ComposeMessageViewModel : ViewModel() {
        val recipient: Contact? = null
        fun onRecipientSelected(contact: Contact) {}
    }

    @Composable private fun ContactPickerScreen(onContactSelected: (Contact) -> Unit) {}
    @Composable private fun ComposeMessageContent(recipient: Contact?) {}

    fun EntryProviderScope<NavKey>.entryProviderResult(navigator: Navigator) {
        // [START android_compose_navigation3_result_after]
        // Sender destination (in entryProvider):
        entry<ContactPickerRoute> {
            val resultBus = LocalResultEventBus.current

            ContactPickerScreen(
                onContactSelected = { contact ->
                    resultBus.sendResult<Contact>(result = contact)
                    navigator.goBack()
                }
            )
        }

        // Receiver destination:
        @Composable
        fun ComposeMessageScreen(viewModel: ComposeMessageViewModel = viewModel()) {
            ResultEffect<Contact> { contact ->
                viewModel.onRecipientSelected(contact)
            }

            ComposeMessageContent(recipient = viewModel.recipient)
        }
        // [END android_compose_navigation3_result_after]
    }
}

private object SnippetDeepLinksAfter {
    @Serializable data class RouteA(val id: String) : NavKey
    @Serializable data object HomeKey : NavKey

    // [START android_compose_navigation3_deeplinks_after_matcher]
    val userMatcher = UriDeepLinkMatcher(
        DeepLinkUri("www.example.com/user/{id}"),
        serializer<RouteA>()
    )
    // [END android_compose_navigation3_deeplinks_after_matcher]

    // [START android_compose_navigation3_deeplinks_after_activity]
    val deepLinkMatchers: List<DeepLinkMatcher<*, *>> = listOf(
        userMatcher,
    )

    class MainActivity : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)

            val request = DeepLinkRequest(intent = intent)
            val matchResult = deepLinkMatchers
                .mapNotNull { it.match(request) }
                .maxOrNull()

            val backStack = when (matchResult) {
                null -> listOf(HomeKey)
                is BackStackMatchResult<*, *> -> {
                    @Suppress("UNCHECKED_CAST")
                    matchResult.backStack as List<NavKey>
                }
                else -> listOf(matchResult.key)
            }

            // Use backStack with NavDisplay
        }
    }
    // [END android_compose_navigation3_deeplinks_after_activity]
}

@Serializable data class TopicRoute(val id: String) : NavKey

// [START android_compose_navigation3_migration_viewmodel_hilt]
@HiltViewModel(assistedFactory = TopicViewModel.Factory::class)
class TopicViewModel @AssistedInject constructor(
    private val savedStateHandle: SavedStateHandle,
    @Assisted val key: TopicRoute,
) : ViewModel() {
    val selectedId: StateFlow<String> = savedStateHandle.getStateFlow("selectedId", key.id)

    @AssistedFactory
    interface Factory {
        fun create(key: TopicRoute): TopicViewModel
    }
}
// [END android_compose_navigation3_migration_viewmodel_hilt]

private object SnippetMigrationRoutesAfter {
    // [START android_compose_navigation3_migration_routes_after]
    @Serializable data object HomeRoute : NavKey
    @Serializable data class TopicRoute(val id: String) : NavKey
    // [END android_compose_navigation3_migration_routes_after]
}

internal object SnippetMigrationCoexistence {
    @Serializable data object UnmigratedRoute
    @Serializable data object SettingsRoute : NavKey

    // [START android_compose_navigation3_migration_coexistence_navigator]
    data class LegacyNavEntryKey(val entryId: String)

    class MigrationNavigator(
        private val navController: NavHostController,
    ) {
        val backStack: SnapshotStateList<Any> = mutableStateListOf()

        fun navigate(route: Any, navOptions: NavOptions? = null) {
            navController.navigate(route = route, navOptions = navOptions)
        }

        fun goBack() {
            navController.popBackStack()
        }

        internal fun syncFromNav2(entries: List<NavBackStackEntry>) {
            val mapped = entries.map { entry -> entry.toMigratedKeyOrLegacy() }
            if (backStack != mapped) {
                backStack.clear()
                backStack.addAll(mapped)
            }
        }
    }

    private fun NavBackStackEntry.toMigratedKeyOrLegacy(): Any = when {
        destination.hasRoute<TopicRoute>() -> toRoute<TopicRoute>()
        else -> LegacyNavEntryKey(id)
    }

    @Composable
    fun rememberMigrationNavigator(navController: NavHostController): MigrationNavigator {
        val navigator = remember(navController) { MigrationNavigator(navController) }
        val composeNavigator = remember(navController) {
            navController.navigatorProvider.getNavigator(ComposeNavigator::class.java)
        }
        val nav2BackStack by composeNavigator.backStack.collectAsStateWithLifecycle()

        LaunchedEffect(nav2BackStack) {
            navigator.syncFromNav2(nav2BackStack)
        }
        return navigator
    }
    // [END android_compose_navigation3_migration_coexistence_navigator]

    @Composable
    fun CoexistenceHost(modifier: Modifier = Modifier) {
        // [START android_compose_navigation3_migration_coexistence_host]
        val navController = rememberNavController()
        val navigator = rememberMigrationNavigator(navController)

        Box(modifier = modifier) {
            NavHost(navController = navController, startDestination = UnmigratedRoute) {
                composable<UnmigratedRoute> { Text("Legacy screen") }
                composable<TopicRoute> {}
                dialog<SettingsRoute> { Text("Settings dialog") }
            }

            if (navigator.backStack.isNotEmpty()) {
                NavDisplay(
                    backStack = navigator.backStack,
                    onBack = navigator::goBack,
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                    entryProvider = entryProvider(
                        fallback = { unknownKey -> NavEntry(unknownKey) {} },
                    ) {
                        entry<TopicRoute> { key -> Text("Topic ${key.id}") }
                    },
                )
            }
        }
        // [END android_compose_navigation3_migration_coexistence_host]
    }
}

private object SnippetMigrationLifecycle {
    @Composable
    fun LifecycleWithDropUnlessResumed(flow: StateFlow<String>, navigator: Navigator) {
        // [START android_compose_navigation3_migration_lifecycle_drop_unless_resumed]
        val state by flow.collectAsStateWithLifecycle()

        Button(onClick = dropUnlessResumed { navigator.navigate(TopicRoute(state)) }) {
            Text("Open")
        }
        // [END android_compose_navigation3_migration_lifecycle_drop_unless_resumed]
    }
}

private object SnippetMigrationViewModelUsage {
    private class SimpleTopicViewModel(val topicId: String) : ViewModel()

    @Composable
    fun HiltUsage(key: TopicRoute) {
        // [START android_compose_navigation3_migration_viewmodel_hilt_usage]
        val viewModel = hiltViewModel<TopicViewModel, TopicViewModel.Factory>(
            creationCallback = { factory -> factory.create(key) },
        )
        // [END android_compose_navigation3_migration_viewmodel_hilt_usage]
        Text(viewModel.selectedId.collectAsStateWithLifecycle().value)
    }

    @Composable
    fun FactoryUsage(key: TopicRoute) {
        // [START android_compose_navigation3_migration_viewmodel_factory]
        val viewModel = viewModel<SimpleTopicViewModel>(
            factory = viewModelFactory {
                initializer { SimpleTopicViewModel(key.id) }
            },
        )
        // [END android_compose_navigation3_migration_viewmodel_factory]
        Text(viewModel.topicId)
    }
}

private object SnippetMigrationScenes {
    @Serializable data object BookmarksRoute : NavKey
    @Serializable data object SettingsRoute : NavKey

    // [START android_compose_navigation3_migration_scenes_transitions]
    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Composable
    fun App(navigationState: NavigationState, navigator: Navigator) {
        val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()

        val entryProvider = entryProvider<NavKey> {
            entry<BookmarksRoute>(
                metadata = ListDetailSceneStrategy.listPane {
                    Text("Select a topic")
                },
            ) {
                Text("Bookmarks")
            }
            entry<TopicRoute>(
                metadata = ListDetailSceneStrategy.detailPane(),
            ) { key ->
                Text("Topic ${key.id}")
            }
            entry<SettingsRoute>(
                metadata = DialogSceneStrategy.dialog() + metadata {
                    put(NavDisplay.TransitionKey) {
                        slideInVertically { it } togetherWith
                            ExitTransition.KeepUntilTransitionsFinished
                    }
                    put(NavDisplay.PopTransitionKey) {
                        EnterTransition.None togetherWith slideOutVertically { it }
                    }
                    put(NavDisplay.PredictivePopTransitionKey) {
                        EnterTransition.None togetherWith slideOutVertically { it }
                    }
                },
            ) {
                Text("Settings")
            }
        }

        NavDisplay(
            entries = navigationState.toEntries(entryProvider),
            sceneStrategies = listOf(listDetailStrategy, remember { DialogSceneStrategy() }),
            onBack = navigator::goBack,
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
        )
    }
    // [END android_compose_navigation3_migration_scenes_transitions]
}

private object SnippetMigrationDeepLinks {
    @Serializable data object HomeRoute : NavKey

    @Composable
    fun App(initialBackStack: List<NavKey> = listOf(HomeRoute)) {
        Text(initialBackStack.size.toString())
    }

    // [START android_compose_navigation3_migration_deep_links]
    class MainActivity : ComponentActivity() {
        private val topicDeepLinkMatcher = UriDeepLinkMatcher(
            uriPattern = DeepLinkUri("www.example.com/topic/{id}"),
            serializer = serializer<TopicRoute>(),
        ).withBackStack { matchResult ->
            listOf(HomeRoute, matchResult.key)
        }

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            val initialBackStack = if (savedInstanceState == null && intent?.data != null) {
                topicDeepLinkMatcher.match(DeepLinkRequest(intent))?.backStack
                    ?: listOf(HomeRoute)
            } else {
                listOf(HomeRoute)
            }
            setContent {
                App(initialBackStack = initialBackStack)
            }
        }
    }
    // [END android_compose_navigation3_migration_deep_links]
}

