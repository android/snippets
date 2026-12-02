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

package com.example.cars.apps.library.buildfirstapp

import android.app.Presentation
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.text.Spannable
import android.text.SpannableString
import androidx.car.app.AppManager
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.HostException
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SessionInfo
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Distance
import androidx.car.app.model.DistanceSpan
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.car.app.validation.HostValidator
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.example.cars.R
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapColorScheme
import com.google.android.gms.maps.model.MarkerOptions
import kotlin.math.log2

data class Place(
    val id: Int,
    val name: String,
    val description: String,
    val distanceKm: Double,
    val latitude: Double,
    val longitude: Double
)

object PlacesRepository {
    private val places = listOf(
        Place(
            id = 1,
            name = "Golden Gate Park",
            description = "Urban park with gardens and trails",
            distanceKm = 2.4,
            latitude = 37.7694,
            longitude = -122.4862
        ),
        Place(
            id = 2,
            name = "Ferry Building",
            description = "Waterfront marketplace and transit hub",
            distanceKm = 5.1,
            latitude = 37.7955,
            longitude = -122.3937
        ),
        Place(
            id = 3,
            name = "Lands End Lookout",
            description = "Coastal trailhead with bay views",
            distanceKm = 6.8,
            latitude = 37.7803,
            longitude = -122.5117
        )
    )

    fun getPlaces(): List<Place> = places

    fun getPlace(placeId: Int): Place? = places.find { it.id == placeId }
}

// [START android_cars_apps_library_build_first_app_service_session]
class PlacesCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        return if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            // Define your own allowlist resource based on androidx.car.app's hosts_allowlist_sample.
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(R.array.hosts_allowlist)
                .build()
        }
    }

    override fun onCreateSession(sessionInfo: SessionInfo): Session {
        return PlacesSession()
    }
}

class PlacesSession : Session() {
    private val mapRenderer = CarMapRenderer(this)

    override fun onCreateScreen(intent: Intent): Screen {
        return MainScreen(carContext, mapRenderer)
    }

    override fun onCarConfigurationChanged(newConfiguration: Configuration) {
        mapRenderer.updateDarkMode()
    }
}
// [END android_cars_apps_library_build_first_app_service_session]

// [START android_cars_apps_library_build_first_app_map_renderer]
class CarMapRenderer(
    private val session: Session
) : SurfaceCallback, DefaultLifecycleObserver {
    private val carContext: CarContext
        get() = session.carContext
    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: Presentation? = null
    private var mapView: MapView? = null
    private var googleMap: GoogleMap? = null
    private var surfaceWidth: Int = 0
    private var surfaceHeight: Int = 0
    private var visibleArea: Rect? = null
    private var currentPlaces: List<Place> = emptyList()
    private var focusedPlace: Place? = null

    init {
        session.lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        // Android Automotive OS with Google built-in only supports the LATEST renderer.
        MapsInitializer.initialize(carContext, MapsInitializer.Renderer.LATEST, null)
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(this)
    }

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

    override fun onDestroy(owner: LifecycleOwner) {
        tearDownSurface()
        session.lifecycle.removeObserver(this)
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        val surface = surfaceContainer.surface ?: return
        if (surfaceContainer.width == 0 ||
            surfaceContainer.height == 0 ||
            surfaceContainer.dpi == 0
        ) {
            surface.release()
            return
        }

        tearDownSurface()
        surfaceWidth = surfaceContainer.width
        surfaceHeight = surfaceContainer.height

        val display = carContext
            .getSystemService(DisplayManager::class.java)
            .createVirtualDisplay(
                VIRTUAL_DISPLAY_NAME,
                surfaceContainer.width,
                surfaceContainer.height,
                surfaceContainer.dpi,
                surface,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
            )
        if (display == null) {
            surface.release()
            return
        }
        virtualDisplay = display

        val presentationWindow = Presentation(carContext, display.display)
        val newMapView = MapView(presentationWindow.context, GoogleMapOptions()).apply {
            onCreate(null)
            if (session.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                onStart()
            }
            if (session.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                onResume()
            }
        }
        mapView = newMapView

        presentationWindow.setContentView(newMapView)
        presentationWindow.show()
        presentation = presentationWindow

        newMapView.getMapAsync { map ->
            if (mapView !== newMapView) return@getMapAsync
            googleMap = map
            map.uiSettings.apply {
                isMapToolbarEnabled = false
                isZoomControlsEnabled = false
                isCompassEnabled = false
                isMyLocationButtonEnabled = false
            }
            updateDarkMode()
            applyVisibleAreaPadding()
            renderMapState()
        }
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        if (visibleArea.isEmpty) return
        val isInitialVisibleArea = this.visibleArea == null
        this.visibleArea = visibleArea
        applyVisibleAreaPadding()
        if (isInitialVisibleArea) {
            updateCamera()
        }
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        tearDownSurface()
    }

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

    fun showPlaces(places: List<Place>) {
        currentPlaces = places
        focusedPlace = null
        renderMapState()
    }

    fun focusPlace(place: Place) {
        focusedPlace = place
        if (currentPlaces.none { it.id == place.id }) {
            currentPlaces = listOf(place)
        }
        renderMapState()
    }

    fun zoomIn() {
        googleMap?.animateCamera(CameraUpdateFactory.zoomIn())
    }

    fun zoomOut() {
        googleMap?.animateCamera(CameraUpdateFactory.zoomOut())
    }

    fun updateDarkMode() {
        googleMap?.mapColorScheme = if (carContext.isDarkMode) {
            MapColorScheme.DARK
        } else {
            MapColorScheme.LIGHT
        }
    }

    private fun renderMapState() {
        val map = googleMap ?: return
        map.clear()
        currentPlaces.forEach { place ->
            map.addMarker(
                MarkerOptions()
                    .position(LatLng(place.latitude, place.longitude))
                    .title(place.name)
            )
        }
        updateCamera()
    }

    private fun updateCamera() {
        val map = googleMap ?: return
        val targetPlace = focusedPlace
        if (targetPlace != null) {
            map.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(targetPlace.latitude, targetPlace.longitude),
                    DETAIL_ZOOM
                )
            )
            return
        }

        if (currentPlaces.isEmpty()) return
        if (currentPlaces.size == 1) {
            val onlyPlace = currentPlaces.first()
            map.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(onlyPlace.latitude, onlyPlace.longitude),
                    DETAIL_ZOOM
                )
            )
            return
        }

        if (surfaceWidth <= 0 || surfaceHeight <= 0) return

        // Maps SDK subtracts existing setPadding() insets from the width and height passed
        // to newLatLngBounds(), so pass the full unpadded surface dimensions here.
        val rect = visibleArea
        val leftInset = rect?.left?.coerceAtLeast(0) ?: 0
        val topInset = rect?.top?.coerceAtLeast(0) ?: 0
        val rightInset = rect?.let { (surfaceWidth - it.right).coerceAtLeast(0) } ?: 0
        val bottomInset = rect?.let { (surfaceHeight - it.bottom).coerceAtLeast(0) } ?: 0
        val paddedWidth = surfaceWidth - leftInset - rightInset
        val paddedHeight = surfaceHeight - topInset - bottomInset
        if (paddedWidth < 2 || paddedHeight < 2) return

        val bounds = LatLngBounds.Builder().apply {
            currentPlaces.forEach { include(LatLng(it.latitude, it.longitude)) }
        }.build()
        val paddingPx = (minOf(paddedWidth, paddedHeight) / BOUNDS_PADDING_DIVISOR)
            .coerceAtMost(MAX_BOUNDS_PADDING_PX)
        map.moveCamera(
            CameraUpdateFactory.newLatLngBounds(bounds, surfaceWidth, surfaceHeight, paddingPx)
        )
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

    companion object {
        private const val VIRTUAL_DISPLAY_NAME = "CarMapVirtualDisplay"
        private const val DETAIL_ZOOM = 15f
        private const val BOUNDS_PADDING_DIVISOR = 8
        private const val MAX_BOUNDS_PADDING_PX = 64
    }
}
// [END android_cars_apps_library_build_first_app_map_renderer]

// [START android_cars_apps_library_build_first_app_main_screen]
class MainScreen(
    carContext: CarContext,
    private val mapRenderer: CarMapRenderer
) : Screen(carContext) {

    private val places = PlacesRepository.getPlaces()

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                mapRenderer.showPlaces(places)
            }

            override fun onDestroy(owner: LifecycleOwner) {
                lifecycle.removeObserver(this)
            }
        })
    }

    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()
        places.forEach { place ->
            val distanceSpan = DistanceSpan.create(
                Distance.create(place.distanceKm, Distance.UNIT_KILOMETERS)
            )
            val description = SpannableString("  \u00b7 ${place.description}").apply {
                setSpan(distanceSpan, 0, 1, Spannable.SPAN_INCLUSIVE_INCLUSIVE)
            }
            listBuilder.addItem(
                Row.Builder()
                    .setTitle(place.name)
                    .addText(description)
                    .setOnClickListener {
                        screenManager.push(DetailScreen(carContext, place.id, mapRenderer))
                    }
                    .build()
            )
        }

        val listTemplate = ListTemplate.Builder()
            .setHeader(
                Header.Builder()
                    .setTitle("Places")
                    .setStartHeaderAction(Action.APP_ICON)
                    .build()
            )
            .setSingleList(listBuilder.build())
            .build()

        val mapController = MapController.Builder()
            .setMapActionStrip(createMapActionStrip(carContext, mapRenderer))
            .build()

        return MapWithContentTemplate.Builder()
            .setMapController(mapController)
            .setContentTemplate(listTemplate)
            .build()
    }
}
// [END android_cars_apps_library_build_first_app_main_screen]

// [START android_cars_apps_library_build_first_app_detail_screen]
class DetailScreen(
    carContext: CarContext,
    private val placeId: Int,
    private val mapRenderer: CarMapRenderer
) : Screen(carContext) {

    private var isBookmarked = false

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                PlacesRepository.getPlace(placeId)?.let { mapRenderer.focusPlace(it) }
            }

            override fun onDestroy(owner: LifecycleOwner) {
                lifecycle.removeObserver(this)
            }
        })
    }

    override fun onGetTemplate(): Template {
        val place = PlacesRepository.getPlace(placeId)
            ?: return MessageTemplate.Builder("Place not found")
                .setHeader(
                    Header.Builder()
                        .setTitle("Details")
                        .setStartHeaderAction(Action.BACK)
                        .build()
                )
                .build()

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

        val bookmarkIcon = if (isBookmarked) {
            R.drawable.ic_bookmark
        } else {
            R.drawable.ic_bookmark_border
        }

        val bookmarkAction = Action.Builder()
            .setIcon(
                CarIcon.Builder(
                    IconCompat.createWithResource(carContext, bookmarkIcon)
                ).build()
            )
            .setOnClickListener {
                isBookmarked = !isBookmarked
                invalidate()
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
                    .addEndHeaderAction(bookmarkAction)
                    .build()
            )
            .build()

        val mapController = MapController.Builder()
            .setMapActionStrip(createMapActionStrip(carContext, mapRenderer))
            .build()

        return MapWithContentTemplate.Builder()
            .setMapController(mapController)
            .setContentTemplate(paneTemplate)
            .build()
    }
}
// [END android_cars_apps_library_build_first_app_detail_screen]

// [START android_cars_apps_library_build_first_app_map_action_strip]
fun createMapActionStrip(
    carContext: CarContext,
    mapRenderer: CarMapRenderer
): ActionStrip {
    return ActionStrip.Builder()
        // Include Action.PAN so touch scroll and pinch-to-zoom gestures reach SurfaceCallback.
        .addAction(Action.PAN)
        .addAction(
            Action.Builder()
                .setIcon(
                    CarIcon.Builder(
                        IconCompat.createWithResource(carContext, R.drawable.ic_add)
                    ).build()
                )
                .setOnClickListener { mapRenderer.zoomIn() }
                .build()
        )
        .addAction(
            Action.Builder()
                .setIcon(
                    CarIcon.Builder(
                        IconCompat.createWithResource(carContext, R.drawable.ic_remove)
                    ).build()
                )
                .setOnClickListener { mapRenderer.zoomOut() }
                .build()
        )
        .build()
}
// [END android_cars_apps_library_build_first_app_map_action_strip]
