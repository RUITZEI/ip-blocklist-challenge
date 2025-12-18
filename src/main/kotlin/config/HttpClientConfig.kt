package com.ruitzei.config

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

    followRedirects = false
}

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

            val baseDelay = (config.initialDelayMs * config.factor.pow(attempt.toDouble())).toLong()
            val cappedDelay = minOf(baseDelay, config.maxDelayMs)
            val jitter = (-config.jitterMs..config.jitterMs).random()
            val totalDelay = maxOf(0, cappedDelay + jitter)

            delay(totalDelay)
        }
    }

    throw lastException ?: Exception("Max retries exceeded")
}