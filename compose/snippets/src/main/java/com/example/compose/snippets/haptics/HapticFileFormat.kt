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

package com.example.compose.snippets.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.view.InflateException
import android.view.VibrationEffectInflater
import androidx.annotation.RequiresApi
import androidx.annotation.WorkerThread
import com.example.compose.snippets.R
import java.io.IOException
import java.io.InputStream

@RequiresApi(Build.VERSION_CODES_FULL.CINNAMON_BUN_2)
// [START android_haptics_file_format_inflate]
fun playBundledHaptic(context: Context) {
    try {
        // Obtain the Vibrator from context (for example, via VibratorManager)

        // Inflate the haptic pattern from res/xml/haptic_success.xml
        val effect: VibrationEffect = VibrationEffectInflater.from(context)
            .inflate(R.xml.haptic_success)

        // Play the inflated VibrationEffect using Vibrator.vibrate(effect)
    } catch (e: InflateException) {
        // Handle invalid or malformed XML resource
    }
}
// [END android_haptics_file_format_inflate]

@RequiresApi(Build.VERSION_CODES_FULL.CINNAMON_BUN_2)
@WorkerThread
// [START android_haptics_file_format_parse_stream]
// Call this function from a background (worker) thread.
fun playDynamicHaptic(context: Context, inputStream: InputStream) {
    try {
        // Obtain the Vibrator from context (for example, via VibratorManager)

        // Parse a dynamic haptic XML stream (for example, from network or external storage)
        val effect: VibrationEffect = inputStream.use { stream ->
            VibrationEffect.parseFromXml(stream)
        }

        // Play the parsed VibrationEffect using Vibrator.vibrate(effect)
    } catch (e: VibrationEffect.VibrationParseException) {
        // Handle malformed XML or invalid haptic values
    } catch (e: IOException) {
        // Handle stream reading errors
    }
}
// [END android_haptics_file_format_parse_stream]
