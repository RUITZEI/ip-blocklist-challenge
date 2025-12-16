package com.ruitzei

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.engine.applicationEnvironment
import kotlinx.coroutines.delay
import kotlin.math.pow
import kotlin.time.Duration.Companion.seconds

/**
 * Creates a configured HttpClient with:
 * - Connection pooling
 * - Timeouts
 * - Exponential backoff retry logic
 */
fun createHttpClient(config: AppConfig): HttpClient = HttpClient(CIO) {
    val clientConfig = config.http.client

    engine {
        maxConnectionsCount = clientConfig.maxConnectionsCount
        endpoint {
            maxConnectionsPerRoute = clientConfig.maxConnectionsPerRoute
            connectTimeout = clientConfig.connectTimeoutMs
            requestTimeout = clientConfig.requestTimeoutMs
            socketTimeout = clientConfig.socketTimeoutMs
        }
    }

    install(HttpTimeout) {
        requestTimeoutMillis = clientConfig.requestTimeoutMs
        connectTimeoutMillis = clientConfig.connectTimeoutMs
        socketTimeoutMillis = clientConfig.socketTimeoutMs
    }

    // Don't follow redirects automatically - we want to handle them explicitly
    followRedirects = false
}

/**
 * Execute HTTP request with exponential backoff retry logic
 *
 * Retries on:
 * - Network errors (timeouts, connection failures)
 * - 5xx server errors
 * - 429 Too Many Requests
 *
 * Does NOT retry on:
 * - 4xx client errors (except 429)
 * - Successful responses (2xx, 3xx)
 */
suspend fun <T> HttpClient.executeWithRetry(
    config: RetryConfig,
    block: suspend HttpClient.() -> T
): T {
    var lastException: Exception? = null

    repeat(config.maxRetries + 1) { attempt ->
        try {
            return block()
        } catch (e: Exception) {
            lastException = e

            // Don't retry on the last attempt
            if (attempt == config.maxRetries) {
                throw e
            }

            // Determine if we should retry
            val shouldRetry = when (e) {
                // Network errors - always retry
                is HttpRequestTimeoutException -> true

                // Server errors - check status code
                is ResponseException -> {
                    val status = e.response.status.value
                    status >= 500 || status == 429
                }

                // Other exceptions - retry (includes connection errors, etc)
                else -> true
            }

            if (!shouldRetry) {
                throw e
            }

            // Calculate delay with exponential backoff
            val baseDelay = (config.initialDelayMs * config.factor.pow(attempt.toDouble())).toLong()
            val cappedDelay = minOf(baseDelay, config.maxDelayMs)
            val jitter = (-config.jitterMs..config.jitterMs).random()
            val totalDelay = maxOf(0, cappedDelay + jitter)

            delay(totalDelay)
        }
    }

    throw lastException ?: Exception("Max retries exceeded")
}

/**
 * Fetch ETag header with retry logic
 */
suspend fun HttpClient.fetchETagWithRetry(url: String, retryConfig: RetryConfig): String? {
    return executeWithRetry(retryConfig) {
        try {
            val response = head(url)

            // Check for successful response
            if (!response.status.isSuccess()) {
                throw Exception("Failed to fetch ETag: ${response.status}")
            }

            response.headers["ETag"]?.replace("\"", "")
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Download file content with retry logic
 */
suspend fun HttpClient.downloadWithRetry(url: String, retryConfig: RetryConfig): String {
    return executeWithRetry(
        config = RetryConfig(
            maxRetries = 10,
            initialDelayMs = 2000,
            maxDelayMs = 60_000,
            factor = retryConfig.factor,
            jitterMs = retryConfig.jitterMs
        )
    ) {
        val response = get(url)

        if (!response.status.isSuccess()) {
            throw Exception("Download failed: ${response.status}")
        }

        response.bodyAsText()
    }
}
