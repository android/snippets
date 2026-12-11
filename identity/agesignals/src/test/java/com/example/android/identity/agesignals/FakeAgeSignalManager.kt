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

package com.example.android.identity.agesignals

// [START android_identity_agesignals_fake_manager]
import android.content.Context
import android.os.CancellationSignal
import androidx.core.os.OutcomeReceiverCompat
import androidx.credentials.agesignals.AgeSignalManager
import androidx.credentials.agesignals.GetAgeRangeRequest
import androidx.credentials.agesignals.GetAgeRangeResponse
import androidx.credentials.agesignals.exceptions.GetAgeRangeException
import java.util.concurrent.Executor

class FakeAgeSignalManager : AgeSignalManager {
    private var nextResult: Result<GetAgeRangeResponse>? = null

    override fun getAgeRangeAsync(
        context: Context,
        request: GetAgeRangeRequest,
        cancellationSignal: CancellationSignal?,
        executor: Executor,
        callback: OutcomeReceiverCompat<GetAgeRangeResponse, GetAgeRangeException>,
    ) {
        val result = checkNotNull(nextResult) {
            "nextResult must be configured before calling getAgeRange"
        }
        if (cancellationSignal?.isCanceled == true) return
        executor.execute {
            result.fold(
                onSuccess = { callback.onResult(it) },
                onFailure = { error ->
                    if (error is GetAgeRangeException) {
                        callback.onError(error)
                    } else {
                        throw error
                    }
                },
            )
        }
    }

    override suspend fun getAgeRange(
        context: Context,
        request: GetAgeRangeRequest,
    ): GetAgeRangeResponse =
        checkNotNull(nextResult) {
            "nextResult must be configured before calling getAgeRange"
        }.getOrThrow()

    fun setNextAgeRangeResponse(ageRangeResponse: GetAgeRangeResponse) {
        nextResult = Result.success(ageRangeResponse)
    }

    fun setNextAgeRangeException(ageRangeException: Exception) {
        nextResult = Result.failure(ageRangeException)
    }
}
// [END android_identity_agesignals_fake_manager]
