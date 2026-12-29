package spike

import kotlin.time.TimeSource

/**
 * Collects two series with no allocation per frame:
 *  - interval: time between two frame-clock callbacks (what the display sees; 16.7 ms at 60 Hz when smooth),
 *  - draw: time spent inside the globe's draw block (Canvas globe: the whole Skia/HWUI recording;
 *    MapLibre globe: only the camera call, since the map renders natively).
 * Neither is a GPU time. On a phone use `dumpsys gfxinfo` / Perfetto for the real frame time.
 */
class FrameMeter(private val capacity: Int = 3600, private val warmup: Int = 120) {
    private val intervals = LongArray(capacity)
    private val draws = LongArray(capacity)
    private var frames = 0
    private var drawCount = 0
    private var last = 0L

    fun onFrame(now: Long) {
        if (last != 0L) {
            frames++
            if (frames > warmup) intervals[(frames - warmup - 1) % capacity] = now - last
        }
        last = now
    }

    fun recordDraw(nanos: Long) {
        drawCount++
        if (drawCount > warmup) draws[(drawCount - warmup - 1) % capacity] = nanos
    }

    fun summary(label: String): String {
        val n = minOf(maxOf(frames - warmup, 0), capacity)
        if (n < 30) return "$label: warming up ($frames frames)"
        val iv = intervals.copyOf(n).also { it.sort() }
        val dn = minOf(maxOf(drawCount - warmup, 0), capacity)
        val dr = draws.copyOf(dn).also { it.sort() }
        fun ms(a: LongArray, p: Double) = if (a.isEmpty()) 0.0 else a[((a.size - 1) * p).toInt()] / 1e6
        fun f(x: Double) = ((x * 100).toInt() / 100.0).toString()
        val fps = 1000.0 / ms(iv, 0.5)
        return "$label n=$n interval p50=${f(ms(iv, .5))} p95=${f(ms(iv, .95))} p99=${f(ms(iv, .99))} ms (~${f(fps)} fps) | " +
            "draw p50=${f(ms(dr, .5))} p95=${f(ms(dr, .95))} p99=${f(ms(dr, .99))} ms"
    }

    companion object {
        fun mark() = TimeSource.Monotonic.markNow()
    }
}
