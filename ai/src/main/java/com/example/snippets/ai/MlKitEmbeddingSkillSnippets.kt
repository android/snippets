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
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.embedding.Content
import com.google.mlkit.genai.embedding.EmbeddingGeneration
import com.google.mlkit.genai.embedding.EmbeddingModel
import com.google.mlkit.genai.embedding.EmbeddingRequest
import com.google.mlkit.genai.embedding.EmbeddingResult
import com.google.mlkit.genai.embedding.ImagePart
import com.google.mlkit.genai.embedding.TaskConfig
import com.google.mlkit.genai.embedding.TextPart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext

// [START android_mlkit_embedding_skill_lifecycle]
private val PREFERRED_SIGNATURES = listOf("embedding_gemma_v2", "embedding_gemma_v1")

suspend fun acquireReadyEmbeddingModel(): EmbeddingModel? {
    val models = EmbeddingGeneration.getEmbeddingModels()
    val selected = PREFERRED_SIGNATURES.firstNotNullOfOrNull { target ->
        models.firstOrNull { target in it.getModelSignature() }
    } ?: models.firstOrNull()

    // Close unused EmbeddingModel handles immediately to avoid leaking bindings.
    models.filter { it !== selected }.forEach { it.close() }
    if (selected == null) return null

    return try {
        when (selected.checkStatus()) {
            FeatureStatus.UNAVAILABLE -> {
                selected.close()
                null
            }
            FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> {
                selected.download().collect()
                selected.warmup()
                selected
            }
            FeatureStatus.AVAILABLE -> {
                selected.warmup()
                selected
            }
            else -> {
                selected.close()
                null
            }
        }
    } catch (t: Throwable) {
        selected.close()
        throw t
    }
}
// [END android_mlkit_embedding_skill_lifecycle]

// [START android_mlkit_embedding_skill_mrl]
suspend fun embedWithMrl(
    model: EmbeddingModel,
    text: String,
    title: String?,
    targetDimension: Int = 256,
): Pair<FloatArray, Int> {
    val metadata = model.getMetadata()
    val supported = metadata?.supportedOutputDimensions.orEmpty()
    val requestedDimension = targetDimension.takeIf { supported.size > 1 && it in supported }
    val request = EmbeddingRequest.Builder(Content(listOf(TextPart(text))))
        .setTaskConfig(TaskConfig.RetrievalDocument(title))
        .setOutputDimension(requestedDimension)
        .build()
    val result = model.generateEmbedding(request)
    val actualDimension = requestedDimension ?: result.embedding.vector.size
    return result.embedding.vector to actualDimension
}
// [END android_mlkit_embedding_skill_mrl]

// [START android_mlkit_embedding_skill_backoff_multimodal]
fun truncateSurrogateSafe(text: String, maxChars: Int): String {
    if (text.length <= maxChars) return text
    var end = maxChars.coerceAtLeast(0)
    if (end > 0 && Character.isHighSurrogate(text[end - 1])) {
        end -= 1
    }
    return text.substring(0, end).trimEnd()
}

suspend fun embedWithBackoff(
    model: EmbeddingModel,
    rawText: String,
    taskConfig: TaskConfig,
    imagePart: ImagePart? = null,
    outputDimension: Int? = null,
    maxRetries: Int = 4,
): EmbeddingResult {
    val rawLimit = model.getTokenLimit()
    val hasNoLimit = rawLimit == Int.MAX_VALUE
    val limit = rawLimit.takeIf { it > 0 && !hasNoLimit } ?: 256
    var candidate = if (hasNoLimit) {
        rawText.trim()
    } else {
        val textBudget = if (imagePart != null) (limit - 140).coerceAtLeast(16) else limit
        truncateSurrogateSafe(rawText.trim(), textBudget * 4)
    }

    fun buildRequest(text: String): EmbeddingRequest {
        val parts = listOfNotNull(imagePart, text.takeIf { it.isNotEmpty() }?.let { TextPart(it) })
        return EmbeddingRequest.Builder(Content(parts))
            .setTaskConfig(taskConfig)
            .setOutputDimension(outputDimension)
            .build()
    }

    var budgetConfirmed = false
    if (!hasNoLimit) {
        while (candidate.length > 32) {
            val fits = try {
                model.countTokens(buildRequest(candidate)).totalTokens <= limit
            } catch (e: GenAiException) {
                if (e.errorCode == GenAiException.ErrorCode.NOT_SUPPORTED) break
                throw e
            }
            if (fits) {
                budgetConfirmed = true
                break
            }
            candidate = truncateSurrogateSafe(candidate, (candidate.length * 3) / 4)
        }
    }

    repeat(maxRetries) {
        try {
            return model.generateEmbedding(buildRequest(candidate))
        } catch (e: GenAiException) {
            if (
                e.errorCode != GenAiException.ErrorCode.REQUEST_TOO_LARGE ||
                budgetConfirmed ||
                candidate.length <= 32
            ) {
                throw e
            }
            candidate = truncateSurrogateSafe(candidate, (candidate.length * 3) / 4)
        }
    }
    return model.generateEmbedding(buildRequest(candidate))
}

suspend fun decodeBoundedBitmap(
    context: Context,
    imageUri: Uri,
    maxDimensionPx: Int = 1024,
): Bitmap = withContext(Dispatchers.IO) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(imageUri)?.use { input ->
        BitmapFactory.decodeStream(input, null, bounds)
    }
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDimensionPx ||
        bounds.outHeight / sampleSize > maxDimensionPx
    ) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val bitmap = context.contentResolver.openInputStream(imageUri)?.use { input ->
        BitmapFactory.decodeStream(input, null, decodeOpts)
    }
    requireNotNull(bitmap) { "Unable to decode bitmap from $imageUri" }
}

suspend fun embedImageWithCaption(
    context: Context,
    model: EmbeddingModel,
    imageUri: Uri,
    caption: String,
    taskConfig: TaskConfig,
): EmbeddingResult {
    val bitmap = decodeBoundedBitmap(context, imageUri)
    return ImagePart(bitmap).use { imagePart ->
        embedWithBackoff(model, caption, taskConfig, imagePart = imagePart)
    }
}
// [END android_mlkit_embedding_skill_backoff_multimodal]
