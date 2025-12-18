package com.ruitzei.blocklist.client

import com.ruitzei.config.AppConfig
import com.ruitzei.config.RetryConfig
import com.ruitzei.config.executeWithRetry
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.utils.io.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.text.replace

interface BlocklistClient {
    suspend fun fetchBlockListETag(): String
    suspend fun fetchBlockList(): List<String>
}

class BlocklistClientImpl(
    private val httpClient: HttpClient,
    private val config: AppConfig
) : BlocklistClient {
    override suspend fun fetchBlockListETag(): String = withContext(Dispatchers.IO) {
        val content = httpClient.fetchETagWithRetry(config.blocklist.url, config.http.retry)

        content.orEmpty()
    }

    override suspend fun fetchBlockList(): List<String> = withContext(Dispatchers.IO) {
        val content = httpClient.downloadWithRetry(config.blocklist.url, config.http.retry)

        val ips = content.lineSequence()
            .filter { !it.startsWith("#") && it.isNotBlank() }
            .filter { !it.matches(Regex(".*\\s[1-2]$")) }
            .map { it.split("\t").first() }
            .toList()

        ips
    }

    suspend fun HttpClient.fetchETagWithRetry(url: String, retryConfig: RetryConfig): String? {
        return executeWithRetry(retryConfig) {
            try {
                val response = head(url)

                if (!response.status.isSuccess()) {
                    throw Exception("Failed to fetch ETag: ${response.status}")
                }

                response.headers["ETag"]?.replace("\"", "")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
    }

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
}
