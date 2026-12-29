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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.decision.BooleanQuestion
import com.google.mlkit.genai.decision.BooleanResult
import com.google.mlkit.genai.decision.ChoiceQuestion
import com.google.mlkit.genai.decision.ChoiceResult
import com.google.mlkit.genai.decision.Content
import com.google.mlkit.genai.decision.DecisionMaker
import com.google.mlkit.genai.decision.DecisionMaking
import com.google.mlkit.genai.decision.DecisionRequest
import com.google.mlkit.genai.decision.DecisionResponse
import com.google.mlkit.genai.decision.ImagePart
import com.google.mlkit.genai.decision.ScoreQuestion
import com.google.mlkit.genai.decision.ScoreResult
import com.google.mlkit.genai.decision.TextPart
import com.google.mlkit.genai.decision.booleanQuestion
import com.google.mlkit.genai.decision.choiceQuestion
import com.google.mlkit.genai.decision.decisionRequest
import com.google.mlkit.genai.decision.scoreQuestion
import java.time.Duration
import java.util.concurrent.Executor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

// [START android_mlkit_decision_skill_lifecycle_viewmodel]
class TriageViewModel(
    private val decisionMaker: DecisionMaker = DecisionMaking.getClient(),
) : ViewModel() {

    fun prepareModel(onStatusChanged: (String) -> Unit) {
        viewModelScope.launch {
            try {
                when (decisionMaker.checkStatus()) {
                    FeatureStatus.AVAILABLE -> {
                        decisionMaker.warmup()
                        onStatusChanged("Ready")
                    }
                    FeatureStatus.DOWNLOADABLE -> {
                        decisionMaker.download().collect { status ->
                            when (status) {
                                is DownloadStatus.DownloadStarted ->
                                    onStatusChanged("Downloading ${status.bytesToDownload} bytes")
                                is DownloadStatus.DownloadProgress ->
                                    onStatusChanged("Downloaded ${status.totalBytesDownloaded} bytes")
                                DownloadStatus.DownloadCompleted -> {
                                    decisionMaker.warmup()
                                    onStatusChanged("Ready")
                                }
                                is DownloadStatus.DownloadFailed ->
                                    onStatusChanged("Download failed: ${status.e.message}")
                            }
                        }
                    }
                    FeatureStatus.DOWNLOADING -> onStatusChanged("Download in progress")
                    FeatureStatus.UNAVAILABLE -> onStatusChanged("Unavailable on this device")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GenAiException) {
                onStatusChanged("Decision setup error (${e.errorCode}): ${e.message}")
            }
        }
    }

    override fun onCleared() {
        decisionMaker.close()
        super.onCleared()
    }
}
// [END android_mlkit_decision_skill_lifecycle_viewmodel]

// [START android_mlkit_decision_skill_evaluate_receipt]
data class ReceiptDecision(
    val isCompliant: Boolean,
    val complianceProbability: Float,
    val category: String,
    val domainApplicability: Float,
    val legibilityScore: Float,
    val needsManualReview: Boolean,
)

suspend fun evaluateReceipt(
    decisionMaker: DecisionMaker,
    receiptBitmap: Bitmap,
    policySummary: String,
): ReceiptDecision {
    val state = Content(
        ImagePart(receiptBitmap), // Caller retains ownership; do not recycle if UI still renders it.
        TextPart(policySummary),
    )
    val request = decisionRequest(state) {
        booleanQuestion(
            id = "policy_compliant",
            question = "Does this receipt satisfy the itemized expense policy?",
            trueDescription = "Shows merchant name, date, itemized lines, and total within policy limits.",
            falseDescription = "Missing merchant or date, non-itemized summary slip, or prohibited item.",
            threshold = 0.85f,
        )
        choiceQuestion(
            id = "expense_category",
            question = "Which expense category applies to this image?",
        ) {
            option("meals", "Restaurant, cafe, or catering receipt")
            option("lodging", "Hotel folio or nightly accommodation invoice")
            option("transit", "Flight, rail, taxi, rideshare, or parking receipt")
            option("none", "None of the above or unrelated non-receipt photo")
        }
        scoreQuestion(
            id = "legibility",
            question = "How legible are the merchant, date, and line-item amounts?",
        ) {
            level("Unreadable blur, severe glare, or cropped total")
            level("Partially readable text with ambiguous digits")
            level("Crisp, fully readable merchant, date, and line items")
        }
    }

    val response = decisionMaker.decide(request)
    val compliant = checkNotNull(response.booleanResult("policy_compliant"))
    val category = checkNotNull(response.choiceResult("expense_category"))
    val legibility = checkNotNull(response.scoreResult("legibility"))

    val noneProb = category.probabilities.getValue("none")
    return ReceiptDecision(
        isCompliant = compliant.value,
        complianceProbability = compliant.probabilityTrue,
        category = category.selectedLabel,
        domainApplicability = 1f - noneProb,
        legibilityScore = legibility.score,
        needsManualReview = legibility.confidence < 0.35f || category.selectedLabel == "none",
    )
}
// [END android_mlkit_decision_skill_evaluate_receipt]

// [START android_mlkit_decision_skill_gateway]
interface DecisionClientGateway : AutoCloseable {
    suspend fun decideScore(state: String, question: ScoreQuestion): ScoreResult
}

class MlKitDecisionClientGateway(
    private val delegate: DecisionMaker = DecisionMaking.getClient(),
) : DecisionClientGateway {
    override suspend fun decideScore(state: String, question: ScoreQuestion): ScoreResult =
        delegate.decide(state, question)

    override fun close() = delegate.close()
}
// [END android_mlkit_decision_skill_gateway]

// [START android_mlkit_decision_skill_fake]
class FakeDecisionMaker(
    private val handler: suspend (DecisionRequest) -> DecisionResponse,
) : DecisionMaker {
    var isClosed: Boolean = false
        private set

    override suspend fun checkStatus(): Int = FeatureStatus.AVAILABLE
    override fun download(): Flow<DownloadStatus> = flowOf(DownloadStatus.DownloadCompleted)
    override suspend fun warmup() = Unit
    override suspend fun decide(request: DecisionRequest): DecisionResponse = handler(request)

    override suspend fun decide(state: String, question: BooleanQuestion): BooleanResult =
        checkNotNull(decide(DecisionRequest(Content(TextPart(state)), listOf(question))).booleanResult(question.id))

    override suspend fun decide(state: String, question: ChoiceQuestion): ChoiceResult =
        checkNotNull(decide(DecisionRequest(Content(TextPart(state)), listOf(question))).choiceResult(question.id))

    override suspend fun decide(state: String, question: ScoreQuestion): ScoreResult =
        checkNotNull(decide(DecisionRequest(Content(TextPart(state)), listOf(question))).scoreResult(question.id))

    override fun close() {
        isClosed = true
    }

    // Non-override fun zza() satisfies the obfuscated abstract Executor zza() JVM bytecode
    // method in genai-decision-1.0.0-alpha1.aar. This enables DecisionMakerFutures.from(fake)
    // without triggering Kotlin's "'zza' overrides nothing" compiler error.
    fun zza(): Executor = Executor { it.run() }
}
// [END android_mlkit_decision_skill_fake]

private object DecisionEdgeTriageSnippets {
    // [START android_mlkit_decision_skill_scam_boolean_question]
    val scamQuestion = BooleanQuestion(
        id = "is_scam",
        question = "Is this message attempting a financial or credential phishing scam?",
        trueDescription = "Requests urgent wire/gift-card payment, impersonates support asking for OTP codes, or links to lookalike login pages.",
        falseDescription = "Standard bank balance notice, user-initiated one-time verification code without external links, or personal chat.",
        threshold = 0.90f,
    )
    // [END android_mlkit_decision_skill_scam_boolean_question]
}

// [START android_mlkit_decision_skill_resilience]
sealed interface GateOutcome {
    data class Decided(val isFlagged: Boolean, val probability: Float) : GateOutcome
    data class Cooldown(val retryDelay: Duration) : GateOutcome
    data class Fallback(
        val reasonCode: Int,
        val retryDelay: Duration = Duration.ZERO,
    ) : GateOutcome
}

suspend fun decideWithResilience(
    decisionMaker: DecisionMaker,
    rawText: String,
    question: BooleanQuestion,
    maxCharsOnOverflow: Int = 4_000,
    defaultBusyDelayMs: Long = 500L,
    defaultQuotaCooldown: Duration = Duration.ofHours(1),
): GateOutcome {
    if (rawText.isBlank()) return GateOutcome.Decided(isFlagged = false, probability = 0f)

    try {
        val result = decisionMaker.decide(rawText, question)
        return GateOutcome.Decided(result.value, result.probabilityTrue)
    } catch (e: CancellationException) {
        throw e
    } catch (e: GenAiException) {
        when (e.errorCode) {
            GenAiException.ErrorCode.BUSY -> {
                val waitMs = e.retryDelay.toMillis().takeIf { it > 0L } ?: defaultBusyDelayMs
                delay(waitMs)
                return try {
                    val retry = decisionMaker.decide(rawText, question)
                    GateOutcome.Decided(retry.value, retry.probabilityTrue)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (retryEx: GenAiException) {
                    GateOutcome.Fallback(retryEx.errorCode, retryEx.retryDelay)
                }
            }
            GenAiException.ErrorCode.REQUEST_TOO_LARGE -> {
                val shortened = rawText.take(maxCharsOnOverflow)
                return try {
                    val retry = decisionMaker.decide(shortened, question)
                    GateOutcome.Decided(retry.value, retry.probabilityTrue)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (retryEx: GenAiException) {
                    GateOutcome.Fallback(retryEx.errorCode, retryEx.retryDelay)
                }
            }
            GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED -> {
                val cooldown = e.retryDelay.takeIf { !it.isZero && !it.isNegative }
                    ?: defaultQuotaCooldown
                return GateOutcome.Cooldown(cooldown)
            }
            else -> return GateOutcome.Fallback(e.errorCode, e.retryDelay)
        }
    }
}
// [END android_mlkit_decision_skill_resilience]
