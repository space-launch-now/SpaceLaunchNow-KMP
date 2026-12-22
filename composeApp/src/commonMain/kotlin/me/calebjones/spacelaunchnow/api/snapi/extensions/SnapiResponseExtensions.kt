package me.calebjones.spacelaunchnow.api.snapi.extensions

import io.ktor.client.plugins.ResponseException
import me.calebjones.spacelaunchnow.api.snapi.infrastructure.HttpResponse

/**
 * Ktor is configured with the default `expectSuccess = false`, so a non-2xx SNAPI response
 * never throws on its own: decoding its error body as [T] fails with a serialization or
 * `NoTransformationFoundException`, which callers cannot tell from a real defect. Raise
 * `ResponseException` up front so server errors take the same recovery path as any other API error.
 */
suspend fun <T : Any> HttpResponse<T>.bodyOrThrow(operation: String): T {
    if (!success) {
        throw ResponseException(response, "SNAPI $operation failed: HTTP $status")
    }
    return body()
}
