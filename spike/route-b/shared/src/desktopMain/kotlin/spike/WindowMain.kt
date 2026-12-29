package spike

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Robot
import java.io.File
import javax.imageio.ImageIO
import kotlinx.coroutines.delay
import org.maplibre.compose.map.ProvideDesktopMapPresentationHost
import org.maplibre.compose.map.rememberDesktopAwtMapPresentationHost

/** Opens the MapLibre globe in a window for [seconds], prints the meter line, saves a screenshot of the window, exits. args: <out dir> [seconds] */
fun main(args: Array<String>) = application {
    val out = File(args.getOrElse(0) { "build/bench" }).also { it.mkdirs() }
    val seconds = args.getOrNull(1)?.toLong() ?: 25
    Window(onCloseRequest = ::exitApplication, title = "globe spike B", state = rememberWindowState(size = DpSize(540.dp, 1100.dp))) {
        var last = ""
        LaunchedEffect(Unit) { window.isAlwaysOnTop = true; window.toFront() }
        ProvideDesktopMapPresentationHost(rememberDesktopAwtMapPresentationHost(window)) {
            SpikeApp(onReport = { last = it; println(it) })
        }
        LaunchedEffect(Unit) {
            delay(seconds * 1000 - 3000)
            // The window is always on top, so the capture holds only this window. Crop the frame off.
            val ins = window.insets
            val b = window.bounds
            val r = java.awt.Rectangle(b.x + ins.left, b.y + ins.top, b.width - ins.left - ins.right, b.height - ins.top - ins.bottom)
            ImageIO.write(Robot().createScreenCapture(r), "png", File(out, "b-window.png"))
            delay(3000)
            println("FINAL $last")
            exitApplication()
        }
    }
}
