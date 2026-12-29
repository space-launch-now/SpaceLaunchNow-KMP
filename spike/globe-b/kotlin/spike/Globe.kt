package spike

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position
import spike.res.Res

const val GLOBE_LABEL = "B maplibre globe"

/**
 * Option B: MapLibre Compose 0.22.0 with `projection: globe`, an inline style (110m land GeoJSON and the 40-point path), no tiles.
 * The camera center is moved every frame, so the globe turns like option A. The map renders natively, so the
 * meter's "draw" series here times only the camera call.
 */
@Composable
fun SpikeGlobe(clock: SpikeClock, meter: FrameMeter, modifier: Modifier) {
    var style by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { style = buildStyle(Res.readBytes("files/land110.geojson").decodeToString()) }
    val json = style ?: return
    val state = rememberMapState(
        baseStyle = BaseStyle.Json(json),
        initialCameraPosition = CameraPosition(center = Position(FlightPath.cameraLon(0.0), FlightPath.CAMERA_LAT), zoom = 1.0),
    )
    LaunchedEffect(state) {
        while (true) {
            withFrameNanos {
                val mark = FrameMeter.mark()
                state.moveCamera(CameraUpdate(center = Position(FlightPath.cameraLon(clock.seconds()), FlightPath.CAMERA_LAT)))
                meter.recordDraw(mark.elapsedNow().inWholeNanoseconds)
            }
        }
    }
    MaplibreMap(modifier = modifier, state = state, overlay = {})
}

private fun buildStyle(landGeoJson: String): String {
    val coords = (0 until FlightPath.COUNT).joinToString(",") { "[${FlightPath.lon(it)},${FlightPath.lat(it)}]" }
    return """{"version":8,"projection":{"type":"globe"},
"sources":{"land":{"type":"geojson","data":$landGeoJson},
"path":{"type":"geojson","data":{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[$coords]}}}},
"layers":[{"id":"bg","type":"background","paint":{"background-color":"#0B2545"}},
{"id":"land","type":"fill","source":"land","paint":{"fill-color":"#2E6B4A"}},
{"id":"path","type":"line","source":"path","paint":{"line-color":"#FF8A3D","line-width":3}}]}"""
}
