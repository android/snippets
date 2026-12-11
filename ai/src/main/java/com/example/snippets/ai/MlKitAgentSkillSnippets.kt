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

package com.example.snippets.ai

import android.content.Context
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionAccessLevel
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import androidx.appfunctions.ExperimentalAppFunctionsApi
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.genai.agent.Agent
import com.google.mlkit.genai.agent.AgentCompactionConfig
import com.google.mlkit.genai.agent.AgentCompactionConfig.Strategy
import com.google.mlkit.genai.agent.AgentEvent
import com.google.mlkit.genai.agent.AgentRunner
import com.google.mlkit.genai.agent.AgentSession
import com.google.mlkit.genai.agent.AgentSessionStore
import com.google.mlkit.genai.agent.AgentTool
import com.google.mlkit.genai.agent.AppFunctionAgentTools
import com.google.mlkit.genai.agent.textTokens
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Content
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private object MinimalAgentRunnerSnippet {
    fun initRunner() {
        // [START android_mlkit_agent_skill_minimal_runner]
        val agent = Agent.builder()
            .setName("OnDeviceAssistant")
            .setInstructions("You are a helpful on-device assistant.")
            .build()

        val runner = AgentRunner(agent)
        // [END android_mlkit_agent_skill_minimal_runner]
    }
}

private sealed interface ChatUiState {
    data object Idle : ChatUiState
    data class Loading(val text: String) : ChatUiState
    data class Success(val text: String) : ChatUiState
    data class Error(val message: String) : ChatUiState
}

private object AgentChatViewModelSnippet {
    // [START android_mlkit_agent_skill_chat_viewmodel]
    class ChatViewModel : ViewModel() {
        private val agent = Agent.builder()
            .setInstructions("You are a helpful on-device assistant.")
            .build()
        private val runner = AgentRunner(agent)
        private val session: AgentSession =
            runner.getOrCreateSession("chat_session")

        private val _uiState = MutableStateFlow<ChatUiState>(ChatUiState.Idle)
        val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

        fun sendMessage(prompt: String) {
            viewModelScope.launch {
                _uiState.value = ChatUiState.Loading("")
                try {
                    // Content.builder() required; runAsync takes Content
                    val content = Content.builder().text(prompt).build()
                    var fullResponse = ""
                    session.runAsync(content)
                        // Extension function requiring textTokens import
                        .textTokens()
                        .collect { token ->
                            fullResponse += token
                            _uiState.value = ChatUiState.Loading(fullResponse)
                        }
                    _uiState.value = ChatUiState.Success(fullResponse)
                } catch (e: GenAiException) {
                    // Catch GenAiException to prevent app crashes on AI errors
                    val err = e.localizedMessage ?: "AI error (${e.errorCode})"
                    _uiState.value = ChatUiState.Error(err)
                }
            }
        }

        override fun onCleared() {
            super.onCleared()
            // Evict conversation session from RAM when ViewModel is destroyed
            session.close()
        }
    }
    // [END android_mlkit_agent_skill_chat_viewmodel]
}

private object AgentEventsSnippet {
    data class EventUiState(
        val activeToolStatus: String = "",
        val responseText: String = "",
    )

    private val _uiState = MutableStateFlow(EventUiState())

    suspend fun collectEvents(session: AgentSession, content: Content) {
        // [START android_mlkit_agent_skill_agent_events]
        session.runAsync(content).collect { event ->
            when (event) {
                is AgentEvent.FunctionCall -> {
                    _uiState.update {
                        it.copy(activeToolStatus = "Tool started: ${event.name}")
                    }
                }
                is AgentEvent.FunctionResponse -> {
                    _uiState.update {
                        it.copy(activeToolStatus = "Tool completed: ${event.name}")
                    }
                }
                is AgentEvent.TextMessage -> {
                    _uiState.update {
                        it.copy(responseText = it.responseText + event.text)
                    }
                }
                else -> {} // Required: AgentEvent is non-exhaustive for forward compat
            }
        }
        // [END android_mlkit_agent_skill_agent_events]
    }
}

// [START android_mlkit_agent_skill_calendar_tools]
/**
 * Scheduled calendar events for a specific date.
 *
 * @property date Date string in YYYY-MM-DD format
 * @property events List of scheduled event descriptions
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class CalendarEvents(val date: String, val events: List<String>)

@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "CalendarAppFunctionService",
    appFunctionXmlFileName = "calendar_app_functions",
)
abstract class CalendarTools : AppFunctionService() {
    /**
     * Fetches scheduled calendar appointments for a specific date in
     * YYYY-MM-DD format.
     *
     * @param date Date string in YYYY-MM-DD format
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    fun fetchCalendar(
        date: String
    ): CalendarEvents {
        return CalendarEvents(
            date = date,
            events = listOf(
                "Team Standup at 10:00 AM",
                "Product Review at 2:00 PM"
            )
        )
    }
}
// [END android_mlkit_agent_skill_calendar_tools]

private object DeclarativeToolsSkillSnippet {
    fun setupDeclarative() {
        // [START android_mlkit_agent_skill_declarative_tools]
        val agent = Agent.builder()
            .setName("CalendarAssistant")
            .setInstructions("You assist with calendar queries.")
            // Automatically discovers AppFunctions in your app package
            .enableAppFunctions(true)
            // Optional: scope to specific function IDs or method names
            .addAppFunctionIds("fetchCalendar")
            .build()

        val runner = AgentRunner(agent)
        // [END android_mlkit_agent_skill_declarative_tools]
    }
}

private object DiscoverHitlSkillSnippet {
    suspend fun setupDiscoverHitl() {
        // [START android_mlkit_agent_skill_discover_hitl]
        // Discover tools (optionally scoped to function IDs)
        val discoveredTools = AppFunctionAgentTools.discover(
            enabledAppFunctionIds = listOf("fetchCalendar")
        )

        // Optional: Wrap sensitive tools using AgentTool(delegate) decorator
        class HitlConfirmationTool(
            delegate: AgentTool,
            private val onConfirm: suspend (
                toolName: String,
                args: Map<String, Any>
            ) -> Boolean
        ) : AgentTool(delegate) {
            override suspend fun execute(args: Map<String, Any>): Map<String, Any?> {
                if (!onConfirm(name, args)) {
                    return mapOf("status" to "CANCELLED_BY_USER")
                }
                return checkNotNull(delegate).execute(args)
            }
        }

        val agent = Agent.builder()
            .setName("CalendarAssistant")
            .setInstructions("You assist with calendar queries.")
            .addTools(discoveredTools)
            .build()

        val runner = AgentRunner(agent)
        // [END android_mlkit_agent_skill_discover_hitl]
    }
}

// [START android_mlkit_agent_skill_single_turn]
// Executes a single-turn query ephemerally without session persistence:
fun askQuickQuestion(runner: AgentRunner, question: String): Flow<String> {
    val content = Content.builder().text(question).build()
    return runner.runSingleTurnAsync(content).textTokens()
}
// [END android_mlkit_agent_skill_single_turn]

private object SessionSavedStateSnippet {
    // [START android_mlkit_agent_session_saved_state_viewmodel]
    class ChatViewModel(
        private val runner: AgentRunner,
        savedStateHandle: SavedStateHandle
    ) : ViewModel() {
        private val KEY_SESSION = "session_id"
        val sessionId: String =
            savedStateHandle[KEY_SESSION] ?: UUID.randomUUID().toString().also {
                savedStateHandle[KEY_SESSION] = it
            }
        val session: AgentSession = runner.getOrCreateSession(sessionId)

        fun sendMessage(prompt: String): Flow<AgentEvent> {
            val content = Content.builder().text(prompt).build()
            return session.runAsync(content)
        }

        override fun onCleared() {
            super.onCleared()
            // Evict specific session when user exits chat
            session.close() // or runner.deleteSession(sessionId)
        }
    }
    // [END android_mlkit_agent_session_saved_state_viewmodel]
}

private suspend fun ephemeralCollectSnippet(
    runner: AgentRunner,
    showSummary: (String) -> Unit,
) {
    // [START android_mlkit_agent_session_ephemeral_collect]
    val content = Content.builder().text("Summarize this document: ...").build()
    runner.runSingleTurnAsync(content)
        .textTokens()
        .collect { token ->
            showSummary(token)
        }
    // [END android_mlkit_agent_session_ephemeral_collect]
}

private fun fileSessionStoreSnippet(context: Context) {
    // [START android_mlkit_agent_session_file_store]
    class FileSessionStore(
        private val dir: File,
    ) : AgentSessionStore {
        private fun sessionFile(sessionId: String): File {
            require(sessionId.matches(Regex("[A-Za-z0-9_-]+"))) {
                "Invalid sessionId: $sessionId"
            }
            return File(dir, "$sessionId.json")
        }

        override suspend fun read(sessionId: String): String? {
            val file = sessionFile(sessionId)
            return if (file.exists()) file.readText() else null
        }

        override suspend fun write(sessionId: String, serializedSession: String) {
            dir.mkdirs()
            val target = sessionFile(sessionId)
            val tempFile = File.createTempFile(target.name, ".tmp", dir)
            try {
                tempFile.writeText(serializedSession)
                Files.move(
                    tempFile.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } finally {
                tempFile.delete()
            }
        }

        override suspend fun delete(sessionId: String) {
            sessionFile(sessionId).delete()
        }

        override suspend fun clear() {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.name.endsWith(".json")) file.delete()
            }
        }
    }

    val agent = Agent.builder()
        .setInstructions("You are a helpful on-device assistant.")
        .setSessionStore(FileSessionStore(File(context.filesDir, "agent_sessions")))
        .build()
    // [END android_mlkit_agent_session_file_store]
}

private fun compactionConfigSnippet() {
    // [START android_mlkit_agent_session_compaction]
    val compactionConfig = AgentCompactionConfig.withTurnInterval(
        compactionInterval = 4,
        overlapSize = 1,
        strategy = Strategy.SLIDING_WINDOW,
    )

    val agent = Agent.builder()
        .setInstructions("You are a helpful on-device assistant.")
        .setCompactionConfig(compactionConfig)
        .build()
    // [END android_mlkit_agent_session_compaction]
}

private fun declarativeToolsRefSnippet() {
    // [START android_mlkit_agent_tools_declarative]
    // 1. Configure the Agent with AppFunctions enabled
    val agent = Agent.builder()
        .setName("CalendarAssistant")
        .setInstructions("You assist with calendar queries.")
        // Automatically discovers AppFunctions in your app package
        .enableAppFunctions(true)
        // Optional: scope to specific function IDs or method names
        .addAppFunctionIds("fetchCalendar")
        .build()

    // 2. Initialize the Runner
    val runner = AgentRunner(agent)
    // [END android_mlkit_agent_tools_declarative]
}

private suspend fun programmaticDiscoverRefSnippet() {
    // [START android_mlkit_agent_tools_programmatic_discover]
    // Suspending discovery scoped to calling app package on Dispatchers.IO:
    // Overloads:
    // - AppFunctionAgentTools.discover() (uses applicationContext)
    // - AppFunctionAgentTools.discover(context)
    // - AppFunctionAgentTools.discover(enabledAppFunctionIds)
    // - AppFunctionAgentTools.discover(context, enabledAppFunctionIds)
    val discoveredTools: List<AgentTool> = AppFunctionAgentTools.discover(
        enabledAppFunctionIds = listOf("fetchCalendar")
    )

    val agent = Agent.builder()
        .setName("CalendarAssistant")
        .setInstructions("You assist with calendar queries.")
        .addTools(discoveredTools)
        .build()

    val runner = AgentRunner(agent)
    // [END android_mlkit_agent_tools_programmatic_discover]
}

// [START android_mlkit_agent_tools_access_level_self]
@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "SecureAccountAppFunctionService",
    appFunctionXmlFileName = "secure_account_app_functions",
)
abstract class SecureAccountTools : AppFunctionService() {

    /**
     * Updates an internal account preference. Restricted strictly to this app's
     * agent.
     */
    @OptIn(ExperimentalAppFunctionsApi::class)
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    @AppFunctionAccessLevel(
        level = AppFunctionMetadata.ACCESS_LEVEL_SELF,
        isCompatEnforcementEnabled = true,
    )
    fun updatePreference(
        key: String,
        value: String
    ): Boolean {
        // Only your app's in-process agent invokes this function
        return true
    }
}
// [END android_mlkit_agent_tools_access_level_self]

// [START android_mlkit_agent_tools_hitl_wrapper]
/**
 * Decorator tool that intercepts execution to prompt for user confirmation.
 */
class HitlConfirmationTool(
    delegate: AgentTool,
    private val onConfirm: suspend (
        toolName: String,
        args: Map<String, Any>
    ) -> Boolean
) : AgentTool(delegate) {

    override suspend fun execute(args: Map<String, Any>): Map<String, Any?> {
        // 1. Request user confirmation before invoking the sensitive tool
        val confirmed = onConfirm(name, args)
        if (!confirmed) {
            return mapOf(
                "status" to "CANCELLED_BY_USER",
                "message" to "The user declined to confirm this action."
            )
        }

        // 2. Delegate to the underlying tool execution
        return checkNotNull(delegate).execute(args)
    }
}
// [END android_mlkit_agent_tools_hitl_wrapper]

private suspend fun wrapHitlToolsSnippet(
    context: Context,
    showUserConfirmationDialog: suspend (String, Map<String, Any>) -> Boolean,
) {
    // [START android_mlkit_agent_tools_hitl_wrapping]
    val allTools = AppFunctionAgentTools.discover(context)

    val configuredTools = allTools.map { tool ->
        if (tool.name == "deleteCalendarEvent" || tool.name == "sendInvites") {
            HitlConfirmationTool(tool) { name, args ->
                showUserConfirmationDialog(name, args)
            }
        } else {
            tool
        }
    }

    val agent = Agent.builder()
        .setName("SafeAssistant")
        .addTools(configuredTools)
        .build()

    val runner = AgentRunner(agent)
    // [END android_mlkit_agent_tools_hitl_wrapping]
}

private suspend fun agentEventLoopSnippet(
    session: AgentSession,
    content: Content,
    appendText: (String) -> Unit,
    showToolProgress: (String) -> Unit,
) {
    // [START android_mlkit_agent_tools_event_loop]
    session.runAsync(content).collect { event ->
        when (event) {
            is AgentEvent.TextMessage -> appendText(event.text)
            is AgentEvent.FunctionCall ->
                showToolProgress("Running ${event.name}...")
            is AgentEvent.FunctionResponse ->
                showToolProgress("Completed ${event.name}")
            else -> {} // Required: AgentEvent is non-exhaustive for forward compat
        }
    }
    // [END android_mlkit_agent_tools_event_loop]
}
