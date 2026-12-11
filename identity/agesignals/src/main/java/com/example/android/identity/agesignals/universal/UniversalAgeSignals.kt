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

package com.example.android.identity.agesignals.universal

// [START android_identity_agesignals_universal_router]
import android.app.Activity
import android.content.Context
import android.os.Build
// [START_EXCLUDE silent]
import com.example.android.identity.agesignals.AndroidUnifiedAgeSignals
import com.example.android.identity.agesignals.PlayUnifiedAgeSignals
import com.example.android.identity.agesignals.UnifiedAgeSignals
import com.example.android.identity.agesignals.UnifiedAgeSignalsResponse
// [END_EXCLUDE]
import com.google.android.play.agesignals.AgeSignalsException as PlayAgeSignalsException
import com.google.android.play.agesignals.model.AgeSignalsErrorCode
import dagger.Binds
import dagger.Lazy
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

class UniversalAgeSignals @Inject constructor(
    private val play: Lazy<PlayUnifiedAgeSignals>,
    private val android: Lazy<AndroidUnifiedAgeSignals>,
    @ApplicationContext private val context: Context,
) : UnifiedAgeSignals {
    override val providerName: String =
        "Universal (Play-first with Android fallback)"

    override suspend fun getAgeSignals(activity: Activity): UnifiedAgeSignalsResponse {
        val playResponse = play.get().getAgeSignals(activity)
        val playError = (playResponse as? UnifiedAgeSignalsResponse.Error)
            ?.cause as? PlayAgeSignalsException
            ?: return playResponse

        return when (playError.errorCode) {
            AgeSignalsErrorCode.APP_NOT_OWNED,
            AgeSignalsErrorCode.PLAY_STORE_NOT_FOUND,
            AgeSignalsErrorCode.API_NOT_AVAILABLE ->
                android.get().getAgeSignals(activity)

            AgeSignalsErrorCode.PLAY_STORE_VERSION_OUTDATED ->
                if (isInstalledOrUpdatedByPlay(context)) {
                    playResponse
                } else {
                    android.get().getAgeSignals(activity)
                }

            else -> playResponse
        }
    }
}

@Suppress("DEPRECATION")
private fun isInstalledOrUpdatedByPlay(context: Context): Boolean {
    val pm = context.packageManager
    val packageName = context.packageName
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val info = pm.getInstallSourceInfo(packageName)
            val updateOwner =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    info.updateOwnerPackageName
                } else {
                    null
                }
            if (updateOwner != null && updateOwner != "com.android.vending") {
                false
            } else {
                info.installingPackageName == "com.android.vending" ||
                    updateOwner == "com.android.vending"
            }
        } else {
            pm.getInstallerPackageName(packageName) == "com.android.vending"
        }
    }.getOrDefault(false)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AgeSignalsModule {
    @Binds
    @Singleton
    abstract fun bindAgeSignals(impl: UniversalAgeSignals): UnifiedAgeSignals
}
// [END android_identity_agesignals_universal_router]
