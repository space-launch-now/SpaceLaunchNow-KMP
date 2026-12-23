package me.calebjones.spacelaunchnow.ui.schedule

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.runComposeUiTest
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.ui.preview.PreviewData
import me.calebjones.spacelaunchnow.ui.testing.TestTags
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The schedule list with the real [launchRows] and a list that holds the same launch twice, which
 * offset paging can produce when the data shifts between two requests. A lazy list throws on a
 * repeated key, so the list must still compose.
 */
@OptIn(ExperimentalTestApi::class)
class ScheduleRowKeysUiTest {

    private fun launch(id: String): Launch = PreviewData.domainLaunchSpaceX.copy(id = id)

    private val withRepeats = listOf(launch("a"), launch("b"), launch("a"), launch("c"), launch("a"))

    @Test
    fun aRepeatedLaunchStillComposesEveryRow() = runComposeUiTest {
        setContent {
            SpaceLaunchNowPreviewTheme {
                LazyColumn(Modifier.fillMaxSize()) {
                    launchRows(withRepeats, scheduleRowKeys(withRepeats), 0, withRepeats.size) {}
                }
            }
        }
        assertEquals(withRepeats.size, onAllNodes(hasTestTag(TestTags.LAUNCH_LIST_ITEM)).fetchSemanticsNodes().size)
    }

    @Test
    fun rowsSplitByAnAdKeepTheirOwnKeys() = runComposeUiTest {
        setContent {
            SpaceLaunchNowPreviewTheme {
                LazyColumn(Modifier.fillMaxSize()) {
                    val keys = scheduleRowKeys(withRepeats)
                    launchRows(withRepeats, keys, 0, 2) {}
                    item(key = "ad_banner_Upcoming_2", contentType = SCHEDULE_CONTENT_TYPE_AD) {}
                    launchRows(withRepeats, keys, 2, withRepeats.size) {}
                }
            }
        }
        assertEquals(withRepeats.size, onAllNodes(hasTestTag(TestTags.LAUNCH_LIST_ITEM)).fetchSemanticsNodes().size)
    }

    /** The control: keying on the bare id, as the task first asked, crashes on the same list. */
    @Test
    fun theBareIdKeyCrashesOnTheSameList() {
        assertFailsWith<IllegalArgumentException> {
            runComposeUiTest {
                setContent {
                    SpaceLaunchNowPreviewTheme {
                        LazyColumn(Modifier.fillMaxSize()) {
                            launchRows(withRepeats, withRepeats.map { it.id }, 0, withRepeats.size) {}
                        }
                    }
                }
                waitForIdle()
            }
        }
    }
}
