package com.ruitzei

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.net.HttpURLConnection
import java.net.URL
import java.sql.Timestamp
import java.time.Instant
import javax.sql.DataSource

@Serializable
data class IpsumFile(
    val url: String,
    val etag: String? = null,
    val lastChecked: String? = null,
    val lastUpdated: String? = null
)

@Serializable
data class UpdateCheckResult(
    val needsUpdate: Boolean,
    val reason: String,
    val localEtag: String?,
    val remoteEtag: String?
)

@Serializable
data class SyncResult(
    val updated: Boolean,
    val reason: String,
    val ipCount: Int? = null,
    val oldEtag: String? = null,
    val newEtag: String? = null
)

@Serializable
data class UpdateResult(
    val message: String,
    val reason: String,
    val ipCount: Int? = null,
    val newEtag: String? = null,
    val sample: List<String>? = null,
    val etag: String? = null
)

class IpsumService(private val dataSource: DataSource) {
    companion object {
        private const val IPSUM_URL = "https://raw.githubusercontent.com/stamparm/ipsum/master/ipsum.txt"

        private const val CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS ipsum_metadata (
                url VARCHAR(500) PRIMARY KEY,
                etag VARCHAR(255),
                last_checked TIMESTAMP,
                last_updated TIMESTAMP
            );
        """

        private const val SELECT_BY_URL = "SELECT * FROM ipsum_metadata WHERE url = ?"

        private const val UPSERT = """
            INSERT INTO ipsum_metadata (url, etag, last_checked, last_updated)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (url) DO UPDATE SET
                etag = EXCLUDED.etag,
                last_checked = EXCLUDED.last_checked,
                last_updated = CASE
                    WHEN ipsum_metadata.etag != EXCLUDED.etag
                    THEN EXCLUDED.last_updated
                    ELSE ipsum_metadata.last_updated
                END
        """

        private const val UPDATE_CHECKED = """
            UPDATE ipsum_metadata
            SET last_checked = ?
            WHERE url = ?
        """
    }

    init {
        dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                statement.executeUpdate(CREATE_TABLE)
            }
        }
    }

    // Get current metadata from database
    suspend fun getMetadata(url: String = IPSUM_URL): IpsumFile? = withContext(Dispatchers.IO) {
        dataSource.connection.use { connection ->
            connection.prepareStatement(SELECT_BY_URL).use { statement ->
                statement.setString(1, url)
                statement.executeQuery().use { resultSet ->
                    if (resultSet.next()) {
                        IpsumFile(
                            url = resultSet.getString("url"),
                            etag = resultSet.getString("etag"),
                            lastChecked = resultSet.getTimestamp("last_checked")?.toInstant()?.toString(),
                            lastUpdated = resultSet.getTimestamp("last_updated")?.toInstant()?.toString()
                        )
                    } else {
                        null
                    }
                }
            }
        }
    }

    // Check remote ETag without downloading file
    suspend fun checkForUpdates(url: String = IPSUM_URL): UpdateCheckResult = withContext(Dispatchers.IO) {
        val local = getMetadata(url)
        val remoteEtag = fetchRemoteETag(url)

        // Update last_checked timestamp
        updateLastChecked(url)

        when {
            remoteEtag == null -> UpdateCheckResult(
                needsUpdate = false,
                reason = "Could not fetch remote ETag",
                localEtag = local?.etag,
                remoteEtag = null
            )
            local == null -> UpdateCheckResult(
                needsUpdate = true,
                reason = "First download",
                localEtag = null,
                remoteEtag = remoteEtag
            )
            local.etag != remoteEtag -> UpdateCheckResult(
                needsUpdate = true,
                reason = "ETag changed",
                localEtag = local.etag,
                remoteEtag = remoteEtag
            )
            else -> UpdateCheckResult(
                needsUpdate = false,
                reason = "ETag unchanged",
                localEtag = local.etag,
                remoteEtag = remoteEtag
            )
        }
    }

    // Fetch remote ETag from HTTP headers (no download)
    private fun fetchRemoteETag(url: String): String? {
        return try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.requestMethod = "HEAD" // Only get headers
            connection.connect()

            val etag = connection.getHeaderField("ETag")
            connection.disconnect()

            etag?.replace("\"", "") // Remove quotes from ETag
        } catch (e: Exception) {
            null
        }
    }

    // Download and filter the file, then update metadata
    suspend fun downloadAndProcess(url: String = IPSUM_URL): List<String> = withContext(Dispatchers.IO) {
        val remoteEtag = fetchRemoteETag(url)

        // Download and filter
        val ips = URL(url).openStream().bufferedReader().useLines { lines ->
            lines
                .filter { !it.startsWith("#") && it.isNotBlank() }
                .filter { !it.matches(Regex(".*\\s[1-2]$")) }
                .map { it.split("\t").first() }
                .toList()
        }

        // Save metadata
        saveMetadata(url, remoteEtag)

        ips
    }

    // Save metadata with new ETag and timestamps
    private fun saveMetadata(url: String, etag: String?) {
        dataSource.connection.use { connection ->
            val now = Timestamp.from(Instant.now())
            connection.prepareStatement(UPSERT).use { statement ->
                statement.setString(1, url)
                statement.setString(2, etag)
                statement.setTimestamp(3, now) // last_checked
                statement.setTimestamp(4, now) // last_updated
                statement.executeUpdate()
            }
        }
    }

    // Update only the last_checked timestamp
    private fun updateLastChecked(url: String) {
        dataSource.connection.use { connection ->
            connection.prepareStatement(UPDATE_CHECKED).use { statement ->
                statement.setTimestamp(1, Timestamp.from(Instant.now()))
                statement.setString(2, url)
                statement.executeUpdate()
            }
        }
    }
}
