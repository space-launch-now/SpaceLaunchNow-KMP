package me.calebjones.spacelaunchnow.database

import me.calebjones.spacelaunchnow.database.LaunchLocalDataSource.CachedValue
import kotlin.time.Clock
import kotlin.time.Duration

/**
 * The raw Terminus statistics responses, by key, in the `LaunchStatsCache` table. A fresh read
 * honours the TTL given at write time; a stale read ignores it (stale-while-revalidate).
 */
class LaunchStatsLocalDataSource(database: SpaceLaunchDatabase) {
    private val queries = database.launchStatsCacheQueries

    fun fresh(key: String): CachedValue<String>? =
        queries.getFresh(key, Clock.System.now().toEpochMilliseconds()).executeAsOneOrNull()
            ?.let { CachedValue(it.body_json, it.cached_at) }

    fun stale(key: String): CachedValue<String>? =
        queries.getStale(key).executeAsOneOrNull()?.let { CachedValue(it.body_json, it.cached_at) }

    fun put(key: String, body: String, ttl: Duration) {
        val now = Clock.System.now().toEpochMilliseconds()
        queries.upsert(key, body, now, now + ttl.inWholeMilliseconds)
    }
}
