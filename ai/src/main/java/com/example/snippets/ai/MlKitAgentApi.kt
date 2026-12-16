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

import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.genai.agent.Agent
import com.google.mlkit.genai.agent.AgentEvent
import com.google.mlkit.genai.agent.AgentRunner
import com.google.mlkit.genai.agent.AgentSession
import com.google.mlkit.genai.agent.textTokens
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun quickstartInitializeAgent() {
    // [START android_mlkit_agent_api_quickstart]
    // Configure the agent with system instructions
    val agent = Agent.builder()
        .setInstructions("You are a helpful on-device assistant.")
        .build()

    // Create the runner to execute prompts
    val runner = AgentRunner(agent)
    // [END android_mlkit_agent_api_quickstart]
}

// [START android_mlkit_agent_api_define_tools]
/**
 * Details and delivery status for an in-app order.
 *
 * @property orderId The alphanumeric order identifier.
 * @property status The current delivery status.
 * @property eta The estimated delivery time.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class OrderDetails(
    val orderId: String,
    val status: String,
    val eta: String,
)

@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "OrderAppFunctionService",
    appFunctionXmlFileName = "order_app_functions",
)
abstract class OrderTools : AppFunctionService() {

    /**
     * Fetches details and delivery status for an in-app order.
     *
     * @param orderId The alphanumeric order identifier
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun fetchOrderDetails(
        orderId: String
    ): OrderDetails = withContext(Dispatchers.IO) {
        // Query local database or call your backend API
        OrderDetails(
            orderId = orderId,
            status = "Out for delivery",
            eta = "2:30 PM",
        )
    }
}
// [END android_mlkit_agent_api_define_tools]

private fun configureAgent() {
    // [START android_mlkit_agent_api_configure_agent]
    // Configure the agent with system instructions and enable AppFunctions
    val agent = Agent.builder()
        .setName("OrderAssistant")
        .setInstructions(
            "You are a helpful assistant for looking up store orders. " +
                "Use available tools to fetch order information."
        )
        .enableAppFunctions(true) // Automatically discovers all registered AppFunctions in your app
        .build()

    // Initialize the runner
    val runner = AgentRunner(agent)
    // [END android_mlkit_agent_api_configure_agent]
}

private object MlKitAgentApiChatSnippet {
    // [START android_mlkit_agent_api_chat_viewmodel]
    data class AgentUiState(
        val messages: List<String> = emptyList(),
        val currentResponse: String = "",
        val activeToolStatus: String? = null,
        val isLoading: Boolean = false,
        val errorMessage: String? = null
    )

    class ChatViewModel(
        private val runner: AgentRunner,
        private val sessionId: String = "chat_session"
    ) : ViewModel() {

        // Scoped session preserves conversation history across configuration changes (screen rotations)
        private val session: AgentSession = runner.getOrCreateSession(sessionId)

        private val _uiState = MutableStateFlow(AgentUiState())
        val uiState: StateFlow<AgentUiState> = _uiState.asStateFlow()

        fun sendMessage(userText: String) {
            _uiState.update {
                it.copy(
                    messages = it.messages + userText,
                    currentResponse = "",
                    activeToolStatus = null,
                    isLoading = true,
                    errorMessage = null
                )
            }

            viewModelScope.launch {
                val content = Content.builder().text(userText).build()
                session.runAsync(content)
                    .catch { e ->
                        val message = when {
                            e is GenAiException && e.errorCode == GenAiException.ErrorCode.MAX_TURNS_EXCEEDED ->
                                "Agent exceeded the maximum reasoning turns allowed."
                            e is GenAiException && e.errorCode == GenAiException.ErrorCode.NOT_AVAILABLE ->
                                "On-device AI is currently unavailable."
                            e is GenAiException && e.errorCode == GenAiException.ErrorCode.BUSY ->
                                "On-device AI is busy. Please try again."
                            else -> e.localizedMessage ?: "Agent error"
                        }
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                activeToolStatus = null,
                                errorMessage = message
                            )
                        }
                    }
                    .collect { event ->
                        when (event) {
                            is AgentEvent.TextMessage -> {
                                _uiState.update {
                                    it.copy(
                                        currentResponse = if (event.isPartial) {
                                            it.currentResponse + event.text
                                        } else {
                                            event.text.ifEmpty { it.currentResponse }
                                        },
                                        activeToolStatus = null
                                    )
                                }
                            }
                            is AgentEvent.FunctionCall -> {
                                _uiState.update {
                                    it.copy(activeToolStatus = "Executing ${event.name}...")
                                }
                            }
                            is AgentEvent.FunctionResponse -> {
                                _uiState.update {
                                    it.copy(activeToolStatus = "Received data from ${event.name}")
                                }
                            }
                            else -> {}
                        }
                    }

                // Finalize message once stream completes
                _uiState.update {
                    it.copy(
                        messages = it.messages + it.currentResponse,
                        currentResponse = "",
                        activeToolStatus = null,
                        isLoading = false
                    )
                }
            }
        }

        override fun onCleared() {
            super.onCleared()
            // Cleanly evicts conversation memory from RAM when ViewModel is destroyed
            session.close()
        }
    }
    // [END android_mlkit_agent_api_chat_viewmodel]
}

private suspend fun streamTextTokens(session: AgentSession) {
    // [START android_mlkit_agent_api_stream_text_tokens]
    val content = Content.builder().text("What is my order status?").build()
    session.runAsync(content)
        .textTokens()
        .collect { token ->
            print(token)
        }
    // [END android_mlkit_agent_api_stream_text_tokens]
}

private suspend fun runSingleTurn(runner: AgentRunner) {
    // [START android_mlkit_agent_api_single_turn]
    // Ephemeral single-turn: cleans up session state from RAM automatically upon completion
    val content = Content.builder()
        .text("Summarize the order history for customer #1042: ...")
        .build()

    runner.runSingleTurnAsync(content)
        .textTokens()
        .collect { token ->
            displaySummary(token)
        }
    // [END android_mlkit_agent_api_single_turn]
}

private suspend fun handleAgentErrors(session: AgentSession, content: Content) {
    // [START android_mlkit_agent_api_error_handling]
    session.runAsync(content)
        .catch { e ->
            if (e is GenAiException) {
                when (e.errorCode) {
                    GenAiException.ErrorCode.MAX_TURNS_EXCEEDED -> {
                        // Turn limit exceeded
                    }
                    GenAiException.ErrorCode.NOT_AVAILABLE -> {
                        // Gemini Nano or AICore unavailable
                    }
                    GenAiException.ErrorCode.BUSY -> {
                        // System busy or rate limit reached
                    }
                    else -> {
                        // Other GenAiException errors
                    }
                }
            }
        }
        .collect { event ->
            // Process response events
        }
    // [END android_mlkit_agent_api_error_handling]
}

private fun displaySummary(token: String) {}
