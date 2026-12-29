package me.calebjones.spacelaunchnow.api.stats

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

/**
 * The Terminus launch statistics (`/api/v1/stats/launches/`). The route is not in the generated
 * client, so the shapes are written by hand, as in Tycho `lib/terminus/stats.ts`.
 *
 * Every number counts orbital launch attempts with a final result (success, failure, partial
 * failure). Country codes are the launch site's ISO 3166 alpha-2 code; `??` and `XX` mean unknown.
 * `failed: true` means the snapshot is empty: the tables are then empty too.
 */
@Serializable
internal data class LaunchStatsDto(
    val failed: Boolean = false,
    @SerialName("as_of") val asOf: String? = null,
    @SerialName("by_year_country") val byYearCountry: ByYearCountryDto? = null,
    @SerialName("by_year_provider") val byYearProvider: ByYearProviderDto? = null,
    @SerialName("by_year_outcome") val byYearOutcome: ByYearOutcomeDto? = null,
    @SerialName("by_year_month") val byYearMonth: ByYearMonthDto? = null,
    val pace: PaceDto? = null,
    val records: RecordsDto? = null
)

@Serializable
internal data class ByYearCountryDto(val rows: List<YearCountriesDto> = emptyList())

@Serializable
internal data class YearCountriesDto(val year: Int, val countries: Map<String, Int> = emptyMap())

@Serializable
internal data class ByYearProviderDto(
    val providers: List<ProviderDto> = emptyList(),
    val rows: List<YearProviderCountsDto> = emptyList()
)

@Serializable
internal data class ProviderDto(val id: Int, val name: String)

/** Counts by provider id as a string; the key `other` holds every provider outside the list. */
@Serializable
internal data class YearProviderCountsDto(val year: Int, val counts: Map<String, Int> = emptyMap())

@Serializable
internal data class ByYearOutcomeDto(val rows: List<YearOutcomeDto> = emptyList())

@Serializable
internal data class YearOutcomeDto(
    val year: Int,
    val success: Int = 0,
    val failure: Int = 0,
    @SerialName("partial_failure") val partialFailure: Int = 0
)

/**
 * Months as a legend plus flat pairs. `rows` is `[[year, [[month, [index, count, ...], [index, count, ...]], ...]], ...]`:
 * the first pair list indexes [countries], the second [providers] (ids as numbers, and `"other"`).
 */
@Serializable
internal data class ByYearMonthDto(
    val countries: List<String> = emptyList(),
    val providers: List<JsonElement> = emptyList(),
    val rows: JsonArray = JsonArray(emptyList())
)

/** `current` ends at the day of the snapshot; `previous` holds the whole year. */
@Serializable
internal data class PaceDto(
    val year: Int,
    @SerialName("previous_year") val previousYear: Int? = null,
    val current: List<Int> = emptyList(),
    val previous: List<Int> = emptyList()
)

@Serializable
internal data class RecordsDto(
    @SerialName("first_attempt") val firstAttempt: FirstAttemptDto? = null,
    @SerialName("total_attempts") val totalAttempts: Int? = null
)

@Serializable
internal data class FirstAttemptDto(val date: String, val slug: String? = null)

/** `/api/v1/stats/launches/<year>/`: launches per day of one year. A year outside the data is a 404. */
@Serializable
internal data class LaunchStatsYearDto(
    val failed: Boolean = false,
    @SerialName("as_of") val asOf: String? = null,
    val year: Int? = null,
    val days: List<DayCountDto>? = null
)

@Serializable
internal data class DayCountDto(val date: String, val count: Int)
