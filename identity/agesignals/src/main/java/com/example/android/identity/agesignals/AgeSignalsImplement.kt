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

import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.agesignals.AgeSignalManager
import androidx.credentials.agesignals.GetAgeRangeRequest
import androidx.credentials.agesignals.exceptions.GetAgeRangeException
import androidx.credentials.agesignals.exceptions.GetAgeRangeInterruptedException
import androidx.credentials.agesignals.exceptions.GetAgeRangeProviderConfigurationException
import androidx.credentials.agesignals.exceptions.GetAgeRangeUnavailableException
import androidx.credentials.agesignals.exceptions.GetAgeRangeUnknownException
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private fun createAgeSignalManager(applicationContext: Context) {
    // [START android_identity_agesignals_create_manager]
    val manager = AgeSignalManager.create(applicationContext)
    // [END android_identity_agesignals_create_manager]
}

@Composable
private fun AgeGateContinueButton(viewModel: AgeGateViewModel) {
    // [START android_identity_agesignals_request_button]
    val activity = checkNotNull(LocalActivity.current)
    val coroutineScope = rememberCoroutineScope()

    Button(
        onClick = {
            coroutineScope.launch {
                viewModel.resolveAgeRange(activity)
            }
        }
    ) {
        Text("Continue")
    }
    // [END android_identity_agesignals_request_button]
}

// [START android_identity_agesignals_viewmodel]
// UiState definition omitted for brevity.
class AgeGateViewModel(
    private val ageSignalManager: AgeSignalManager,
) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState>(UiState.Unresolved)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    suspend fun resolveAgeRange(
        activityContext: Context,
        forceRefresh: Boolean = false,
    ) {
        if (_uiState.value is UiState.Loading ||
            (!forceRefresh && _uiState.value is UiState.Verified)
        ) {
            return
        }
        _uiState.value = UiState.Loading
        try {
            val response = ageSignalManager.getAgeRange(
                context = activityContext,
                request = GetAgeRangeRequest(),
            )
            _uiState.value = UiState.Verified(
                lowerAgeBound = response.lowerAgeBound,
                upperAgeBound = response.upperAgeBound,
                assuranceTier = response.assuranceTier,
            )
        } catch (e: CancellationException) {
            _uiState.value = UiState.Unresolved
            throw e
        } catch (e: GetAgeRangeException) {
            _uiState.value = when (e) {
                is GetAgeRangeInterruptedException ->
                    UiState.RetryableError(e.message)
                is GetAgeRangeUnavailableException,
                is GetAgeRangeProviderConfigurationException,
                is GetAgeRangeUnknownException -> UiState.Unavailable
                else -> UiState.Unavailable
            }
        }
    }
}
// [END android_identity_agesignals_viewmodel]

sealed interface UiState {
    data object Unresolved : UiState
    data object Loading : UiState
    data class Verified(
        val lowerAgeBound: Int,
        val upperAgeBound: Int?,
        val assuranceTier: Int,
    ) : UiState
    data class RetryableError(val message: String?) : UiState
    data object Unavailable : UiState
}
