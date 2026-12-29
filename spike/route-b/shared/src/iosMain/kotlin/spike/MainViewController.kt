package spike

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** The framework's entry point. Without it the linker strips the whole app out of a dynamic framework and the size delta reads 0. */
fun spikeViewController(): UIViewController = ComposeUIViewController { SpikeApp() }
