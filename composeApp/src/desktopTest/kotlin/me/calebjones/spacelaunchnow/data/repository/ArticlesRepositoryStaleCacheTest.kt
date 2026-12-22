package me.calebjones.spacelaunchnow.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import me.calebjones.spacelaunchnow.api.snapi.apis.ArticlesApi
import me.calebjones.spacelaunchnow.api.snapi.models.PaginatedArticleList
import me.calebjones.spacelaunchnow.data.model.DataSource
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.database.ArticleLocalDataSource
import me.calebjones.spacelaunchnow.database.SpaceLaunchDatabase
import me.calebjones.spacelaunchnow.ui.viewmodel.InMemoryPreferencesDataStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

/** Runs the real article SQL against an in-memory database that holds rows past their expiry. */
class ArticlesRepositoryStaleCacheTest {

    private val database = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        .also { SpaceLaunchDatabase.Schema.create(it) }
        .let { SpaceLaunchDatabase(it) }
    private val local = ArticleLocalDataSource(database, AppPreferences(InMemoryPreferencesDataStore()))

    private val dayAgo = Clock.System.now().toEpochMilliseconds() - 24.hours.inWholeMilliseconds

    private val gatewayTimeout: MockRequestHandler = {
        respond(
            "<html>504 Gateway Time-out</html>",
            HttpStatusCode.GatewayTimeout,
            headersOf(HttpHeaders.ContentType, "text/html")
        )
    }
    private val offline: MockRequestHandler = { throw IOException("offline") }

    private fun repository(handler: MockRequestHandler) = ArticlesRepositoryImpl(
        ArticlesApi(baseUrl = "https://snapi.test", httpClientEngine = MockEngine(handler)),
        local
    )

    /** A higher id is published later (see [sampleArticle]). */
    private fun seedExpired(id: Int, cachedAt: Long) {
        val article = sampleArticle(id)
        database.articleQueries.insertOrReplaceArticle(
            id = id.toLong(),
            title = article.title,
            url = article.url,
            image_url = article.imageUrl,
            news_site = article.newsSite,
            summary = article.summary,
            published_at = article.publishedAt.toEpochMilliseconds(),
            updated_at = article.updatedAt.toEpochMilliseconds(),
            json_data = Json.encodeToString(article),
            cached_at = cachedAt,
            expires_at = cachedAt + 1.hours.inWholeMilliseconds
        )
    }

    /** The newest cached_at is on the oldest article, so sort order and timestamp are checked apart. */
    private fun seedThreeExpired() {
        seedExpired(id = 1, cachedAt = dayAgo + 2)
        seedExpired(id = 3, cachedAt = dayAgo)
        seedExpired(id = 2, cachedAt = dayAgo + 1)
    }

    private suspend fun assertGetArticlesServesExpired(handler: MockRequestHandler) {
        seedThreeExpired()

        val result = repository(handler).getArticles(limit = 2, forceRefresh = false).getOrThrow()

        assertEquals(DataSource.STALE_CACHE, result.source)
        assertEquals(listOf(3, 2), result.data.results.map { it.id })
        assertEquals(dayAgo + 2, result.timestamp)
    }

    @Test
    fun getArticlesServesExpiredRowsOnServerError() = runTest { assertGetArticlesServesExpired(gatewayTimeout) }

    @Test
    fun getArticlesServesExpiredRowsWhenOffline() = runTest { assertGetArticlesServesExpired(offline) }

    @Test
    fun getFeaturedArticlesServesExpiredRows() = runTest {
        seedThreeExpired()

        listOf(gatewayTimeout, offline).forEach { handler ->
            val page = repository(handler).getFeaturedArticles(limit = 2).getOrThrow()
            assertEquals(listOf(3, 2), page.results.map { it.id })
        }
    }

    /** The cache is not filtered by query, so old rows would show unrelated news as results. */
    @Test
    fun searchArticlesDoesNotServeExpiredRows() = runTest {
        seedThreeExpired()

        listOf(gatewayTimeout, offline).forEach { handler ->
            assertTrue(repository(handler).searchArticles(query = "starship", limit = 2).isFailure)
        }
    }

    @Test
    fun freshReadIgnoresExpiredRowsAndGoesToNetwork() = runTest {
        seedThreeExpired()
        val body = Json.encodeToString(PaginatedArticleList.serializer(), articlePage(startId = 10, count = 1, next = null))
        val repository = repository {
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }

        val network = repository.getArticles(limit = 5, forceRefresh = false).getOrThrow()
        assertEquals(DataSource.NETWORK, network.source)

        val cached = repository.getArticles(limit = 5, forceRefresh = false).getOrThrow()
        assertEquals(DataSource.CACHE, cached.source)
        assertEquals(listOf(10), cached.data.results.map { it.id })
    }

    @Test
    fun cacheTimestampIsTheNewestCachedAt() = runTest {
        assertNull(local.getCacheTimestamp("articles"))

        seedThreeExpired()

        assertEquals(dayAgo + 2, local.getCacheTimestamp("articles"))
    }
}
