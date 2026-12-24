package me.calebjones.spacelaunchnow.ui.spacestation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitView
import co.touchlab.kermit.Logger
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.pointed
import kotlinx.cinterop.get
import me.calebjones.spacelaunchnow.util.LatLng
import platform.CoreLocation.CLLocationCoordinate2D
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.Foundation.NSSelectorFromString
import platform.MapKit.MKCircle
import platform.MapKit.MKCircleRenderer
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKMapTypeSatellite
import platform.MapKit.MKMapView
import platform.MapKit.MKMapViewDelegateProtocol
import platform.MapKit.MKOverlayProtocol
import platform.MapKit.MKOverlayRenderer
import platform.MapKit.MKPinAnnotationView
import platform.MapKit.MKPointAnnotation
import platform.MapKit.MKPolyline
import platform.MapKit.MKPolylineRenderer
import platform.UIKit.UIColor
import platform.darwin.NSObject

/**
 * iOS implementation of IssMapView using Apple Maps (MKMapView).
 * 
 * Uses native MapKit framework directly via Kotlin/Native interop.
 * No additional SDK setup required - MapKit is built into iOS.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun IssMapView(
    currentPosition: LatLng?,
    orbitPath: List<LatLng>,
    modifier: Modifier,
    isInteractive: Boolean
) {
    val log = remember { Logger.withTag("IssMapView") }

    // Create the map delegate for polyline and circle rendering
    val mapDelegate = remember { IssMapViewDelegate() }

    // Overlay and camera state that lives as long as the map view
    val mapState = remember { IssMapState() }

    UIKitView(
        factory = {
            log.d { "Creating MKMapView" }
            MKMapView().apply {
                mapType = MKMapTypeSatellite
                delegate = mapDelegate
                pitchEnabled = false // Disable 3D tilt
            }
        },
        modifier = modifier,
        update = { mapView ->
            // Interaction settings follow the parameter
            mapView.scrollEnabled = isInteractive
            mapView.zoomEnabled = isInteractive
            mapView.rotateEnabled = isInteractive
            mapView.showsCompass = isInteractive

            // A tick moves the marker and the track. It never resets the region.
            mapState.sync(mapView, currentPosition, orbitPath, isInteractive, log)
        }
    )
}

/**
 * What the map currently shows, so a tick updates only what changed.
 * The ISS pin moves in place, the circle is swapped (an MKCircle cannot move),
 * and the orbit polylines are rebuilt only when the orbit path itself changes.
 */
@OptIn(ExperimentalForeignApi::class)
private class IssMapState {
    private val issAnnotation = MKPointAnnotation().apply { setTitle("ISS") }
    private var annotationAdded = false
    private var issCircle: MKCircle? = null
    private val polylines = mutableListOf<MKPolyline>()
    private var shownOrbitPath: List<LatLng>? = null
    private var shownPosition: LatLng? = null
    private var regionInitialized = false

    fun sync(
        mapView: MKMapView,
        position: LatLng?,
        orbitPath: List<LatLng>,
        isInteractive: Boolean,
        log: Logger
    ) {
        // Orbit first, so the ISS circle added after it renders on top
        if (orbitPath != shownOrbitPath) {
            polylines.forEach { mapView.removeOverlayCompat(it as MKOverlayProtocol) }
            polylines.clear()
            addOrbitPolylines(mapView, orbitPath, polylines, log)
            shownOrbitPath = orbitPath
            // The circle must be added again, above the new polylines
            shownPosition = null
        }

        if (position == null) {
            log.w { "No ISS position available" }
            return
        }
        // A recomposition without a new position changes nothing
        if (position == shownPosition) return
        shownPosition = position
        val coordinate = CLLocationCoordinate2DMake(position.latitude, position.longitude)

        issAnnotation.setCoordinate(coordinate)
        if (!annotationAdded) {
            mapView.addAnnotation(issAnnotation)
            annotationAdded = true
        }

        issCircle?.let { mapView.removeOverlayCompat(it as MKOverlayProtocol) }
        val circle = MKCircle.circleWithCenterCoordinate(
            coord = coordinate,
            radius = 100_000.0 // 100 km radius
        )
        issCircle = circle
        mapView.addOverlayCompat(circle as MKOverlayProtocol)

        if (!regionInitialized) {
            // First position: set the zoom once
            mapView.setRegion(
                MKCoordinateRegionMakeWithDistance(coordinate, 5_000_000.0, 5_000_000.0),
                animated = false
            )
            regionInitialized = true
        } else if (shouldRecenterOnTick(isInteractive)) {
            // Fixed map: follow the ISS and keep the current zoom
            mapView.setCenterCoordinate(coordinate, animated = true)
        }
    }
}

/**
 * Adds orbit polylines to the map, splitting at antimeridian crossings.
 * This prevents lines from wrapping around the entire map.
 */
@OptIn(ExperimentalForeignApi::class)
private fun addOrbitPolylines(
    mapView: MKMapView, 
    orbitPath: List<LatLng>, 
    polylineTracker: MutableList<MKPolyline>,
    log: Logger
) {
    if (orbitPath.isEmpty()) {
        log.w { "Orbit path is empty - no lines will be drawn" }
        return
    }
    
    log.d { "Processing orbit path with ${orbitPath.size} points" }
    
    // Split path into segments at antimeridian crossings
    val segments = mutableListOf<List<LatLng>>()
    var currentSegment = mutableListOf<LatLng>()
    
    for (i in orbitPath.indices) {
        val point = orbitPath[i]
        
        // Validate point
        if (point.latitude < -90 || point.latitude > 90 || 
            point.longitude < -180 || point.longitude > 180) {
            log.e { "Invalid point $i: lat=${point.latitude}, lon=${point.longitude}" }
            continue
        }
        
        currentSegment.add(point)
        
        // Check for antimeridian crossing
        if (i < orbitPath.size - 1) {
            val nextPoint = orbitPath[i + 1]
            
            // Detect antimeridian crossing: longitude signs are opposite and both are near ±180
            val crossesAntimeridian = (point.longitude > 90 && nextPoint.longitude < -90) ||
                                       (point.longitude < -90 && nextPoint.longitude > 90)
            
            if (crossesAntimeridian) {
                if (currentSegment.size >= 2) {
                    segments.add(currentSegment.toList())
                    log.d { "Breaking at antimeridian: point $i (${point.longitude}°) to point ${i+1} (${nextPoint.longitude}°)" }
                }
                currentSegment = mutableListOf()
            }
        }
    }
    
    // Add the last segment
    if (currentSegment.size >= 2) {
        segments.add(currentSegment)
    }
    
    log.i { "✓ Created ${segments.size} segments for drawing" }
    
    segments.forEachIndexed { index, segment ->
        memScoped {
            val coordinates = allocArray<CLLocationCoordinate2D>(segment.size)
            segment.forEachIndexed { idx, point ->
                coordinates[idx].latitude = point.latitude
                coordinates[idx].longitude = point.longitude
            }

            val polyline = MKPolyline.polylineWithCoordinates(
                coords = coordinates,
                count = segment.size.toULong()
            )

            mapView.addOverlayCompat(polyline as MKOverlayProtocol)
            polylineTracker.add(polyline)
            log.d { "Segment $index: ${segment.size} points added" }
        }
    }
}

private fun MKMapView.addOverlayCompat(overlay: MKOverlayProtocol) {
    performSelector(NSSelectorFromString("addOverlay:"), withObject = overlay)
}

private fun MKMapView.removeOverlayCompat(overlay: MKOverlayProtocol) {
    performSelector(NSSelectorFromString("removeOverlay:"), withObject = overlay)
}

/**
 * MKMapView delegate for customizing overlay rendering.
 * Renders orbit polylines with cyan color and ISS position circle with bright red fill.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IssMapViewDelegate : NSObject(), MKMapViewDelegateProtocol {
    
    override fun mapView(mapView: MKMapView, rendererForOverlay: MKOverlayProtocol): MKOverlayRenderer {
        val log = Logger.withTag("IssMapViewDelegate")
        
        return when (rendererForOverlay) {
            is MKPolyline -> {
                log.d { "Rendering polyline" }
                MKPolylineRenderer(polyline = rendererForOverlay).apply {
                    strokeColor = UIColor.cyanColor
                    lineWidth = 3.0
                }
            }
            is MKCircle -> {
                log.i { "Rendering ISS circle with dark red color" }
                MKCircleRenderer(circle = rendererForOverlay).apply {
                    // Dark red fill - RGB(139, 0, 0) = Dark Red
                    fillColor = UIColor(red = 139.0/255.0, green = 0.0, blue = 0.0, alpha = 1.0)
                    strokeColor = UIColor.whiteColor
                    lineWidth = 3.0
                }
            }
            else -> {
                log.w { "Rendering unknown overlay type: ${rendererForOverlay::class.simpleName}" }
                MKOverlayRenderer(overlay = rendererForOverlay)
            }
        }
    }
}
