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

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.CancellationSignal
import android.os.IBinder
import androidx.core.os.OutcomeReceiverCompat
import androidx.credentials.agesignals.AgeSignalProvider
import androidx.credentials.agesignals.GetAgeRangeRequest
import androidx.credentials.agesignals.GetAgeRangeResponse
import androidx.credentials.agesignals.exceptions.GetAgeRangeException
import java.util.concurrent.Executor

// [START android_identity_agesignals_simulated_provider]
class SimulatedAgeSignalProvider(private val context: Context) : AgeSignalProvider {
    override fun isAvailable(): Boolean = true

    override fun onGetAgeRange(
        context: Context,
        request: GetAgeRangeRequest,
        cancellationSignal: CancellationSignal?,
        executor: Executor,
        callback: OutcomeReceiverCompat<GetAgeRangeResponse, GetAgeRangeException>,
    ) {
        executor.execute {
            // Return a GetAgeRangeResponse or pass a GetAgeRangeException to onError().
            callback.onResult(
                GetAgeRangeResponse(
                    lowerAgeBound = 13,
                    upperAgeBound = 15,
                    assuranceTier = GetAgeRangeResponse.ASSURANCE_TIER_B,
                )
            )
        }
    }
}
// [END android_identity_agesignals_simulated_provider]

// [START android_identity_agesignals_metadata_holder]
class SimulatedAgeSignalMetadataHolder : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
// [END android_identity_agesignals_metadata_holder]
