package com.ruitzei.real

import java.net.HttpURLConnection
import java.net.URL

class MetadataServiceImpl() : MetadataService {
    override suspend fun fetchIpsumMetadata(url: String): MetadataDto? {
        // Fetch remote ETag from HTTP headers (no download)
        return try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.requestMethod = "HEAD" // Only get headers
            connection.connect()

            val etag = connection.getHeaderField("ETag")
            connection.disconnect()

            etag?.replace("\"", "") // Remove quotes from ETag
            return MetadataDto(
                url = url,
                etag = etag,
            )
        } catch (e: Exception) {
            null
        }
    }
}

data class MetadataDto(
    val etag: String,
    val url: String
)