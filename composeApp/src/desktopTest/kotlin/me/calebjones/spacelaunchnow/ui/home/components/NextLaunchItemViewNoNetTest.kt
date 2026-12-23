package me.calebjones.spacelaunchnow.ui.home.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import me.calebjones.spacelaunchnow.ui.screens.ScreenFixtures
import me.calebjones.spacelaunchnow.ui.testing.TestTags
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import kotlin.test.Test

/**
 * The Home hero card for a launch that has no NET yet. `Launch.net` is nullable, and the card used
 * to force-unwrap it, so a next launch with no date crashed Home (Tasks#2199).
 */
@OptIn(ExperimentalTestApi::class)
class NextLaunchItemViewNoNetTest {

    // No remote images: the test must not reach the network.
    private val noNet = ScreenFixtures.launch.copy(
        net = null,
        windowStart = null,
        windowEnd = null,
        imageUrl = null,
        provider = ScreenFixtures.launch.provider.copy(socialLogo = null),
    )

    @Test
    fun `a launch with no NET shows the card, its status and TBD instead of crashing`() =
        runDesktopComposeUiTest(width = 360, height = 1400) {
            setContent {
                SpaceLaunchNowPreviewTheme {
                    NextLaunchItemView(launch = noNet, onExplore = {})
                }
            }
            onNodeWithTag(TestTags.HOME_NEXT_LAUNCH_CARD).assertIsDisplayed()
            onNodeWithText(noNet.status!!.name).assertIsDisplayed()
            onNodeWithText("TBD").assertIsDisplayed()
        }
}
