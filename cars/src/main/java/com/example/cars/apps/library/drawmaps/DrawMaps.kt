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

package com.example.cars.apps.library.drawmaps

import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.view.View
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap as GmsGoogleMap
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.MapColorScheme
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.ComposeMapColorScheme
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import kotlin.math.log2

private fun setSurfaceCallbackExample(
    carContext: CarContext,
    surfaceCallback: SurfaceCallback
) {
    // [START android_cars_apps_library_draw_maps_set_surface_callback]
    carContext.getCarService(AppManager::class.java).setSurfaceCallback(surfaceCallback)
    // [END android_cars_apps_library_draw_maps_set_surface_callback]
}

private object VirtualDisplaySnippet {
    // [START android_cars_apps_library_draw_maps_virtual_display]
    class HelloWorldSurfaceCallback(private val context: Context) : SurfaceCallback {
        lateinit var virtualDisplay: VirtualDisplay
        lateinit var presentation: Presentation

        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
            virtualDisplay = context
                .getSystemService(DisplayManager::class.java)
                .createVirtualDisplay(
                    VIRTUAL_DISPLAY_NAME,
                    surfaceContainer.width,
                    surfaceContainer.height,
                    surfaceContainer.dpi,
                    surfaceContainer.surface,
                    0
                )

            presentation = Presentation(context, virtualDisplay.display)

            // Instantiate the view to be used as the content view
            val view = View(context)

            presentation.setContentView(view)
            presentation.show()
        }

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
            presentation.dismiss()
            // This handles releasing the Surface provided when creating the VirtualDisplay
            virtualDisplay.release()
        }
    }
    // [END android_cars_apps_library_draw_maps_virtual_display]
}

private object ComposeVirtualDisplaySnippet {
    // [START android_cars_apps_library_draw_maps_compose_virtual_display]
    class HelloWorldSession() : Session(), SavedStateRegistryOwner {
        // [START_EXCLUDE]
        private val savedStateRegistryController = SavedStateRegistryController.create(this)
        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        init {
            savedStateRegistryController.performAttach()
            savedStateRegistryController.performRestore(null)
        }

        override fun onCreateScreen(intent: Intent): Screen {
            return object : Screen(carContext) {
                override fun onGetTemplate(): Template =
                    MessageTemplate.Builder("Hello World").build()
            }
        }
        // [END_EXCLUDE]
    }

    class HelloWorldSurfaceCallback(private val session: HelloWorldSession) : SurfaceCallback {
        // [START_EXCLUDE]
        private lateinit var virtualDisplay: VirtualDisplay
        private lateinit var presentation: Presentation
        // [END_EXCLUDE]

        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
            // [START_EXCLUDE]
            virtualDisplay = session.carContext
                .getSystemService(DisplayManager::class.java)
                .createVirtualDisplay(
                    VIRTUAL_DISPLAY_NAME,
                    surfaceContainer.width,
                    surfaceContainer.height,
                    surfaceContainer.dpi,
                    surfaceContainer.surface,
                    0
                )
            presentation = Presentation(session.carContext, virtualDisplay.display)
            // [END_EXCLUDE]
            val view = ComposeView(session.carContext)
            view.setViewTreeLifecycleOwner(session)
            view.setViewTreeSavedStateRegistryOwner(session)
            view.setContent {
                // Composable content
            }

            presentation.setContentView(view)
            presentation.show()
        }

        // [START_EXCLUDE]
        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
            presentation.dismiss()
            virtualDisplay.release()
        }
        // [END_EXCLUDE]
    }
    // [END android_cars_apps_library_draw_maps_compose_virtual_display]
}

private object MapsSdkViewSnippet {
    private typealias GoogleMap = GmsGoogleMap

    // [START android_cars_apps_library_draw_maps_maps_sdk_view]
    class MapsSdkSurfaceCallback(
        private val session: Session
    ) : SurfaceCallback, DefaultLifecycleObserver {
        // [START_EXCLUDE]
        private val carContext: CarContext
            get() = session.carContext
        private var virtualDisplay: VirtualDisplay? = null
        private var presentation: Presentation? = null
        private var mapView: MapView? = null
        private var googleMap: GoogleMap? = null
        private var surfaceWidth: Int = 0
        private var surfaceHeight: Int = 0
        private var visibleArea: Rect? = null
        // [END_EXCLUDE]

        init {
            session.lifecycle.addObserver(this)
        }

        override fun onCreate(owner: LifecycleOwner) {
            // Android Automotive OS with Google built-in only supports the LATEST renderer.
            MapsInitializer.initialize(carContext, MapsInitializer.Renderer.LATEST, null)
            carContext.getCarService(AppManager::class.java).setSurfaceCallback(this)
        }

        // Forward onStart, onResume, onPause, and onStop to mapView
        // [START_EXCLUDE]
        override fun onStart(owner: LifecycleOwner) {
            mapView?.onStart()
        }

        override fun onResume(owner: LifecycleOwner) {
            mapView?.onResume()
        }

        override fun onPause(owner: LifecycleOwner) {
            mapView?.onPause()
        }

        override fun onStop(owner: LifecycleOwner) {
            mapView?.onStop()
        }
        // [END_EXCLUDE]

        override fun onDestroy(owner: LifecycleOwner) {
            tearDownSurface()
            session.lifecycle.removeObserver(this)
        }

        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
            val display = createVirtualDisplay(surfaceContainer) ?: return

            presentation = Presentation(carContext, display.display).apply {
                setContentView(
                    MapView(context, GoogleMapOptions()).apply {
                        onCreate(null)
                        if (session.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                            onStart()
                        }
                        if (session.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            onResume()
                        }
                    }.also { mapView = it }
                )
                show()
                mapView?.getMapAsync { map ->
                    if (!isShowing) return@getMapAsync
                    googleMap = map
                    map.uiSettings.apply {
                        isMapToolbarEnabled = false
                        isZoomControlsEnabled = false
                        isCompassEnabled = false
                        isMyLocationButtonEnabled = false
                    }
                    updateDarkMode()
                    applyVisibleAreaPadding()
                }
            }
        }

        override fun onVisibleAreaChanged(visibleArea: Rect) {
            if (visibleArea.isEmpty) return
            this.visibleArea = visibleArea
            applyVisibleAreaPadding()
        }

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) = tearDownSurface()

        override fun onScroll(distanceX: Float, distanceY: Float) {
            googleMap?.moveCamera(CameraUpdateFactory.scrollBy(distanceX, distanceY))
        }

        override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {
            val map = googleMap ?: return
            if (!scaleFactor.isFinite() || scaleFactor <= 0f) return
            val zoomDelta = log2(scaleFactor.toDouble()).toFloat()
            val update = if (focusX >= 0f && focusY >= 0f) {
                CameraUpdateFactory.zoomBy(zoomDelta, Point(focusX.toInt(), focusY.toInt()))
            } else {
                CameraUpdateFactory.zoomBy(zoomDelta)
            }
            map.moveCamera(update)
        }

        fun updateDarkMode() {
            googleMap?.mapColorScheme =
                if (carContext.isDarkMode) MapColorScheme.DARK else MapColorScheme.LIGHT
        }

        // [START_EXCLUDE]
        private fun createVirtualDisplay(surfaceContainer: SurfaceContainer): VirtualDisplay? {
            val surface = surfaceContainer.surface ?: return null
            if (surfaceContainer.width == 0 ||
                surfaceContainer.height == 0 ||
                surfaceContainer.dpi == 0
            ) {
                surface.release()
                return null
            }

            // Release any prior VirtualDisplay when size or DPI changes without onSurfaceDestroyed.
            tearDownSurface()

            return carContext
                .getSystemService(DisplayManager::class.java)
                .createVirtualDisplay(
                    VIRTUAL_DISPLAY_NAME,
                    surfaceContainer.width,
                    surfaceContainer.height,
                    surfaceContainer.dpi,
                    surface,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
                )
                ?.also {
                    virtualDisplay = it
                    surfaceWidth = surfaceContainer.width
                    surfaceHeight = surfaceContainer.height
                }
                ?: run {
                    surface.release()
                    null
                }
        }

        private fun applyVisibleAreaPadding() {
            val map = googleMap ?: return
            val rect = visibleArea ?: return
            if (rect.isEmpty || surfaceWidth == 0 || surfaceHeight == 0) return
            map.setPadding(
                rect.left.coerceAtLeast(0),
                rect.top.coerceAtLeast(0),
                (surfaceWidth - rect.right).coerceAtLeast(0),
                (surfaceHeight - rect.bottom).coerceAtLeast(0)
            )
        }

        private fun tearDownSurface() {
            googleMap = null
            mapView?.apply {
                if (session.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    onPause()
                }
                if (session.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    onStop()
                }
                onDestroy()
            }
            mapView = null
            presentation?.dismiss()
            presentation = null
            virtualDisplay?.release()
            virtualDisplay = null
            surfaceWidth = 0
            surfaceHeight = 0
            visibleArea = null
        }
        // [END_EXCLUDE]
    }
    // [END android_cars_apps_library_draw_maps_maps_sdk_view]
}

abstract class CarMapSession : Session(), SavedStateRegistryOwner

// [START android_cars_apps_library_draw_maps_maps_sdk_compose]
class MapsSdkComposeSurfaceCallback(
    private val session: CarMapSession
) : SurfaceCallback, DefaultLifecycleObserver {
    // [START_EXCLUDE]
    private val carContext: CarContext
        get() = session.carContext
    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: Presentation? = null
    private var composeView: ComposeView? = null
    private var cameraPositionState: CameraPositionState? = null
    private var surfaceWidth by mutableIntStateOf(0)
    private var surfaceHeight by mutableIntStateOf(0)
    private var visibleArea by mutableStateOf<Rect?>(null)
    private var isDarkMode by mutableStateOf(false)
    // [END_EXCLUDE]

    init {
        session.lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        // Android Automotive OS with Google built-in only supports the LATEST renderer.
        MapsInitializer.initialize(carContext, MapsInitializer.Renderer.LATEST, null)
        isDarkMode = carContext.isDarkMode
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(this)
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        val display = createVirtualDisplay(surfaceContainer) ?: return
        isDarkMode = carContext.isDarkMode
        val cameraState = CameraPositionState().also { cameraPositionState = it }

        presentation = Presentation(carContext, display.display).apply {
            window?.decorView?.apply {
                setViewTreeLifecycleOwner(session)
                setViewTreeSavedStateRegistryOwner(session)
            }
            setContentView(
                ComposeView(context).apply {
                    setViewTreeLifecycleOwner(session)
                    setViewTreeSavedStateRegistryOwner(session)
                    setContent { CarMapContent(cameraState) }
                }.also { composeView = it }
            )
            show()
        }
    }

    @Composable
    private fun CarMapContent(cameraPositionState: CameraPositionState) {
        val uiSettings = remember {
            MapUiSettings(
                mapToolbarEnabled = false,
                zoomControlsEnabled = false,
                compassEnabled = false,
                myLocationButtonEnabled = false
            )
        }

        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            uiSettings = uiSettings,
            contentPadding = rememberVisibleAreaPadding(),
            mapColorScheme = if (isDarkMode) {
                ComposeMapColorScheme.DARK
            } else {
                ComposeMapColorScheme.LIGHT
            }
        )
    }

    override fun onScroll(distanceX: Float, distanceY: Float) {
        cameraPositionState
            ?.takeIf { it.projection != null }
            ?.move(CameraUpdateFactory.scrollBy(distanceX, distanceY))
    }

    fun updateDarkMode() {
        isDarkMode = carContext.isDarkMode
    }

    // Handle onDestroy, onVisibleAreaChanged, onSurfaceDestroyed, onScale, and teardown
    // [START_EXCLUDE]
    override fun onDestroy(owner: LifecycleOwner) {
        tearDownSurface()
        session.lifecycle.removeObserver(this)
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        if (visibleArea.isEmpty) return
        this.visibleArea = visibleArea
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) = tearDownSurface()

    override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {
        val cameraState = cameraPositionState ?: return
        if (cameraState.projection == null || !scaleFactor.isFinite() || scaleFactor <= 0f) return
        val zoomDelta = log2(scaleFactor.toDouble()).toFloat()
        val update = if (focusX >= 0f && focusY >= 0f) {
            CameraUpdateFactory.zoomBy(zoomDelta, Point(focusX.toInt(), focusY.toInt()))
        } else {
            CameraUpdateFactory.zoomBy(zoomDelta)
        }
        cameraState.move(update)
    }

    @Composable
    private fun rememberVisibleAreaPadding(): PaddingValues {
        val density = LocalDensity.current
        val rect = visibleArea
        val width = surfaceWidth
        val height = surfaceHeight
        return remember(rect, width, height, density) {
            if (rect == null || rect.isEmpty || width == 0 || height == 0) {
                PaddingValues(0.dp)
            } else {
                with(density) {
                    PaddingValues.Absolute(
                        left = rect.left.coerceAtLeast(0).toDp(),
                        top = rect.top.coerceAtLeast(0).toDp(),
                        right = (width - rect.right).coerceAtLeast(0).toDp(),
                        bottom = (height - rect.bottom).coerceAtLeast(0).toDp()
                    )
                }
            }
        }
    }

    private fun createVirtualDisplay(surfaceContainer: SurfaceContainer): VirtualDisplay? {
        val surface = surfaceContainer.surface ?: return null
        if (surfaceContainer.width == 0 ||
            surfaceContainer.height == 0 ||
            surfaceContainer.dpi == 0
        ) {
            surface.release()
            return null
        }

        tearDownSurface()

        return carContext
            .getSystemService(DisplayManager::class.java)
            .createVirtualDisplay(
                VIRTUAL_DISPLAY_NAME,
                surfaceContainer.width,
                surfaceContainer.height,
                surfaceContainer.dpi,
                surface,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
            )
            ?.also {
                virtualDisplay = it
                surfaceWidth = surfaceContainer.width
                surfaceHeight = surfaceContainer.height
            }
            ?: run {
                surface.release()
                null
            }
    }

    private fun tearDownSurface() {
        cameraPositionState = null
        composeView?.disposeComposition()
        composeView = null
        presentation?.dismiss()
        presentation = null
        virtualDisplay?.release()
        virtualDisplay = null
        surfaceWidth = 0
        surfaceHeight = 0
        visibleArea = null
    }
    // [END_EXCLUDE]
}
// [END android_cars_apps_library_draw_maps_maps_sdk_compose]

private const val VIRTUAL_DISPLAY_NAME = "CarMapVirtualDisplay"
