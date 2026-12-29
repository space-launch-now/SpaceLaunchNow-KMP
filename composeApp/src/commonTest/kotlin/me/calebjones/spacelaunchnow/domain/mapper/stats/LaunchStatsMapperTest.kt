package me.calebjones.spacelaunchnow.domain.mapper.stats

import kotlinx.serialization.json.Json
import me.calebjones.spacelaunchnow.api.stats.LaunchStatsDto
import me.calebjones.spacelaunchnow.api.stats.LaunchStatsYearDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LaunchStatsMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    private val body = """
        {"failed":false,"as_of":"2026-12-28T05:01:05Z",
         "by_year_country":{"as_of":"x","rows":[{"year":2026,"countries":{"US":2,"KZ":1}}]},
         "by_year_provider":{"providers":[{"id":121,"name":"SpaceX"}],"rows":[{"year":2026,"counts":{"121":2,"other":1}}]},
         "by_year_outcome":{"rows":[{"year":2026,"success":2,"failure":1,"partial_failure":0}]},
         "by_year_month":{"countries":["US","KZ"],"providers":[121,"other"],
            "rows":[[2026,[[1,[0,2,1,1],[0,2,1,1]],[12,[0,0],[1,0]]]]]},
         "pace":{"year":2026,"previous_year":2025,"current":[0,1,3],"previous":[1,2,3,4]},
         "records":{"first_attempt":{"date":"1957-10-04","slug":"sputnik-1"},"total_attempts":3,"countries":2}}
    """.trimIndent()

    @Test
    fun decodesTheSnapshotAndItsMonthPairs() {
        val dto = json.decodeFromString<LaunchStatsDto>(body)
        assertTrue(dto.isUsable())
        val stats = dto.toDomain()
        assertEquals(mapOf("US" to 2, "KZ" to 1), stats.byYearCountry[2026])
        assertEquals(mapOf("121" to 2, "other" to 1), stats.byYearProvider[2026])
        val january = stats.months[2026]!!.first()
        assertEquals(1, january.month)
        assertEquals(mapOf("US" to 2, "KZ" to 1), january.countries)
        assertEquals(mapOf("121" to 2, "other" to 1), january.providers)
        assertEquals(2025, stats.pace?.previousYear)
        assertEquals("1957-10-04", stats.firstAttempt?.date)
    }

    @Test
    fun treatsAFailedOrEmptySnapshotAsUnusable() {
        assertFalse(json.decodeFromString<LaunchStatsDto>("""{"failed":true}""").isUsable())
        assertFalse(json.decodeFromString<LaunchStatsDto>("""{"failed":false,"by_year_country":{"rows":[]}}""").isUsable())
    }

    @Test
    fun dropsDaysAfterTheSnapshotDate() {
        val dto = json.decodeFromString<LaunchStatsYearDto>(
            """{"as_of":"2026-01-02T10:00:00Z","year":2026,"days":[{"date":"2026-01-01","count":1},{"date":"2026-01-02","count":2},{"date":"2026-01-03","count":0}]}"""
        )
        assertEquals(listOf(1, 2), dto.toDomain(2026).counts)
    }
}
