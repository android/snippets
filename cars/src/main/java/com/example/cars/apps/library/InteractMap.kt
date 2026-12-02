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

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.core.graphics.drawable.IconCompat
import com.example.cars.R

class InteractiveMapScreen(
    carContext: CarContext,
    private val onZoomIn: () -> Unit,
    private val onZoomOut: () -> Unit,
    private val onPanModeChanged: (Boolean) -> Unit
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val contentTemplate = ListTemplate.Builder()
            .setHeader(
                Header.Builder()
                    .setTitle("Explore map")
                    .setStartHeaderAction(Action.APP_ICON)
                    .build()
            )
            .setSingleList(
                ItemList.Builder()
                    .addItem(Row.Builder().setTitle("Nearby station").build())
                    .build()
            )
            .build()

        // [START android_cars_apps_library_interact_map_controller]
        val mapActionStrip = ActionStrip.Builder()
            // Include Action.PAN so touch pan and pinch-to-zoom gestures reach SurfaceCallback.
            .addAction(Action.PAN)
            .addAction(
                Action.Builder()
                    .setIcon(
                        CarIcon.Builder(
                            IconCompat.createWithResource(carContext, R.drawable.ic_add)
                        ).build()
                    )
                    .setOnClickListener(onZoomIn)
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setIcon(
                        CarIcon.Builder(
                            IconCompat.createWithResource(carContext, R.drawable.ic_remove)
                        ).build()
                    )
                    .setOnClickListener(onZoomOut)
                    .build()
            )
            .build()

        val mapController = MapController.Builder()
            .setMapActionStrip(mapActionStrip)
            .setPanModeListener { isInPanMode ->
                onPanModeChanged(isInPanMode)
            }
            .build()

        return MapWithContentTemplate.Builder()
            .setMapController(mapController)
            .setContentTemplate(contentTemplate)
            .build()
        // [END android_cars_apps_library_interact_map_controller]
    }
}
