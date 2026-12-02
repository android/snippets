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
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Header
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.example.cars.R

// [START android_cars_apps_library_refresh_template_invalidate]
class BookmarkableDetailScreen(
    carContext: CarContext,
    private val placeName: String,
    private val placeDescription: String
) : Screen(carContext) {

    private var isBookmarked = false

    override fun onGetTemplate(): Template {
        val bookmarkIcon = if (isBookmarked) {
            R.drawable.ic_bookmark
        } else {
            R.drawable.ic_bookmark_border
        }

        val bookmarkAction = Action.Builder()
            .setIcon(
                CarIcon.Builder(
                    IconCompat.createWithResource(carContext, bookmarkIcon)
                )
                    .setTint(if (isBookmarked) CarColor.YELLOW else CarColor.DEFAULT)
                    .build()
            )
            .setOnClickListener {
                isBookmarked = !isBookmarked
                // Request a template refresh so the host calls onGetTemplate() again.
                invalidate()
            }
            .build()

        return PaneTemplate.Builder(
            Pane.Builder()
                .addRow(
                    Row.Builder()
                        .setTitle("Description")
                        .addText(placeDescription)
                        .build()
                )
                .build()
        )
            .setHeader(
                Header.Builder()
                    .setTitle(placeName)
                    .setStartHeaderAction(Action.BACK)
                    .addEndHeaderAction(bookmarkAction)
                    .build()
            )
            .build()
    }
}
// [END android_cars_apps_library_refresh_template_invalidate]
