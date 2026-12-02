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

package com.example.cars.apps.library

import android.content.Intent
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.HostException
import androidx.core.net.toUri

fun startNavigationInCarApp(carContext: CarContext, latitude: Double, longitude: Double) {
    // [START android_cars_apps_library_carcontext_start_car_app]
    val intent = Intent(
        CarContext.ACTION_NAVIGATE,
        "geo:$latitude,$longitude".toUri()
    )
    try {
        carContext.startCarApp(intent)
    } catch (_: HostException) {
        CarToast.makeText(
            carContext,
            "Unable to start navigation",
            CarToast.LENGTH_SHORT
        ).show()
    }
    // [END android_cars_apps_library_carcontext_start_car_app]
}
