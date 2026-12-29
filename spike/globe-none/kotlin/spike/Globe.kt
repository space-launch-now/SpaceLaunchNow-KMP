package spike

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

const val GLOBE_LABEL = "baseline (no globe)"

/** Baseline for the size delta: same app, same frame meter, no globe. */
@Composable
fun SpikeGlobe(clock: SpikeClock, meter: FrameMeter, modifier: Modifier) {
    Canvas(modifier) {
        val t = clock.nanos
        if (t < 0) drawContext.canvas // read the clock so the loop stays comparable
    }
}
