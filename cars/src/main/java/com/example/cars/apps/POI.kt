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

package com.example.cars.apps

import android.content.Intent
import android.text.Spannable
import android.text.SpannableString
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.HostException
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Distance
import androidx.car.app.model.DistanceSpan
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.PlaceListMapTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import com.example.cars.R

class MainScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        // [START android_cars_apps_poi_refresh_content]
        return PlaceListMapTemplate.Builder()
            // ...
            .setOnContentRefreshListener {
                // Execute any desired logic
                // ...
                // Then call invalidate() so onGetTemplate() is called again
                invalidate()
            }
            .build()
        // [END android_cars_apps_poi_refresh_content]
    }
}

data class PointOfInterest(
    val id: Int,
    val name: String,
    val description: String,
    val distanceKm: Double,
    val latitude: Double,
    val longitude: Double
)

// [START android_cars_apps_poi_map_with_content_list]
class PlacesListScreen(
    carContext: CarContext,
    private val places: List<PointOfInterest>,
    private val onZoomIn: () -> Unit,
    private val onZoomOut: () -> Unit
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()
        places.forEach { place ->
            val distanceSpan = DistanceSpan.create(
                Distance.create(place.distanceKm, Distance.UNIT_KILOMETERS)
            )
            val subtitle = SpannableString("  \u00b7 ${place.description}").apply {
                setSpan(distanceSpan, 0, 1, Spannable.SPAN_INCLUSIVE_INCLUSIVE)
            }
            listBuilder.addItem(
                Row.Builder()
                    .setTitle(place.name)
                    .addText(subtitle)
                    .setOnClickListener {
                        screenManager.push(
                            PlaceDetailScreen(carContext, place, onZoomIn, onZoomOut)
                        )
                    }
                    .build()
            )
        }

        val listTemplate = ListTemplate.Builder()
            .setHeader(
                Header.Builder()
                    .setTitle("Nearby places")
                    .setStartHeaderAction(Action.APP_ICON)
                    .build()
            )
            .setSingleList(listBuilder.build())
            .build()

        val mapController = MapController.Builder()
            .setMapActionStrip(
                ActionStrip.Builder()
                    // Include Action.PAN so touch scroll and pinch-to-zoom gestures reach SurfaceCallback.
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
            )
            .build()

        return MapWithContentTemplate.Builder()
            .setMapController(mapController)
            .setContentTemplate(listTemplate)
            .build()
    }
}
// [END android_cars_apps_poi_map_with_content_list]

// [START android_cars_apps_poi_map_with_content_detail]
class PlaceDetailScreen(
    carContext: CarContext,
    private val place: PointOfInterest,
    private val onZoomIn: () -> Unit,
    private val onZoomOut: () -> Unit
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val navigateAction = Action.Builder()
            .setTitle("Navigate")
            .setIcon(
                CarIcon.Builder(
                    IconCompat.createWithResource(carContext, R.drawable.ic_navigation)
                ).build()
            )
            .setOnClickListener {
                val intent = Intent(
                    CarContext.ACTION_NAVIGATE,
                    "geo:${place.latitude},${place.longitude}".toUri()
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
            }
            .build()

        val paneTemplate = PaneTemplate.Builder(
            Pane.Builder()
                .addAction(navigateAction)
                .addRow(
                    Row.Builder()
                        .setTitle("Coordinates")
                        .addText("${place.latitude}, ${place.longitude}")
                        .build()
                )
                .addRow(
                    Row.Builder()
                        .setTitle("Description")
                        .addText(place.description)
                        .build()
                )
                .build()
        )
            .setHeader(
                Header.Builder()
                    .setTitle(place.name)
                    .setStartHeaderAction(Action.BACK)
                    .build()
            )
            .build()

        val mapController = MapController.Builder()
            .setMapActionStrip(
                ActionStrip.Builder()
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
            )
            .build()

        return MapWithContentTemplate.Builder()
            .setMapController(mapController)
            .setContentTemplate(paneTemplate)
            .build()
    }
}
// [END android_cars_apps_poi_map_with_content_detail]
