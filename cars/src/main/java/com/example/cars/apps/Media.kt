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
import android.os.Bundle
import android.support.v4.media.session.MediaSessionCompat
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.Session
import androidx.car.app.SessionInfo
import androidx.car.app.annotations.ExperimentalCarApi
import androidx.car.app.media.MediaPlaybackManager
import androidx.car.app.media.model.MediaPlaybackTemplate
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Header
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.OnClickListener
import androidx.car.app.model.SectionedItemTemplate
import androidx.car.app.model.Tab
import androidx.car.app.model.TabContents
import androidx.car.app.model.TabTemplate
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle.Event.ON_CREATE
import androidx.lifecycle.LifecycleEventObserver
import com.example.cars.R

class Media(private val model: MediaModel) {

    @OptIn(ExperimentalCarApi::class)
    fun buildPlaybackTemplate() {
        // [START android_cars_apps_media_playback_template]
        val playbackTemplate = MediaPlaybackTemplate.Builder()
            .setHeader(
                Header.Builder()
                    .setStartHeaderAction(Action.BACK)
                    .addEndHeaderAction(
                        Action.Builder()
                            .setTitle(model.context.getString(R.string.queue_button_title))
                            .setIcon(
                                CarIcon.Builder(
                                    IconCompat.createWithResource(
                                        model.context,
                                        R.drawable.gs_queue_music_vd_theme_24,
                                    )
                                )
                                    .build()
                            )
                            .setOnClickListener(showQueueScreen())
                            .build()
                    )
                    .setTitle(model.context.getString(R.string.media_playback_view_title))
                    .build()
            )
            .build()
        // [END android_cars_apps_media_playback_template]
    }

    @OptIn(ExperimentalCarApi::class)
    fun buildSectionedTabTemplate(
        tabCallback: TabTemplate.TabCallback,
        homeTab: Tab
    ) {
        // [START android_cars_apps_media_sectioned_tab_template]
        val template = SectionedItemTemplate.Builder()
            // [START_EXCLUDE]
            .setHeader(Header.Builder().setTitle("Browse").build())
            // [END_EXCLUDE]
            .build()
        val tabTemplate = TabTemplate.Builder(tabCallback)
            .setTabContents(TabContents.Builder(template).build())
            .setHeaderAction(Action.APP_ICON)
            // [START_EXCLUDE]
            .addTab(homeTab)
            .setActiveTabContentId(homeTab.contentId)
            // [END_EXCLUDE]
            .build()
        // [END android_cars_apps_media_sectioned_tab_template]
    }

    private fun showQueueScreen(): OnClickListener = OnClickListener { }
}

private class MediaCarAppService(
    private val mediaSessionToken: MediaSessionCompat.Token
) : CarAppService() {

    override fun createHostValidator(): HostValidator =
        HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    // [START android_cars_apps_media_register_playback_token]
    override fun onCreateSession(sessionInfo: SessionInfo): Session {
        return object : Session() {
            // [START_EXCLUDE]
            override fun onCreateScreen(intent: Intent): Screen {
                return MediaPlaceholderScreen(carContext)
            }
            // [END_EXCLUDE]

            init {
                lifecycle.addObserver(
                    LifecycleEventObserver { _, event ->
                        if (event == ON_CREATE) {
                            val token = getMediaSessionToken() // MediaSessionCompat.Token
                            (carContext.getCarService(CarContext.MEDIA_PLAYBACK_SERVICE) as MediaPlaybackManager)
                                .registerMediaPlaybackToken(token)
                        }
                    }
                )
            }
        }
    }
    // [END android_cars_apps_media_register_playback_token]

    private fun getMediaSessionToken(): MediaSessionCompat.Token = mediaSessionToken
}

private class MediaSession(
    private val mediaSessionController: MediaSessionController
) : Session() {

    override fun onCreateScreen(intent: Intent): Screen = MediaPlaceholderScreen(carContext)

    // [START android_cars_apps_media_session_on_new_intent]
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (SHOW_MEDIA_PLAYBACK == intent.action) {
            val screenManager = carContext.getCarService(ScreenManager::class.java)
            // Avoid redundant navigation if already on the playing screen
            if (screenManager.top is MyMediaPlayScreen) {
                return
            }
            screenManager.push(
                MyMediaPlayScreen.createScreenFromPlaying(
                    carContext,
                    mediaSessionController
                )
            )
        }
    }
    // [END android_cars_apps_media_session_on_new_intent]

    companion object {
        private const val SHOW_MEDIA_PLAYBACK =
            "androidx.car.app.media.action.SHOW_MEDIA_PLAYBACK"
    }
}

// [START android_cars_apps_media_trampoline_activity]
class LaunchableTrampoline : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val receivedIntent = intent
        val action = if (SHOW_MEDIA_PLAYBACK == receivedIntent.action) {
            SHOW_MEDIA_PLAYBACK
        } else {
            Intent.ACTION_MAIN
        }

        val intent = Intent(action)
        intent.setClassName(packageName, "androidx.car.app.activity.CarAppActivity")
        startActivity(intent)
        finish()
    }

    companion object {
        private const val SHOW_MEDIA_PLAYBACK =
            "androidx.car.app.media.action.SHOW_MEDIA_PLAYBACK"
    }
}
// [END android_cars_apps_media_trampoline_activity]

class MediaModel(val context: CarContext)

private class MediaSessionController

private class MediaPlaceholderScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template = MessageTemplate.Builder("Media").build()
}

private class MyMediaPlayScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template = MessageTemplate.Builder("Now Playing").build()

    companion object {
        fun createScreenFromPlaying(
            carContext: CarContext,
            controller: MediaSessionController
        ): MyMediaPlayScreen = MyMediaPlayScreen(carContext)
    }
}
