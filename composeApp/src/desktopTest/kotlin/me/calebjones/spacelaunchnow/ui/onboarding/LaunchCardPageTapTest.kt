package me.calebjones.spacelaunchnow.ui.onboarding

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import me.calebjones.spacelaunchnow.ui.onboarding.pages.LaunchCardPage
import me.calebjones.spacelaunchnow.ui.screens.ScreenFixtures
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import kotlin.test.Test

/**
 * Onboarding runs outside the nav graph, so no tap on its live launch card may navigate.
 * Taps every control on the card (Crashlytics df1ca25f: Explore threw IllegalStateException).
 */
@OptIn(ExperimentalTestApi::class)
class LaunchCardPageTapTest {

    // No remote images: the test must not reach the network.
    private val launch = ScreenFixtures.launch.copy(
        imageUrl = null,
        provider = ScreenFixtures.launch.provider.copy(socialLogo = null),
    )

    private fun onLaunchCardPage(block: ComposeUiTest.() -> Unit) =
        // Tall enough that the whole card is on screen and takes real taps.
        runDesktopComposeUiTest(width = 360, height = 1400) {
            setContent { SpaceLaunchNowPreviewTheme { LaunchCardPage(nextLaunch = launch) } }
            block()
            onNodeWithText("Explore").assertIsDisplayed()
        }

    @Test
    fun `tapping Explore stays on the page`() = onLaunchCardPage {
        onNodeWithText("Explore").assertIsDisplayed().performClick()
    }

    @Test
    fun `tapping Share stays on the page`() = onLaunchCardPage {
        onNodeWithText("Share").assertIsDisplayed().performClick()
    }

    @Test
    fun `tapping the status pill opens a dialog that closes`() = onLaunchCardPage {
        onNodeWithText(launch.status!!.name).assertIsDisplayed().performClick()
        onNodeWithText("OK").assertIsDisplayed().performClick()
        onNodeWithText("OK").assertDoesNotExist()
    }
}
