package me.calebjones.spacelaunchnow.ui.schedule

import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.ui.preview.PreviewData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ScheduleListKeysTest {

    private fun launch(id: String): Launch = PreviewData.domainLaunchSpaceX.copy(id = id)

    @Test
    fun emptyListHasNoKeys() {
        assertEquals(emptyList(), scheduleRowKeys(emptyList()))
    }

    @Test
    fun distinctLaunchesKeyOnTheirId() {
        val keys = scheduleRowKeys(listOf(launch("a"), launch("b"), launch("c")))
        assertEquals(listOf("launch_a", "launch_b", "launch_c"), keys)
    }

    @Test
    fun keysFollowTheLaunchWhenTheListChanges() {
        // A launch added at the top must not change the key of the rows below it.
        val before = scheduleRowKeys(listOf(launch("a"), launch("b")))
        val after = scheduleRowKeys(listOf(launch("z"), launch("a"), launch("b")))
        assertEquals(before, after.drop(1))
    }

    @Test
    fun repeatedIdStaysUnique() {
        // Offset paging can return one launch on two pages when the data shifts between requests.
        // A repeated key crashes a lazy list, so every occurrence gets its own key.
        val keys = scheduleRowKeys(listOf(launch("a"), launch("b"), launch("a"), launch("a")))
        assertEquals(4, keys.toSet().size)
        assertEquals("launch_a", keys[0], "the first occurrence keeps the plain key")
    }

    @Test
    fun suffixedKeyNeverClashesWithARealId() {
        // The id "a#1" is what the repeat of "a" would get from a naive suffix.
        val keys = scheduleRowKeys(listOf(launch("a"), launch("a"), launch("a#1")))
        assertEquals(3, keys.toSet().size)
    }

    @Test
    fun launchKeysNeverClashWithOtherRowKeys() {
        val others = setOf(
            SCHEDULE_ERROR_KEY,
            SCHEDULE_LOADING_KEY,
            SCHEDULE_LOADING_MORE_KEY,
            SCHEDULE_EMPTY_KEY,
        )
        val keys = scheduleRowKeys(listOf(launch("error"), launch("loading"), launch("empty")))
        assertTrue(keys.none { it in others })
        assertEquals(others.size, others.toSet().size)
    }

    @Test
    fun adKeysNeverClashWithLaunchKeys() {
        assertTrue(scheduleRowKeys(listOf(launch("ad_banner_Upcoming_10"))).none { it.startsWith("ad_banner_") })
    }

    @Test
    fun contentTypesAreDistinct() {
        val types = listOf(
            SCHEDULE_CONTENT_TYPE_LAUNCH,
            SCHEDULE_CONTENT_TYPE_AD,
            SCHEDULE_CONTENT_TYPE_STATUS,
        )
        assertEquals(types.size, types.toSet().size)
        assertNotEquals(SCHEDULE_CONTENT_TYPE_LAUNCH, SCHEDULE_CONTENT_TYPE_STATUS)
    }

    @Test
    fun aFullPagedListHasUniqueKeys() {
        // 3 pages of 20, with the page boundary repeated and one launch on all three pages.
        val ids = (0 until 20).map { "p0_$it" } + listOf("p0_19", "dup") + (0 until 19).map { "p1_$it" } +
            listOf("dup") + (0 until 19).map { "p2_$it" }
        val keys = scheduleRowKeys(ids.map(::launch))
        assertEquals(ids.size, keys.size)
        assertEquals(ids.size, keys.toSet().size)
    }
}
