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
import androidx.credentials.agesignals.GetAgeRangeResponse
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

// [START android_identity_agesignals_viewmodel_test]
@RunWith(AndroidJUnit4::class)
class AgeGateViewModelTest {
    private val fakeAgeSignalManager = FakeAgeSignalManager()
    private val viewModel = AgeGateViewModel(fakeAgeSignalManager)
    private val fakeContext: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun adult_handlesNullUpperBoundWithoutCrash() = runTest {
        // Open-ended 18+ range: upperAgeBound == null
        fakeAgeSignalManager.setNextAgeRangeResponse(
            GetAgeRangeResponse(18, null, GetAgeRangeResponse.ASSURANCE_TIER_A)
        )
        viewModel.resolveAgeRange(fakeContext)
        assertThat(viewModel.uiState.value).isEqualTo(
            UiState.Verified(
                lowerAgeBound = 18,
                upperAgeBound = null,
                assuranceTier = GetAgeRangeResponse.ASSURANCE_TIER_A,
            )
        )
    }
}
// [END android_identity_agesignals_viewmodel_test]
