package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RewardedAdHandlerDesktopTest {

    @Test
    fun reportsNotMobileAtOnceWhenShown() = runComposeUiTest {
        val failures = mutableListOf<String>()
        setContent {
            RewardedAdHandler(shouldShow = true, onAdFailed = { failures += it })
        }
        waitForIdle()
        assertEquals(listOf("not_mobile"), failures)
    }

    @Test
    fun staysSilentWhenNotShown() = runComposeUiTest {
        val failures = mutableListOf<String>()
        setContent {
            RewardedAdHandler(shouldShow = false, onAdFailed = { failures += it })
        }
        waitForIdle()
        assertEquals(emptyList(), failures)
    }
}
