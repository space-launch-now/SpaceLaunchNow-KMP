package me.calebjones.spacelaunchnow.api.stats

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

/** A stats read that answered 4xx or 5xx; [status] is the HTTP status. */
internal class LaunchStatsHttpException(val status: Int, body: String) : Exception("API Error $status: ${body.take(200)}")

/**
 * The two Terminus statistics routes. They are anonymous and live on the Terminus host whatever
 * launch backend the app uses, so they take [baseUrl] (host only, no `/api/v1`).
 * Each call returns the raw body text, so the caller can cache exactly what it decodes.
 */
internal class LaunchStatsApi(
    private val client: HttpClient,
    private val baseUrl: String
) {
    suspend fun snapshot(): String = read("$baseUrl/api/v1/stats/launches/")

    suspend fun year(year: Int): String = read("$baseUrl/api/v1/stats/launches/$year/")

    private suspend fun read(url: String): String {
        val response = client.get(url)
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) throw LaunchStatsHttpException(response.status.value, text)
        return text
    }
}
