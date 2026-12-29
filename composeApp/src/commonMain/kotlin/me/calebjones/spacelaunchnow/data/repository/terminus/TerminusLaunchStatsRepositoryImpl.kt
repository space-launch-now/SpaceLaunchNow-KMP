package me.calebjones.spacelaunchnow.data.repository.terminus

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import me.calebjones.spacelaunchnow.api.stats.LaunchStatsApi
import me.calebjones.spacelaunchnow.api.stats.LaunchStatsDto
import me.calebjones.spacelaunchnow.api.stats.LaunchStatsHttpException
import me.calebjones.spacelaunchnow.api.stats.LaunchStatsYearDto
import me.calebjones.spacelaunchnow.api.terminus.apis.LaunchesApi
import me.calebjones.spacelaunchnow.data.model.DataResult
import me.calebjones.spacelaunchnow.data.model.DataSource
import me.calebjones.spacelaunchnow.data.repository.LaunchStatsRepository
import me.calebjones.spacelaunchnow.database.LaunchLocalDataSource
import me.calebjones.spacelaunchnow.database.LaunchStatsLocalDataSource
import me.calebjones.spacelaunchnow.domain.mapper.stats.isUsable
import me.calebjones.spacelaunchnow.domain.mapper.stats.toDomain
import me.calebjones.spacelaunchnow.domain.mapper.terminus.toDomain
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.domain.model.PaginatedResult
import me.calebjones.spacelaunchnow.domain.model.stats.LaunchStats
import me.calebjones.spacelaunchnow.domain.model.stats.YearDays
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime

/**
 * [LaunchStatsRepository] on Terminus. The snapshot and the daily counts are cached as raw text in
 * `LaunchStatsCache`; the year's launches go through the launch list cache, like every list.
 */
@OptIn(ExperimentalTime::class)
internal class TerminusLaunchStatsRepositoryImpl(
    private val api: LaunchStatsApi,
    private val cache: LaunchStatsLocalDataSource,
    private val launchesApi: LaunchesApi,
    private val launchCache: LaunchLocalDataSource? = null,
    private val clock: Clock = Clock.System
) : LaunchStatsRepository {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun currentYear(): Int = clock.now().toLocalDateTime(TimeZone.UTC).year

    override suspend fun getLaunchStats(forceRefresh: Boolean): Result<DataResult<LaunchStats>> =
        cachedText(
            key = SNAPSHOT_KEY,
            what = "launch stats snapshot",
            ttl = SNAPSHOT_TTL,
            forceRefresh = forceRefresh,
            fetch = { api.snapshot() },
            decode = { text ->
                val dto = json.decodeFromString<LaunchStatsDto>(text)
                if (!dto.isUsable()) throw LaunchStatsHttpException(OUTAGE, "snapshot failed or empty")
                dto.toDomain()
            }
        )

    override suspend fun getYearDays(year: Int, forceRefresh: Boolean): Result<DataResult<YearDays>> {
        val current = currentYear()
        val ttl = when {
            year >= current -> SNAPSHOT_TTL
            year == current - 1 -> 1.days
            else -> 7.days
        }
        val result = cachedText(
            key = "year:$year",
            what = "launch stats of $year",
            ttl = ttl,
            forceRefresh = forceRefresh,
            fetch = { api.year(year) },
            decode = { text ->
                val dto = json.decodeFromString<LaunchStatsYearDto>(text)
                if (dto.failed || dto.days == null) throw LaunchStatsHttpException(OUTAGE, "year $year failed")
                dto.toDomain(year)
            }
        )
        // The first hours of a new year: the snapshot does not hold the year yet, so the API has no page for it.
        val error = result.exceptionOrNull()
        if (error is TerminusNotFoundException && year == current) {
            return Result.success(DataResult(YearDays(year, emptyList()), DataSource.NETWORK, clock.now().toEpochMilliseconds()))
        }
        return result
    }

    override suspend fun getYearCrewedDays(year: Int, forceRefresh: Boolean): Result<Set<Int>> {
        // A year has had at most a few dozen crewed orbital launches, so one page holds them all.
        val query = LaunchListQuery.of(
            limit = CREWED_PAGE,
            ordering = "net",
            includeSuborbital = false,
            isCrewed = true,
            statusIds = ORBITAL_ATTEMPT_STATUS_IDS,
            netGt = LocalDate(year, 1, 1).atStartOfDayIn(TimeZone.UTC) - 1.seconds,
            netLt = LocalDate(year + 1, 1, 1).atStartOfDayIn(TimeZone.UTC)
        )
        return terminusCachedFetch(
            what = "stats crewed launches ${query.logLabel}",
            forceRefresh = forceRefresh,
            readFresh = { launchCache?.getTerminusMiniList(query.key) },
            readStale = { launchCache?.getTerminusMiniListStale(query.key) },
            fetch = { query.fetchMini(launchesApi) },
            store = { launchCache?.cacheTerminusMiniList(query.key, it) }
        ).mapCatching { cached ->
            cached.value.toDomain().results.mapNotNull { launch ->
                launch.net?.toLocalDateTime(TimeZone.UTC)?.date?.takeIf { it.year == year }?.let { it.dayOfYear - 1 }
            }.toSet()
        }
    }

    override suspend fun getYearLaunches(
        year: Int,
        month: Int?,
        offset: Int,
        limit: Int,
        forceRefresh: Boolean
    ): Result<PaginatedResult<Launch>> {
        val start = if (month != null) LocalDate(year, month, 1) else LocalDate(year, 1, 1)
        val end = when {
            month == null -> LocalDate(year + 1, 1, 1)
            month == 12 -> LocalDate(year + 1, 1, 1)
            else -> LocalDate(year, month + 1, 1)
        }
        val query = LaunchListQuery.of(
            limit = limit,
            offset = offset,
            ordering = "net",
            includeSuborbital = false,
            statusIds = ORBITAL_ATTEMPT_STATUS_IDS,
            netGt = start.atStartOfDayIn(TimeZone.UTC) - 1.seconds,
            netLt = end.atStartOfDayIn(TimeZone.UTC)
        )
        return terminusCachedFetch(
            what = "stats launches ${query.logLabel}",
            forceRefresh = forceRefresh,
            readFresh = { launchCache?.getTerminusMiniList(query.key) },
            readStale = { launchCache?.getTerminusMiniListStale(query.key) },
            fetch = { query.fetchMini(launchesApi) },
            store = { launchCache?.cacheTerminusMiniList(query.key, it) }
        ).mapCatching { it.value.toDomain() }
    }

    /** Stale-while-revalidate over the raw text: the network body is decoded before it is stored, so a bad body never replaces a good one. */
    private suspend fun <T : Any> cachedText(
        key: String,
        what: String,
        ttl: Duration,
        forceRefresh: Boolean,
        fetch: suspend () -> String,
        decode: (String) -> T
    ): Result<DataResult<T>> {
        return terminusCachedFetchBody(
            what = what,
            forceRefresh = forceRefresh,
            readFresh = { cache.fresh(key)?.decodedOrNull(decode) },
            readStale = { cache.stale(key)?.decodedOrNull(decode) },
            fetch = {
                val text = try {
                    fetch()
                } catch (e: LaunchStatsHttpException) {
                    throw TerminusHttpStatusException(e.status, e.message.orEmpty())
                }
                val value = try {
                    decode(text)
                } catch (e: LaunchStatsHttpException) {
                    throw TerminusHttpStatusException(e.status, e.message.orEmpty())
                }
                TextAnd(text, value)
            },
            store = { cache.put(key, it.text, ttl) }
        ).map { DataResult(it.value.value, it.source, it.timestamp) }
    }

    private class TextAnd<T>(val text: String, val value: T)

    private fun <T : Any> LaunchLocalDataSource.CachedValue<String>.decodedOrNull(decode: (String) -> T): LaunchLocalDataSource.CachedValue<TextAnd<T>>? =
        runCatching { LaunchLocalDataSource.CachedValue(TextAnd(value, decode(value)), cachedAt) }.getOrNull()

    companion object {
        const val SNAPSHOT_KEY = "snapshot"
        val SNAPSHOT_TTL: Duration = 1.hours

        /** A `failed: true` body: handled like a 5xx, so the last good copy answers. */
        private const val OUTAGE = 503

        /** The page size of the crewed launches of one year. */
        private const val CREWED_PAGE = 100

        /** Success, failure and partial failure: an orbital launch attempt with a known result (Tycho `ORBITAL_ATTEMPTS`). */
        val ORBITAL_ATTEMPT_STATUS_IDS = listOf(3, 4, 7)
    }
}
