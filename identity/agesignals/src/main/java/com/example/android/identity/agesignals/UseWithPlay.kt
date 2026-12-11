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

import android.app.Activity
import android.content.Context
import androidx.credentials.agesignals.AgeSignalManager
import androidx.credentials.agesignals.GetAgeRangeRequest
import androidx.credentials.agesignals.exceptions.GetAgeRangeException
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

// [START android_identity_agesignals_unified_interface]
sealed interface UnifiedAgeSignalsResponse {
    data class AgeRange(
        val lowerAgeBound: Int,
        val upperAgeBound: Int?,
    ) : UnifiedAgeSignalsResponse
    data object NotShared : UnifiedAgeSignalsResponse
    data object VerificationRequired : UnifiedAgeSignalsResponse
    data class Error(val cause: Throwable) : UnifiedAgeSignalsResponse
}

interface UnifiedAgeSignals {
    val providerName: String
    suspend fun getAgeSignals(activity: Activity): UnifiedAgeSignalsResponse
}
// [END android_identity_agesignals_unified_interface]

// [START android_identity_agesignals_flavor_implementation]
// AndroidUnifiedAgeSignals.kt
class AndroidUnifiedAgeSignals @Inject constructor(
    @ApplicationContext context: Context,
) : UnifiedAgeSignals {
    private val manager = AgeSignalManager.create(context)
    override val providerName = "Android Age Signals (androidx.credentials.agesignals)"

    override suspend fun getAgeSignals(activity: Activity): UnifiedAgeSignalsResponse {
        return try {
            val response = manager.getAgeRange(
                context = activity,
                request = GetAgeRangeRequest(),
            )
            UnifiedAgeSignalsResponse.AgeRange(
                lowerAgeBound = response.lowerAgeBound,
                upperAgeBound = response.upperAgeBound,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetAgeRangeException) {
            UnifiedAgeSignalsResponse.Error(e)
        }
    }
}

// AgeSignalsModule.kt
@Module
@InstallIn(SingletonComponent::class)
abstract class AgeSignalsModule {
    @Binds
    @Singleton
    abstract fun bindAgeSignals(impl: AndroidUnifiedAgeSignals): UnifiedAgeSignals
}
// [END android_identity_agesignals_flavor_implementation]

class PlayUnifiedAgeSignals @Inject constructor() : UnifiedAgeSignals {
    override val providerName: String = "Play Age Signals"

    override suspend fun getAgeSignals(activity: Activity): UnifiedAgeSignalsResponse {
        return UnifiedAgeSignalsResponse.NotShared
    }
}
