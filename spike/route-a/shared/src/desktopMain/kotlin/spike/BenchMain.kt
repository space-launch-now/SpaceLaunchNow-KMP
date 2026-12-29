package spike

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import org.jetbrains.skia.EncodedImageFormat

/**
 * Headless frame cost of the Canvas globe on the JVM: Skia CPU raster at phone size (1080 x 2400, density 2.75).
 * Not a phone number. It is an upper bound on the draw work (CPU raster, no GPU) on this PC's CPU.
 * args: <out dir> [frames]
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main(args: Array<String>) {
    val out = File(args.getOrElse(0) { "build/bench" }).also { it.mkdirs() }
    val frames = args.getOrNull(1)?.toInt() ?: 1800
    val meterLine = StringBuilder()
    val scene = ImageComposeScene(width = 1080, height = 2400, density = Density(2.75f)) {
        SpikeApp(onReport = { meterLine.setLength(0); meterLine.append(it) })
    }
    val step = 16_666_667L
    var t = 1_000_000_000L
    // Warm up with real sleeps so the land file loads and the JIT settles.
    repeat(400) { scene.render(t); t += step; Thread.sleep(10) }
    val wall = LongArray(frames)
    for (i in 0 until frames) {
        val s = System.nanoTime()
        scene.render(t)
        wall[i] = System.nanoTime() - s
        t += step
        if (i == 0 || i == frames / 2) {
            val img = scene.render(t)
            File(out, "frame-$i.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            t += step
        }
    }
    wall.sort()
    fun ms(p: Double) = wall[((wall.size - 1) * p).toInt()] / 1e6
    println("RESULT frames=$frames render() wall ms: p50=%.2f p95=%.2f p99=%.2f max=%.2f".format(ms(.5), ms(.95), ms(.99), wall.last() / 1e6))
    println("METER ${meterLine}")
    scene.close()
}
