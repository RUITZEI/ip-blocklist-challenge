package com.ruitzei.real

import com.ruitzei.IpsumFile
import com.ruitzei.IpsumService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Timestamp
import java.time.Instant
import javax.sql.DataSource
import kotlin.use

class MetadataServiceDaoImpl(private val dataSource: DataSource) : MetadataDao {
    init {
        dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                statement.executeUpdate(CREATE_TABLE)
            }
        }
    }

    // Get current metadata from database
    override suspend fun getIpsumMetadata(): IpsumFile? = withContext(Dispatchers.IO) {
        dataSource.connection.use { connection ->
            connection.prepareStatement(SELECT_BY_URL).use { statement ->
                statement.setString(1, IPSUM_URL)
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

    override fun upsertIpsum(ipsum: MetadataDto) {
        // Save metadata with new ETag and timestamps
        val now = Timestamp.from(Instant.now())

        dataSource.connection.use { connetion ->
            connetion.prepareStatement(UPSERT).use { statement ->
                statement.setString(1, ipsum.url)
                statement.setString(2, ipsum.etag)
                statement.setTimestamp(3, now) // last_checked
                statement.setTimestamp(4, now) // last_updated
                statement.executeUpdate()
            }
        }
    }

    override fun updateLastChecked(ipsum: IpsumFile) {
        dataSource.connection.use { connection ->
            connection.prepareStatement(UPDATE_CHECKED).use { statement ->
                statement.setTimestamp(1, Timestamp.from(Instant.now()))
                statement.setString(2, IPSUM_URL)
                statement.executeUpdate()
            }
        }
    }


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
}