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
import androidx.annotation.OptIn
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SessionInfo
import androidx.car.app.annotations.ExperimentalCarApi
import androidx.car.app.media.model.MediaPlaybackStyle
import androidx.car.app.media.model.MediaPlaybackTemplate
import androidx.car.app.model.Action
import androidx.car.app.model.Background
import androidx.car.app.model.Banner
import androidx.car.app.model.BannerStyle
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.CarIconStyle
import androidx.car.app.model.CarProgressBar
import androidx.car.app.model.CarProgressBarStyle
import androidx.car.app.model.Chip
import androidx.car.app.model.ChipSection
import androidx.car.app.model.ChipStyle
import androidx.car.app.model.CondensedItem
import androidx.car.app.model.CondensedItemStyle
import androidx.car.app.model.CondensedSection
import androidx.car.app.model.Header
import androidx.car.app.model.SearchCallback
import androidx.car.app.model.SearchHeader
import androidx.car.app.model.SectionHeader
import androidx.car.app.model.Shape
import androidx.car.app.model.SpotlightSection
import androidx.car.app.model.StrokeCap
import androidx.car.app.model.Tab
import androidx.car.app.model.TabContents
import androidx.car.app.model.TabStyle
import androidx.car.app.model.TabTemplate
import androidx.car.app.validation.HostValidator
import androidx.core.graphics.drawable.IconCompat
import com.example.cars.R

private class CustomThemeCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator =
        HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(sessionInfo: SessionInfo): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen {
            return HelloWorldScreen(carContext)
        }
    }

    // [START android_cars_apps_library_customization_theme_source]
    @OptIn(ExperimentalCarApi::class)
    override fun getCarAppThemeSource(): Int {
        // Retain custom app styling and CAL defaults, bypassing dynamic OEM styling.
        return CarAppService.THEME_SOURCE_APP
    }
    // [END android_cars_apps_library_customization_theme_source]
}

class Customization(private val carContext: CarContext) {

    @OptIn(ExperimentalCarApi::class)
    fun iconStyling() {
        // [START android_cars_apps_library_customization_icon_styling]
        // Create an icon with a custom CarColor tint
        val tintedIcon = CarIcon.createTintedIcon(
            IconCompat.createWithResource(carContext, R.drawable.ic_favorite),
            CarColor.PRIMARY
        )

        // Create an untinted avatar icon with a circular shape
        val avatarIcon = CarIcon.Builder(
            IconCompat.createWithResource(carContext, R.drawable.user_avatar),
            CarIconStyle.Builder(CarIconStyle.ORIGINAL)
                .setShape(Shape.CORNER_FULL)
                .build()
        ).build()
        // [END android_cars_apps_library_customization_icon_styling]
    }

    @OptIn(ExperimentalCarApi::class)
    fun banner() {
        // [START android_cars_apps_library_customization_banner]
        val bannerStyle = BannerStyle.Builder()
            .setBackground(
                Background.Builder()
                    .setColor(CarColor.PRIMARY)
                    .build()
            )
            .setShape(Shape.CORNER_LARGE)
            .build()

        val banner = Banner.Builder()
            .setTitle("New route available")
            .setSubtitle("Save 10 minutes via I-280")
            .setStyle(bannerStyle)
            .setLeadingImage(
                CarIcon.createTintedIcon(
                    IconCompat.createWithResource(carContext, R.drawable.ic_route),
                    CarColor.SECONDARY
                ),
                Banner.IMAGE_TYPE_SMALL
            )
            .addBelowAction(
                Action.Builder()
                    .setTitle("Preview")
                    .setOnClickListener { /* Handle click */ }
                    .build()
            )
            .build()
        // [END android_cars_apps_library_customization_banner]
    }

    @OptIn(ExperimentalCarApi::class)
    fun tabStyling(
        tabCallback: TabTemplate.TabCallback,
        homeTab: Tab,
        libraryTab: Tab,
        tabContents: TabContents
    ) {
        // [START android_cars_apps_library_customization_tab_style]
        val tabStyle = TabStyle.Builder()
            .setSelectedBackgroundColor(CarColor.PRIMARY)
            .setTextColor(CarColor.SECONDARY)
            .setShape(Shape.CORNER_FULL)
            .build()

        val tabTemplate = TabTemplate.Builder(tabCallback)
            .setHeaderAction(Action.APP_ICON)
            .addTab(homeTab)
            .addTab(libraryTab)
            .setActiveTabContentId(homeTab.contentId)
            .setTabContents(tabContents)
            .setStyle(tabStyle)
            .setEndAction(
                Action.Builder()
                    .setIcon(
                        CarIcon.createTintedIcon(
                            IconCompat.createWithResource(carContext, R.drawable.ic_search)
                        )
                    )
                    .setOnClickListener { /* Open search */ }
                    .build()
            )
            .build()
        // [END android_cars_apps_library_customization_tab_style]
    }

    @OptIn(ExperimentalCarApi::class)
    fun chipStyling() {
        // [START android_cars_apps_library_customization_chip_style]
        val defaultChipStyle = ChipStyle.Builder()
            .setOutlineColor(CarColor.SECONDARY)
            .setShape(Shape.CORNER_FULL)
            .build()

        val selectedChipStyle = ChipStyle.Builder()
            .setBackgroundColor(CarColor.PRIMARY)
            .setContentColor(CarColor.DEFAULT)
            .setShape(Shape.CORNER_FULL)
            .build()

        val chipSection = ChipSection.Builder()
            .setStyle(defaultChipStyle)
            .addItem(
                Chip.Builder()
                    .setTitle("Fast chargers")
                    .setSelected(true)
                    .setStyle(selectedChipStyle)
                    .setOnClickListener { /* Toggle filter */ }
                    .build()
            )
            .addItem(
                Chip.Builder()
                    .setTitle("Available now")
                    .setSelected(false)
                    .setOnClickListener { /* Toggle filter */ }
                    .build()
            )
            .build()
        // [END android_cars_apps_library_customization_chip_style]
    }

    @OptIn(ExperimentalCarApi::class)
    fun progressBarStyling() {
        // [START android_cars_apps_library_customization_progress_bar_style]
        val progressBar = CarProgressBar.Builder(0.65f)
            .setStyle(
                CarProgressBarStyle.Builder()
                    .setColor(CarColor.PRIMARY)
                    .setTrackColor(CarColor.SECONDARY)
                    .setStrokeCap(StrokeCap.ROUND)
                    .build()
            )
            .build()
        // [END android_cars_apps_library_customization_progress_bar_style]
    }

    @OptIn(ExperimentalCarApi::class)
    fun mediaPlaybackStyling(header: Header) {
        // [START android_cars_apps_library_customization_media_playback_style]
        val mediaTemplate = MediaPlaybackTemplate.Builder()
            .setHeader(header)
            .setStyle(
                MediaPlaybackStyle.Builder()
                    .setMediaAccentColor(CarColor.PRIMARY)
                    .setProgressBarStrokeCap(StrokeCap.ROUND)
                    .build()
            )
            .build()
        // [END android_cars_apps_library_customization_media_playback_style]
    }

    @OptIn(ExperimentalCarApi::class)
    fun sectionHeader() {
        // [START android_cars_apps_library_customization_section_header]
        val sectionHeader = SectionHeader.Builder("Recommended for you")
            .setHeadline("Updated daily")
            .setStartIcon(
                CarIcon.createTintedIcon(
                    IconCompat.createWithResource(carContext, R.drawable.ic_sparkle),
                    CarColor.PRIMARY
                ),
                SectionHeader.IMAGE_TYPE_SMALL
            )
            .setEndIcon(
                CarIcon.createTintedIcon(
                    IconCompat.createWithResource(carContext, R.drawable.ic_chevron_right)
                )
            )
            .setOnClickListener { /* Navigate to full list */ }
            .build()
        // [END android_cars_apps_library_customization_section_header]
    }

    @OptIn(ExperimentalCarApi::class)
    fun condensedAndSpotlight(sectionHeader: SectionHeader) {
        // [START android_cars_apps_library_customization_condensed_spotlight]
        val condensedItemStyle = CondensedItemStyle.Builder()
            .setBackground(
                Background.Builder()
                    .setColor(CarColor.SECONDARY)
                    .build()
            )
            .setShape(Shape.CORNER_MEDIUM)
            .build()

        val condensedItem = CondensedItem.Builder()
            .setTitle("Morning Commute")
            .setText("25 min")
            .setLeadingImage(
                CarIcon.createOriginalIcon(
                    IconCompat.createWithResource(carContext, R.drawable.playlist_cover)
                ),
                CondensedItem.IMAGE_TYPE_MEDIUM
            )
            .setStyle(condensedItemStyle)
            .setOnClickListener { /* Handle item click */ }
            .build()

        val condensedSection = CondensedSection.Builder()
            .setSectionHeader(sectionHeader)
            .addItem(condensedItem)
            .setIncompleteLastRowStrategy(CondensedSection.INCOMPLETE_LAST_ROW_TRUNCATE)
            .build()

        val spotlightSection = SpotlightSection.Builder(
            CarIcon.createOriginalIcon(
                IconCompat.createWithResource(carContext, R.drawable.featured_banner)
            )
        )
            .setSectionHeader(sectionHeader)
            .addItem(condensedItem)
            .setIncompleteLastColumnStrategy(
                SpotlightSection.INCOMPLETE_LAST_COLUMN_TRUNCATE
            )
            .build()
        // [END android_cars_apps_library_customization_condensed_spotlight]
    }

    @OptIn(ExperimentalCarApi::class)
    fun expandedHeader() {
        // [START android_cars_apps_library_customization_header]
        val header = Header.Builder()
            .setStartHeaderAction(Action.BACK)
            .setStartHeaderImage(
                CarIcon.createOriginalIcon(
                    IconCompat.createWithResource(carContext, R.drawable.brand_logo)
                )
            )
            .setTitle("Charging Stations")
            .setSubtitle("12 stations nearby")
            .setBackground(
                Background.Builder()
                    .setImage(
                        CarIcon.createOriginalIcon(
                            IconCompat.createWithResource(carContext, R.drawable.header_bg)
                        )
                    )
                    .build()
            )
            .build()
        // [END android_cars_apps_library_customization_header]
    }

    @OptIn(ExperimentalCarApi::class)
    fun searchHeader(searchCallback: SearchCallback) {
        // [START android_cars_apps_library_customization_search_header]
        val searchHeader = SearchHeader.Builder(searchCallback)
            .setStartHeaderAction(Action.BACK)
            .setSearchHint("Search stations or cities")
            .setShowKeyboardByDefault(false)
            .build()
        // [END android_cars_apps_library_customization_search_header]
    }
}
