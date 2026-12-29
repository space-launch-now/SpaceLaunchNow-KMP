package spike

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Frame clock shared by the globe and the meter. Reading [nanos] inside a draw block invalidates only the draw. */
class SpikeClock {
    var nanos by mutableLongStateOf(0L)
    /** Seconds since the first frame. */
    var origin = 0L
    fun seconds(): Double = if (origin == 0L) 0.0 else (nanos - origin) / 1e9
}

/**
 * The whole spike screen: a full-screen globe, rotating on its own from the first frame (no input),
 * with a text line of frame statistics on top. [onReport] gets the same line (Android logs it).
 */
@Composable
fun SpikeApp(onReport: (String) -> Unit = {}) {
    val clock = remember { SpikeClock() }
    val meter = remember { FrameMeter() }
    var report by remember { mutableStateOf("warming up") }
    LaunchedEffect(Unit) {
        var lastReport = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (clock.origin == 0L) clock.origin = now
                clock.nanos = now
                meter.onFrame(now)
                if (now - lastReport > 2_000_000_000L) {
                    lastReport = now
                    report = meter.summary(GLOBE_LABEL)
                    onReport(report)
                }
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF05070D))) {
        SpikeGlobe(clock, meter, Modifier.fillMaxSize())
        BasicText(
            report,
            style = TextStyle(color = Color.White, fontSize = 11.sp),
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp),
        )
    }
}
