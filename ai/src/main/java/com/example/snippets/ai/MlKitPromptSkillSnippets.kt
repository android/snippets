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

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.ExperimentalGenAiApi
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.AppFunctionTools
import com.google.mlkit.genai.prompt.Content
import com.google.mlkit.genai.prompt.Feature
import com.google.mlkit.genai.prompt.FunctionCallPart
import com.google.mlkit.genai.prompt.FunctionResponsePart
import com.google.mlkit.genai.prompt.GenerateContentRequest
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.PromptPrefix
import com.google.mlkit.genai.prompt.SystemInstruction
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.content
import com.google.mlkit.genai.prompt.createCachedContextRequest
import com.google.mlkit.genai.prompt.generateContentRequest
import com.google.mlkit.genai.prompt.generateTypedContentRequest
import com.google.mlkit.genai.schema.annotations.Generable
import com.google.mlkit.genai.schema.annotations.Guide
import com.google.mlkit.genai.schema.tools.FunctionDeclaration
import com.google.mlkit.genai.schema.tools.FunctionSchema
import com.google.mlkit.genai.schema.tools.FunctionType

private const val PROMPT_TAG = "MlKitPromptSkillSnippets"
private var promptModelDownloaded = false

@OptIn(ExperimentalGenAiApi::class)
private suspend fun promptFunctionCallingCheck(generativeModel: GenerativeModel) {
    // [START android_mlkit_prompt_function_calling_check]
    val supportsTools =
        generativeModel.getAvailableFeatures().contains(Feature.FUNCTION_CALLING)
    // [END android_mlkit_prompt_function_calling_check]
}

@OptIn(ExperimentalGenAiApi::class)
private suspend fun promptFunctionCallingAppFunctions(
    generativeModel: GenerativeModel,
    prompt: String,
) {
    // [START android_mlkit_prompt_function_calling_appfunctions]
    val appFunctions = AppFunctionTools.getClient()
    val appFunctionTools = appFunctions.getAppFunctions()

    val history = mutableListOf(
        content(Content.Role.USER) { addPart(TextPart(prompt)) }
    )
    val request = GenerateContentRequest.Builder(history)
        .setTools(appFunctionTools)
        .build()
    val response = generativeModel.generateContent(request)

    val candidate = response.candidates.firstOrNull()
    if (candidate?.functionCalls?.isNotEmpty() == true) {
        val responseParts = mutableListOf<FunctionResponsePart>()
        for (call in candidate.functionCalls) {
            if (appFunctions.isAppFunction(call.name)) {
                responseParts.add(appFunctions.executeAppFunction(call))
            }
        }

        history.add(
            content(Content.Role.MODEL) {
                for (call in candidate.functionCalls) {
                    addPart(FunctionCallPart(call))
                }
            }
        )
        history.add(
            content(Content.Role.USER) {
                for (part in responseParts) {
                    addPart(part)
                }
            }
        )
        val finalResponse = generativeModel.generateContent(
            GenerateContentRequest.Builder(history).build()
        )
    }
    // [END android_mlkit_prompt_function_calling_appfunctions]
}

private object PromptProgrammaticToolSnippet {
    // [START android_mlkit_prompt_function_calling_programmatic]
    val turnOnLightTool = FunctionDeclaration(
        name = "turnOnLight",
        description = "Turn on the lights in a room and set brightness",
        parameters = FunctionSchema(
            type = FunctionType.OBJECT,
            properties = mapOf(
                "room" to FunctionSchema(
                    type = FunctionType.STRING,
                    description = "The room name",
                )
            ),
            required = listOf("room"),
        ),
    )
    // [END android_mlkit_prompt_function_calling_programmatic]
}

@OptIn(ExperimentalGenAiApi::class)
private suspend fun promptPrefixCachingSnippets(generativeModel: GenerativeModel) {
    run {
        // [START android_mlkit_prompt_prefix_caching_implicit]
        val promptPrefix = "Reverse the given sentence: "
        val dynamicSuffix = "Hello World"

        val result = generativeModel.generateContent(
            generateContentRequest(TextPart(dynamicSuffix)) {
                this.promptPrefix = PromptPrefix(promptPrefix)
            }
        )
        // [END android_mlkit_prompt_prefix_caching_implicit]
    }

    run {
        // [START android_mlkit_prompt_prefix_caching_explicit]
        val cacheName = "my_cache"
        val promptPrefix = "Reverse the given sentence: "
        val dynamicSuffix = "Hello World"

        // Create a cache
        val cacheRequest = createCachedContextRequest(cacheName, PromptPrefix(promptPrefix))
        val cache = generativeModel.caches.create(cacheRequest)

        // Run inference with the cache
        val response = generativeModel.generateContent(
            generateContentRequest(TextPart(dynamicSuffix)) {
                cachedContextName = cache.name
            }
        )
        // [END android_mlkit_prompt_prefix_caching_explicit]
    }

    run {
        // [START android_mlkit_prompt_prefix_caching_manage]
        val cacheName = "my_cache"

        // Query pre-created caches
        for (cache in generativeModel.caches.list()) {
            // Do something with cache
        }

        // Get specific cache
        val cache = generativeModel.caches.get(cacheName)

        // Delete a pre-created cache
        generativeModel.caches.delete(cacheName)
        // [END android_mlkit_prompt_prefix_caching_manage]
    }
}

@OptIn(ExperimentalGenAiApi::class)
private suspend fun promptStructuredOutputCheck(generativeModel: GenerativeModel) {
    // [START android_mlkit_prompt_structured_output_check]
    val isSupported: Boolean =
        generativeModel.getAvailableFeatures().contains(Feature.STRUCTURED_OUTPUT)
    // [END android_mlkit_prompt_structured_output_check]
}

// [START android_mlkit_prompt_structured_output_plant_models]
@Generable
data class PlantList(
    @Guide(description = "The list of plants found", minItems = 1, maxItems = 5)
    val plants: List<Plant>
)

@Generable("Information about a plant species")
data class Plant(
    @Guide(description = "The common name of the plant")
    val commonName: String,

    @Guide(description = "The full latin scientific name of the plant")
    val scientificName: String,

    @Guide(
        description = "The maximum height of the plant in centimeters.",
        minimum = 1.0,
        maximum = 10000.0
    )
    val maxHeightCm: Int,

    @Guide(description = "Whether the plant is poisonous or not")
    val isPoisonous: Boolean?,

    @Guide(
        description = "The primary continent where this plant is native to",
        enumValues = ["Africa", "Antarctica", "Asia", "Australia", "Europe", "North America", "South America"]
    )
    val nativeContinent: String
)
// [END android_mlkit_prompt_structured_output_plant_models]

@OptIn(ExperimentalGenAiApi::class)
private suspend fun promptStructuredOutputGenerate() {
    // [START android_mlkit_prompt_structured_output_generate]
    // 1. Initialize your GenerativeModel as usual
    val generativeModel = Generation.getClient()

    // 2. Prepare the prompt text
    val promptText = "List some common plants found in California."
    val baseRequest = GenerateContentRequest.Builder(TextPart(promptText)).build()

    // 3. Create the typed request, specifying the target class (e.g., PlantList)
    val typedRequest = generateTypedContentRequest(
        generateContentRequest = baseRequest,
        outputClass = PlantList::class
    )

    // 4. Run the inference
    try {
        val typedResponse = generativeModel.generateContent(typedRequest)

        // 5. Access the parsed object
        // The response candidates contain the parsed object of type T (PlantList in this case)
        val plantList: PlantList? = typedResponse.candidates.firstOrNull()?.response

        if (plantList != null) {
            // Process the structured data
            for (plant in plantList.plants) {
                Log.d("StructuredOutput", "Found plant: ${plant.commonName} (${plant.scientificName})")
            }
        } else {
            Log.e("StructuredOutput", "Failed to parse response into the desired structure.")

            // Inspect finish reason for details
            val finishReason = typedResponse.candidates.firstOrNull()?.finishReason
            Log.d("StructuredOutput", "Finish reason: $finishReason")
        }
    } catch (e: GenAiException) {
        // Handle API errors
        when (e.errorCode) {
            GenAiException.ErrorCode.STRUCTURED_OUTPUT_REQUEST_ERROR -> {
                Log.e("StructuredOutput", "The class structure or request schema is invalid.")
            }
            GenAiException.ErrorCode.STRUCTURED_OUTPUT_RESPONSE_ERROR -> {
                Log.e("StructuredOutput", "The model output could not be parsed or violated schema constraints.")
            }
            GenAiException.ErrorCode.STRUCTURED_OUTPUT_MAX_TOKENS_ERROR -> {
                Log.e("StructuredOutput", "Generation reached the maximum output token limit before completing the JSON object.")
            }
            else -> {
                Log.e("StructuredOutput", "API error: ${e.message}")
            }
        }
    }
    // [END android_mlkit_prompt_structured_output_generate]
}

private suspend fun promptSystemInstructionsSnippets(generativeModel: GenerativeModel) {
    run {
        // [START android_mlkit_prompt_system_instructions_basic]
        // 1. Define the system instruction
        val systemInstruction =
            SystemInstruction("You are a concise assistant. Answer in 2 sentences or less.")

        // 2. Create the request
        val request = generateContentRequest(TextPart("How does photosynthesis work?")) {
            this.systemInstruction = systemInstruction
        }

        // 3. Run inference
        try {
            val response = generativeModel.generateContent(request)
            println(response.candidates.firstOrNull()?.text)
        } catch (e: GenAiException) {
            // Handle SDK-specific exceptions
        }
        // [END android_mlkit_prompt_system_instructions_basic]
    }

    run {
        // [START android_mlkit_prompt_system_instructions_dsl]
        val request = generateContentRequest(
            SystemInstruction("You are a pirate. Speak like one."),
            TextPart("What is the weather like today?")
        ) {
            // Optional configurations like temperature
            temperature = 0.7f
        }
        // [END android_mlkit_prompt_system_instructions_dsl]
    }
}

private object PromptGetStartedSnippets {
    private val TAG = PROMPT_TAG
    private var modelDownloaded
        get() = promptModelDownloaded
        set(value) {
            promptModelDownloaded = value
        }

    suspend fun getStartedFlow(bitmap: Bitmap, textPrompt: String) {
        // [START android_mlkit_prompt_get_started_create]
        // Get a GenerativeModel instance
        val generativeModel = Generation.getClient()
        // [END android_mlkit_prompt_get_started_create]

        run {
            // [START android_mlkit_prompt_get_started_check_download]
            val status = generativeModel.checkStatus()
            when (status) {
                FeatureStatus.UNAVAILABLE -> {
                    // Gemini Nano not supported on this device or device hasn't fetched the latest configuration to support it
                }

                FeatureStatus.DOWNLOADABLE -> {
                    // Gemini Nano can be downloaded on this device, but is not currently downloaded
                    generativeModel.download().collect { status ->
                        when (status) {
                            is DownloadStatus.DownloadStarted ->
                                Log.d(TAG, "starting download for Gemini Nano")

                            is DownloadStatus.DownloadProgress ->
                                Log.d(TAG, "Nano ${status.totalBytesDownloaded} bytes downloaded")

                            DownloadStatus.DownloadCompleted -> {
                                Log.d(TAG, "Gemini Nano download complete")
                                modelDownloaded = true
                            }

                            is DownloadStatus.DownloadFailed -> {
                                Log.e(TAG, "Nano download failed ${status.e.message}")
                            }
                        }
                    }
                }

                FeatureStatus.DOWNLOADING -> {
                    // Gemini Nano currently being downloaded
                }

                FeatureStatus.AVAILABLE -> {
                    // Gemini Nano currently downloaded and available to use on this device
                }
            }
            // [END android_mlkit_prompt_get_started_check_download]
        }

        run {
            // [START android_mlkit_prompt_get_started_text_only]
            val response = generativeModel.generateContent("Write a 3 sentence story about a magical dog.")
            // [END android_mlkit_prompt_get_started_text_only]
        }

        run {
            // [START android_mlkit_prompt_get_started_text_params]
            val response = generativeModel.generateContent(
                generateContentRequest(
                    TextPart("Write a 3 sentence story about a magical dog."),
                ) {
                    // Optional parameters
                    temperature = 0.2f
                    topK = 10
                    candidateCount = 3
                },
            )
            // [END android_mlkit_prompt_get_started_text_params]
        }

        run {
            // [START android_mlkit_prompt_get_started_multimodal]
            val response = generativeModel.generateContent(
                generateContentRequest(ImagePart(bitmap), TextPart(textPrompt)) {
                    // optional parameters
                },
            )
            // [END android_mlkit_prompt_get_started_multimodal]
        }

        run {
            // [START android_mlkit_prompt_get_started_non_streaming]
            // Call the AI model to generate content and store the complete
            // in a new variable named 'response' once it's finished
            val response = generativeModel.generateContent("Write a 3 sentence story about a magical dog")
            // [END android_mlkit_prompt_get_started_non_streaming]
        }

        run {
            // [START android_mlkit_prompt_get_started_streaming]
            // Streaming inference
            var fullResponse = ""
            generativeModel.generateContentStream("Write a 3 sentence story about a magical dog").collect { chunk ->
                val newChunkReceived = chunk.candidates[0].text
                print(newChunkReceived)
                fullResponse += newChunkReceived
            }
            // [END android_mlkit_prompt_get_started_streaming]
        }
    }
}
