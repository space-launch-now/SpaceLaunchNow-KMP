package me.calebjones.spacelaunchnow.ui.compose

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import kotlinx.datetime.Instant
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import java.util.TimeZone
import kotlin.test.Test

/** The sky strip's clock (Tasks#1821): the pad's, named in the header when it differs from the user's. */
@OptIn(ExperimentalTestApi::class)
class LaunchWindowSkyStripTest {
    // NROL-53 at Vandenberg: 14:00 UTC is 9:00 AM in New York and 6:00 AM at the pad.
    private val open = Instant.parse("2026-12-10T14:00:00Z")
    private val close = Instant.parse("2026-12-10T15:20:00Z")

    private fun onNewYorkPhone(block: () -> Unit) {
        val previous = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        try { block() } finally { TimeZone.setDefault(previous) }
    }

    @Test
    fun aPadInAnotherZoneShowsItsClockAndNamesIt() = onNewYorkPhone {
        runComposeUiTest {
            setContent {
                SpaceLaunchNowPreviewTheme {
                    LaunchWindowSkyStrip(open, close, open, 34.632, -120.611, "America/Los_Angeles")
                }
            }
            onNodeWithText("pad time (PST)", substring = true, useUnmergedTree = true).assertExists()
            onNodeWithText("6:00", substring = true, useUnmergedTree = true).assertExists()
            onNodeWithText("9:00", substring = true, useUnmergedTree = true).assertDoesNotExist()
        }
    }

    @Test
    fun aPadOnTheUsersClockNamesNoZone() = onNewYorkPhone {
        runComposeUiTest {
            setContent {
                SpaceLaunchNowPreviewTheme {
                    LaunchWindowSkyStrip(open, close, open, 28.5623, -80.5774, "America/New_York")
                }
            }
            onNodeWithText("pad time", substring = true, useUnmergedTree = true).assertDoesNotExist()
            onNodeWithText("9:00", substring = true, useUnmergedTree = true).assertExists()
        }
    }
}
