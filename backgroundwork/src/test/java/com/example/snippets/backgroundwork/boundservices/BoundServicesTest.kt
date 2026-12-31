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

package com.example.snippets.backgroundwork.boundservices

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Looper
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class BoundServicesTest {
    private val app: Application
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun bindingActivity_bindsOnStart_readsRandomNumber_andUnbindsOnStop() {
        val shadowApp = shadowOf(app)
        val service = Robolectric.setupService(LocalService::class.java)
        val binder = service.onBind(Intent(app, LocalService::class.java))
        shadowApp.setComponentNameAndServiceForBindService(
            ComponentName(app, LocalService::class.java),
            binder
        )

        ActivityScenario.launch(BindingActivity::class.java).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(1, shadowApp.boundServiceConnections.size)

            ShadowToast.reset()
            scenario.onActivity { activity ->
                activity.onButtonClick(View(activity))
            }
            shadowOf(Looper.getMainLooper()).idle()
            val toastText = ShadowToast.getTextOfLatestToast()
            assertTrue(toastText != null && toastText.startsWith("number: "))

            scenario.moveToState(Lifecycle.State.CREATED)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(0, shadowApp.boundServiceConnections.size)
            assertEquals(1, shadowApp.unboundServiceConnections.size)

            // Repeated start/stop cycles bind and unbind again cleanly.
            scenario.moveToState(Lifecycle.State.STARTED)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(1, shadowApp.boundServiceConnections.size)

            ShadowToast.reset()
            scenario.onActivity { activity ->
                activity.onButtonClick(View(activity))
            }
            shadowOf(Looper.getMainLooper()).idle()
            val secondToastText = ShadowToast.getTextOfLatestToast()
            assertTrue(secondToastText != null && secondToastText.startsWith("number: "))

            scenario.moveToState(Lifecycle.State.CREATED)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(0, shadowApp.boundServiceConnections.size)

            ShadowToast.reset()
            scenario.onActivity { activity ->
                activity.onButtonClick(View(activity))
            }
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(null, ShadowToast.getLatestToast())
        }
    }

    @Test
    fun bindingActivity_onStopAfterDisconnect_stillUnbinds() {
        val shadowApp = shadowOf(app)
        val service = Robolectric.setupService(LocalService::class.java)
        val component = ComponentName(app, LocalService::class.java)
        shadowApp.setComponentNameAndServiceForBindService(
            component,
            service.onBind(Intent(app, LocalService::class.java))
        )

        val controller = Robolectric.buildActivity(BindingActivity::class.java).create().start()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, shadowApp.boundServiceConnections.size)

        shadowApp.boundServiceConnections.single().onServiceDisconnected(component)

        ShadowToast.reset()
        controller.get().onButtonClick(View(controller.get()))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(null, ShadowToast.getLatestToast())

        controller.stop()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(null, ShadowToast.getLatestToast())
        assertEquals(0, shadowApp.boundServiceConnections.size)
        assertEquals(1, shadowApp.unboundServiceConnections.size)
    }

    @Test
    fun activityMessenger_bindsOnStart_sendsMessage_andUnbindsOnStop() {
        val shadowApp = shadowOf(app)
        val service = Robolectric.setupService(MessengerService::class.java)
        val binder = checkNotNull(service.onBind(Intent(app, MessengerService::class.java)))
        shadowApp.setComponentNameAndServiceForBindService(
            ComponentName(app, MessengerService::class.java),
            binder
        )

        val controller = Robolectric.buildActivity(ActivityMessenger::class.java).create()
        assertEquals(0, shadowApp.boundServiceConnections.size)

        controller.start()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, shadowApp.boundServiceConnections.size)

        ShadowToast.reset()
        controller.get().sayHello(View(controller.get()))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("hello!", ShadowToast.getTextOfLatestToast())

        controller.stop()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, shadowApp.boundServiceConnections.size)
        assertEquals(1, shadowApp.unboundServiceConnections.size)
    }

    @Test
    fun activityMessenger_onStopBeforeConnect_stillUnbindsWithoutLeaking() {
        val shadowApp = shadowOf(app)
        val service = Robolectric.setupService(MessengerService::class.java)
        val component = ComponentName(app, MessengerService::class.java)
        shadowApp.setComponentNameAndServiceForBindService(
            component,
            checkNotNull(service.onBind(Intent(app, MessengerService::class.java)))
        )

        val controller = Robolectric.buildActivity(ActivityMessenger::class.java).create().start()
        assertEquals(1, shadowApp.boundServiceConnections.size)

        // Do not idle before stopping so onServiceConnected has not run yet (bound == false).
        ShadowToast.reset()
        controller.get().sayHello(View(controller.get()))
        assertEquals(null, ShadowToast.getLatestToast())

        controller.stop()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(null, ShadowToast.getLatestToast())
        assertEquals(0, shadowApp.boundServiceConnections.size)
        assertEquals(1, shadowApp.unboundServiceConnections.size)
    }

    @Test
    fun activityMessenger_onStopAfterDisconnect_stillUnbindsWithoutLeaking() {
        val shadowApp = shadowOf(app)
        val service = Robolectric.setupService(MessengerService::class.java)
        val component = ComponentName(app, MessengerService::class.java)
        shadowApp.setComponentNameAndServiceForBindService(
            component,
            checkNotNull(service.onBind(Intent(app, MessengerService::class.java)))
        )

        val controller = Robolectric.buildActivity(ActivityMessenger::class.java).create().start()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, shadowApp.boundServiceConnections.size)

        shadowApp.boundServiceConnections.single().onServiceDisconnected(component)

        ShadowToast.reset()
        controller.get().sayHello(View(controller.get()))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(null, ShadowToast.getLatestToast())

        controller.stop()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(null, ShadowToast.getLatestToast())
        assertEquals(0, shadowApp.boundServiceConnections.size)
        assertEquals(1, shadowApp.unboundServiceConnections.size)
    }
}
