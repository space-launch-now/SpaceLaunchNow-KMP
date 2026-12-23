package me.calebjones.spacelaunchnow.ui.newsevents

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import me.calebjones.spacelaunchnow.ui.viewmodel.NewsEventsTab
import me.calebjones.spacelaunchnow.ui.viewmodel.NewsEventsUiState
import kotlin.test.Test

/**
 * The News & Events tab row and the pager must agree after every swipe and tap.
 *
 * The state holder below acts like the view model: it stores the tab that
 * `onTabSelected` reports. A tap on a tab reports it and the screen scrolls the pager;
 * a swipe moves the pager and the screen must report the new tab.
 */
@OptIn(ExperimentalTestApi::class)
class NewsEventsTabSyncTest {

    private fun onNewsEvents(
        firstState: NewsEventsUiState = NewsEventsUiState(),
        block: ComposeUiTest.(setState: (NewsEventsUiState) -> Unit) -> Unit,
    ) = runDesktopComposeUiTest(width = 400, height = 800) {
        var uiState by mutableStateOf(firstState)
        setContent {
            SpaceLaunchNowPreviewTheme {
                NewsEventsContent(
                    uiState = uiState,
                    onTabSelected = { uiState = uiState.copy(selectedTab = it) },
                    onRefreshNews = {},
                    onRefreshEvents = {},
                    onLoadMoreNews = {},
                    onLoadMoreEvents = {},
                    onEventClick = {},
                    onArticleClick = {},
                    onSearchQueryChange = {},
                    onClearSearch = {},
                    onNewsSiteToggled = {},
                    onEventTypeToggled = {},
                    onClearFilters = {},
                )
            }
        }
        waitForIdle()
        block { uiState = it }
    }

    private fun ComposeUiTest.tab(tab: String): SemanticsNodeInteraction =
        onNode(hasText(tab) and isSelectable())

    private fun ComposeUiTest.swipeToEvents() {
        onRoot().performTouchInput { swipeLeft() }
        waitForIdle()
    }

    private fun ComposeUiTest.swipeToNews() {
        onRoot().performTouchInput { swipeRight() }
        waitForIdle()
    }

    private fun ComposeUiTest.assertTabRowShows(selected: String, other: String) {
        tab(selected).assertIsSelected()
        tab(other).assertIsNotSelected()
    }

    @Test
    fun `swipe to Events, tap News, swipe to Events again keeps the tab row in sync`() =
        onNewsEvents {
            swipeToEvents()
            assertTabRowShows(selected = "Events", other = "News")

            tab("News").performClick()
            waitForIdle()
            assertTabRowShows(selected = "News", other = "Events")

            swipeToEvents()
            assertTabRowShows(selected = "Events", other = "News")
        }

    @Test
    fun `swipe back to News after a deep link to Events keeps the tab row in sync`() =
        // "See All" on Home opens the screen on News and then switches the state to Events.
        onNewsEvents { setState ->
            setState(NewsEventsUiState(selectedTab = NewsEventsTab.EVENTS))
            waitForIdle()
            assertTabRowShows(selected = "Events", other = "News")

            swipeToNews()
            assertTabRowShows(selected = "News", other = "Events")
        }
}
