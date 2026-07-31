package com.example.ui.components

import android.graphics.Color
import android.graphics.Paint
import android.preference.PreferenceManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

@Composable
fun OsmMapView(
    modifier: Modifier = Modifier,
    userLatitude: Double?,
    userLongitude: Double?,
    selectedLatitude: Double?,
    selectedLongitude: Double?,
    radiusMeters: Double,
    onLocationSelected: (lat: Double, lng: Double) -> Unit
) {
    val context = LocalContext.current

    // Set configuration for osmdroid
    remember {
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context))
        Configuration.getInstance().userAgentValue = context.packageName
    }

    val mapView = remember {
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(17.0)

            val initialLat = userLatitude ?: -23.550520
            val initialLng = userLongitude ?: -46.633308
            controller.setCenter(GeoPoint(initialLat, initialLng))
        }
    }

    DisposableEffect(mapView) {
        onDispose {
            mapView.onDetach()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            update = { map ->
                map.overlays.clear()

                // Add tap overlay
                val mapEventsReceiver = object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                        p?.let {
                            onLocationSelected(it.latitude, it.longitude)
                        }
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint?): Boolean {
                        return false
                    }
                }
                map.overlays.add(MapEventsOverlay(mapEventsReceiver))

                // User current location marker
                if (userLatitude != null && userLongitude != null) {
                    val userPoint = GeoPoint(userLatitude, userLongitude)
                    val userMarker = Marker(map).apply {
                        position = userPoint
                        title = "Sua Localização"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(userMarker)
                }

                // Selected Obra location marker + Radius circle
                if (selectedLatitude != null && selectedLongitude != null) {
                    val obraPoint = GeoPoint(selectedLatitude, selectedLongitude)

                    // Marker
                    val obraMarker = Marker(map).apply {
                        position = obraPoint
                        title = "Ponto da Obra"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(obraMarker)

                    // Radius circle
                    val polygonPoints = Polygon.pointsAsCircle(obraPoint, radiusMeters)
                    val circle = Polygon(map).apply {
                        points = polygonPoints
                        fillPaint.color = Color.argb(60, 245, 158, 11) // Warm orange semi-transparent
                        fillPaint.style = Paint.Style.FILL
                        outlinePaint.color = Color.rgb(217, 119, 6)
                        outlinePaint.strokeWidth = 4f
                    }
                    map.overlays.add(circle)
                }

                map.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Floating button to center on user location
        if (userLatitude != null && userLongitude != null) {
            FloatingActionButton(
                onClick = {
                    mapView.controller.setZoom(17.5)
                    mapView.controller.animateTo(GeoPoint(userLatitude, userLongitude))
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Minha Localização"
                )
            }
        }
    }
}
