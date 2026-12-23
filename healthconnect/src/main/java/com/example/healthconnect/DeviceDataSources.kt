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

package com.example.healthconnect

import android.content.Intent
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.MatchmakingRequest
import android.health.connect.ReadRecordsRequestUsingFilters
import android.health.connect.ReadRecordsResponse
import android.health.connect.datatypes.DataOrigin
import android.health.connect.datatypes.StepsRecord
import android.os.Build
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import java.util.concurrent.Executor

private const val MATCHMAKING_REQUEST_CODE = 1

@RequiresApi(Build.VERSION_CODES.CINNAMON_BUN)
class DeviceDataSources(
    private val healthConnectManager: HealthConnectManager,
    private val executor: Executor,
) {
    fun getDeviceDataSources() {
        // [START android_healthconnect_get_device_data_sources]
        healthConnectManager.getDeviceDataSources(executor) { response ->
            for (source in response.deviceDataSources) {
                // Obtain the Synthetic Package Name (SPN) for attribution and filtering
                val deviceSpn = source.deviceDataOrigin.packageName

                // Obtain the high-quality metadata for UI display
                val device = source.device
                val label = device.displayName

                // Check specific data types supported by this device
                for (typeSource in source.deviceDataTypeSources) {
                    if (typeSource.dataType == StepsRecord::class.java) {
                        // isAvailable: Is the hardware connected/in-range?
                        val available = typeSource.isAvailable
                        // isUserEnabled: Has the user allowed this device to write this type?
                        val enabled = typeSource.isUserEnabled
                    }
                }
            }
        }
        // [END android_healthconnect_get_device_data_sources]
    }

    fun filterDataByDevice(
        callback: OutcomeReceiver<ReadRecordsResponse<StepsRecord>, HealthConnectException>
    ) {
        // [START android_healthconnect_filter_by_device]
        // After identifying the correct deviceSpn for the user's watch
        val watchSpn = "<your-watch-spn>"

        val request =
            ReadRecordsRequestUsingFilters.Builder(StepsRecord::class.java)
                .addDataOrigins(DataOrigin.Builder().setPackageName(watchSpn).build())
                .build()

        healthConnectManager.readRecords(request, executor, callback)
        // [END android_healthconnect_filter_by_device]
    }

    fun matchmakingFilterByDevice() {
        // [START android_healthconnect_matchmaking_filter_by_device]
        val deviceSpn = "<your-device-spn>"

        // Check if matchmaking is possible for a specific device
        val request =
            MatchmakingRequest.Builder()
                .addRecordType(StepsRecord::class.java)
                .setIncludedDataSources(
                    setOf(DataOrigin.Builder().setPackageName(deviceSpn).build())
                )
                .build()

        healthConnectManager.isMatchmakingPossible(request, executor) { response ->
            if (response.isMatchmakingPossible) {
                // If matchmaking is possible, launch the matchmaking UI
                val intent = healthConnectManager.createMatchmakingIntent(request)
                startActivityForResult(intent, MATCHMAKING_REQUEST_CODE)
            }
        }
        // [END android_healthconnect_matchmaking_filter_by_device]
    }

    private fun startActivityForResult(intent: Intent, requestCode: Int) {}
}
