package com.ruitzei.real

import com.ruitzei.createHttpClient
import com.ruitzei.downloadWithRetry
import com.ruitzei.fetchETagWithRetry
import com.ruitzei.real.Konstants.TEST_URL
import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BlocklistServiceImpl(
    private val httpClient: HttpClient
) : BlockListService {
    override suspend fun fetchBlockListETag(): String = withContext(Dispatchers.IO) {
        val content = httpClient.fetchETagWithRetry(TEST_URL)

        content.orEmpty()
    }

    override suspend fun fetchBlockList(): List<String> = withContext(Dispatchers.IO) {
        // Download with exponential backoff retry
        val content = httpClient.downloadWithRetry(Konstants.TEST_URL)

        // Filter the content
        val ips = content.lineSequence()
            .filter { !it.startsWith("#") && it.isNotBlank() }
            .filter { !it.matches(Regex(".*\\s[1-2]$")) }
            .map { it.split("\t").first() }
            .toList()

        ips
    }
}