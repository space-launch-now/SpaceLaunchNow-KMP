package spike

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import spike.res.Res

const val GLOBE_LABEL = "A canvas globe"

/** Option A: our own orthographic globe drawn with Compose `Canvas` in commonMain. 110m land, graticule, 40-point path, marker. */
@Composable
fun SpikeGlobe(clock: SpikeClock, meter: FrameMeter, modifier: Modifier) {
    var land by remember { mutableStateOf<Land?>(null) }
    LaunchedEffect(Unit) { land = Land.parse(Res.readBytes("files/land110.bin")) }
    val l = land ?: return
    val renderer = remember(l) { CanvasGlobe(l) }
    Canvas(modifier) {
        val mark = FrameMeter.mark()
        renderer.draw(this, clock.seconds())
        meter.recordDraw(mark.elapsedNow().inWholeNanoseconds)
    }
}

/** Unit vectors in the earth frame; per frame only one rotation and a projection per point, no trig, no allocation. */
private class Pts(lat: FloatArray, lon: FloatArray) {
    val n = lat.size
    val a = FloatArray(n) // cos(lat) cos(lon)
    val b = FloatArray(n) // cos(lat) sin(lon)
    val c = FloatArray(n) // sin(lat)
    init {
        val d = (PI / 180.0)
        for (i in 0 until n) {
            val p = lat[i] * d; val q = lon[i] * d
            a[i] = (cos(p) * cos(q)).toFloat(); b[i] = (cos(p) * sin(q)).toFloat(); c[i] = sin(p).toFloat()
        }
    }
}

private const val MAX_RUNS = 32
private const val TWO_PI = (2 * PI).toFloat()

private class CanvasGlobe(private val land: Land) {
    private val landPts = Pts(land.lat, land.lon)
    private val pathPts = Pts(
        FloatArray(FlightPath.COUNT) { FlightPath.lat(it).toFloat() },
        FloatArray(FlightPath.COUNT) { FlightPath.lon(it).toFloat() },
    )
    private val gratStart: IntArray
    private val gratPts: Pts
    init {
        val la = ArrayList<Float>(); val lo = ArrayList<Float>(); val starts = ArrayList<Int>()
        var lon = -180
        while (lon < 180) { // meridians every 30 degrees
            starts.add(la.size)
            var lat = -90
            while (lat <= 90) { la.add(lat.toFloat()); lo.add(lon.toFloat()); lat += 5 }
            lon += 30
        }
        for (lat in -60..60 step 30) { // parallels
            starts.add(la.size)
            var lo2 = -180
            while (lo2 <= 180) { la.add(lat.toFloat()); lo.add(lo2.toFloat()); lo2 += 5 }
        }
        starts.add(la.size)
        gratStart = starts.toIntArray()
        gratPts = Pts(la.toFloatArray(), lo.toFloatArray())
    }

    private val landPath = Path()
    private val gratPath = Path()
    private val flightPath = Path()
    private val runEnX = FloatArray(MAX_RUNS); private val runEnY = FloatArray(MAX_RUNS); private val runEnAng = FloatArray(MAX_RUNS)
    private val runExX = FloatArray(MAX_RUNS); private val runExY = FloatArray(MAX_RUNS); private val runExAng = FloatArray(MAX_RUNS)
    private val runFirst = IntArray(MAX_RUNS); private val runLen = IntArray(MAX_RUNS); private val runNext = IntArray(MAX_RUNS)
    private val runDone = BooleanArray(MAX_RUNS)
    private val ex = FloatArray(landPts.n)
    private val ey = FloatArray(landPts.n)
    private val ez = FloatArray(landPts.n)
    private val oceanColor = Color(0xFF0B2545)
    private val landColor = Color(0xFF2E6B4A)
    private val limbColor = Color(0x553D8BFF)
    private val gratColor = Color(0x22FFFFFF)
    private val flightColor = Color(0xFFFF8A3D)

    /** Clockwise limb arc from angle [from] to [to] (Natural Earth exterior rings run clockwise, so the land is on the right). */
    private fun limbArc(cx: Float, cy: Float, r: Float, from: Float, to: Float) {
        var sweep = from - to
        if (sweep < 0f) sweep += (2 * PI).toFloat()
        val steps = (sweep / 0.2f).toInt() + 1
        for (k in 1..steps) {
            val a = from - sweep * k / steps
            landPath.lineTo(cx + r * cos(a), cy - r * sin(a))
        }
    }

    fun draw(scope: DrawScope, seconds: Double) = with(scope) {
        val cx = size.width / 2f; val cy = size.height / 2f
        val r = min(size.width, size.height) * 0.46f
        val lon0 = FlightPath.cameraLon(seconds) * PI / 180.0
        val lat0 = FlightPath.CAMERA_LAT * PI / 180.0
        val sl = sin(lon0).toFloat(); val cl = cos(lon0).toFloat()
        val sp = sin(lat0).toFloat(); val cp = cos(lat0).toFloat()

        drawCircle(oceanColor, r, Offset(cx, cy))

        // graticule: only the front half
        gratPath.reset()
        val gp = gratPts
        for (s in 0 until gratStart.size - 1) {
            var pen = false
            for (i in gratStart[s] until gratStart[s + 1]) {
                val x = gp.b[i] * cl - gp.a[i] * sl
                val z = sp * gp.c[i] + cp * (gp.a[i] * cl + gp.b[i] * sl)
                if (z >= 0f) {
                    val y = cp * gp.c[i] - sp * (gp.a[i] * cl + gp.b[i] * sl)
                    val px = cx + r * x; val py = cy - r * y
                    if (pen) gratPath.lineTo(px, py) else { gratPath.moveTo(px, py); pen = true }
                } else pen = false
            }
        }
        drawPath(gratPath, gratColor, style = Stroke(width = 1f))

        // land: rings are clipped at the horizon (z = 0); the gap between a horizon exit and the next entry is closed along the limb
        landPath.reset()
        val p = landPts
        for (ring in 0 until land.rings) {
            val s = land.ringStart[ring]; val e = land.ringStart[ring + 1]
            val len = e - s
            var front = 0
            var entry = -1
            for (i in s until e) {
                val ca = p.a[i] * cl + p.b[i] * sl
                ex[i] = p.b[i] * cl - p.a[i] * sl
                ey[i] = cp * p.c[i] - sp * ca
                ez[i] = sp * p.c[i] + cp * ca
            }
            for (i in s until e) {
                if (ez[i] >= 0f) {
                    front++
                    val prev = if (i == s) e - 1 else i - 1
                    if (ez[prev] < 0f) entry = i
                }
            }
            if (front == 0) continue
            if (front == len) {
                landPath.moveTo(cx + r * ex[s], cy - r * ey[s])
                for (i in s + 1 until e) landPath.lineTo(cx + r * ex[i], cy - r * ey[i])
                landPath.close()
                continue
            }
            // runs of visible points, each with its horizon entry and exit; pair every exit with the next entry clockwise along the limb
            var runs = 0
            var inRun = false
            for (step in 0 until len) {
                val i = s + (entry - s + step) % len
                val prev = if (i == s) e - 1 else i - 1
                val inFront = ez[i] >= 0f
                if (inFront != (ez[prev] >= 0f)) {
                    val t = ez[prev] / (ez[prev] - ez[i])
                    var px = ex[prev] + t * (ex[i] - ex[prev])
                    var py = ey[prev] + t * (ey[i] - ey[prev])
                    val l = sqrt(px * px + py * py)
                    if (l > 1e-6f) { px /= l; py /= l }
                    if (inFront) {
                        if (runs == MAX_RUNS) break
                        runEnX[runs] = px; runEnY[runs] = py; runEnAng[runs] = atan2(py, px)
                        runFirst[runs] = i; runLen[runs] = 0; inRun = true
                    } else if (inRun) {
                        runExX[runs] = px; runExY[runs] = py; runExAng[runs] = atan2(py, px)
                        runs++; inRun = false
                    }
                }
                if (inFront && inRun) runLen[runs]++
            }
            if (inRun) runs++ // cannot happen with an entry start, kept for safety
            for (a in 0 until runs) {
                var best = a; var bestSweep = Float.MAX_VALUE
                for (q in 0 until runs) {
                    var sw = runExAng[a] - runEnAng[q]
                    if (sw < 0f) sw += TWO_PI
                    if (sw < bestSweep) { bestSweep = sw; best = q }
                }
                runNext[a] = best; runDone[a] = false
            }
            for (a0 in 0 until runs) {
                if (runDone[a0]) continue
                var a = a0
                landPath.moveTo(cx + r * runEnX[a], cy - r * runEnY[a])
                do {
                    runDone[a] = true
                    for (k in 0 until runLen[a]) {
                        val i = s + (runFirst[a] - s + k) % len
                        landPath.lineTo(cx + r * ex[i], cy - r * ey[i])
                    }
                    landPath.lineTo(cx + r * runExX[a], cy - r * runExY[a])
                    val n = runNext[a]
                    limbArc(cx, cy, r, runExAng[a], runEnAng[n])
                    a = n
                } while (a != a0 && !runDone[a])
                landPath.close()
            }
        }
        drawPath(landPath, landColor)
        drawCircle(limbColor, r, Offset(cx, cy), style = Stroke(width = 3f))

        // flight path: grows over 10 s, holds 2 s, loops
        val prog = ((seconds % 12.0) / 10.0).coerceAtMost(1.0)
        val upTo = prog * (FlightPath.COUNT - 1)
        val whole = upTo.toInt()
        flightPath.reset()
        var pen = false
        var mx = 0f; var my = 0f; var mVisible = false
        val q = pathPts
        for (i in 0..whole) {
            val x = q.b[i] * cl - q.a[i] * sl
            val z = sp * q.c[i] + cp * (q.a[i] * cl + q.b[i] * sl)
            if (z >= 0f) {
                val y = cp * q.c[i] - sp * (q.a[i] * cl + q.b[i] * sl)
                val px = cx + r * x; val py = cy - r * y
                if (pen) flightPath.lineTo(px, py) else { flightPath.moveTo(px, py); pen = true }
                mx = px; my = py; mVisible = true
            } else { pen = false; mVisible = false }
        }
        drawPath(flightPath, flightColor, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (mVisible) {
            drawCircle(Color.White, 9f, Offset(mx, my))
            drawCircle(flightColor, 6f, Offset(mx, my))
        }
    }
}
