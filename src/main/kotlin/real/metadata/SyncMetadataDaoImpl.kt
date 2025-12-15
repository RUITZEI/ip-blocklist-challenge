package com.ruitzei.real.metadata

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.SyncMetadataDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Timestamp
import java.time.Instant
import javax.sql.DataSource

class SyncMetadataDaoImpl(
    private val dataSource: DataSource,
    private val appLogger: AppLogger
) : SyncMetadataDao {
    init {
        appLogger.info("Initializing SyncMetadata DB...")
        dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                // TODO: should this be a transaction?
                statement.executeUpdate(CREATE_TABLE)
                statement.execute(INSERT_FIRST)
            }
        }
    }

    // Get current metadata from database
    override suspend fun getIpsumMetadata(): SyncMetadata? = withContext(Dispatchers.IO) {
        appLogger.info("Get ipsum called...")
        dataSource.connection.use { connection ->
            connection.prepareStatement(GET_ELEMENT).use { statement ->
                statement.executeQuery().use { resultSet ->
                    if (resultSet.next()) {
                        SyncMetadata(
                            id = resultSet.getInt("id"),
                            eTag = resultSet.getString("etag"),
                            updatedAt = resultSet.getTimestamp("updated_at")?.toInstant(),
                            status = MetadataStatus.fromString(resultSet.getString("status"))
                                ?: MetadataStatus.NEVER_RUN
                        )
                    } else {
                        null
                    }
                }
            }
        }
    }

    override suspend fun updateMetadata(metadata: SyncMetadata): Unit = withContext(Dispatchers.IO) {
        dataSource.connection.use { connection ->
            connection.prepareStatement(UPDATE_METADATA).use { statement ->
                statement.setString(1, metadata.eTag)
                statement.setTimestamp(2, metadata.updatedAt?.let { Timestamp.from(it) })
                statement.setString(3, metadata.status.name)
                statement.executeUpdate()
            }
        }
    }

    override suspend fun updateMetadataStatus(status: MetadataStatus): Unit = withContext(Dispatchers.IO) {
        dataSource.connection.use { connection ->
            connection.prepareStatement(UPDATE_METADATA_STATUS).use { statement ->
                statement.setString(1, status.name)
                statement.setTimestamp(2, Timestamp.from(Instant.now()))
                statement.executeUpdate()
            }
        }
    }

    companion object {
        private const val CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS sync_metadata (
                id INTEGER PRIMARY KEY DEFAULT 1 CHECK (id = 1),  -- Ensures single row
                etag VARCHAR(255),                                 -- GitHub's ETag header
                updated_at TIMESTAMP WITH TIME ZONE,
                status VARCHAR(20) DEFAULT 'NEVER_RUN'              -- SUCCESS, FAILED, IN_PROGRESS
            );
        """

        private const val INSERT_FIRST = "INSERT INTO sync_metadata (id) VALUES (1) ON CONFLICT (id) DO NOTHING"

        private const val GET_ELEMENT = "SELECT * FROM sync_metadata WHERE id = 1"

        private const val UPDATE_METADATA = """
          UPDATE sync_metadata
          SET 
              etag = ?,
              updated_at = ?,
              status = ?
          WHERE id = 1
      """

        private const val UPDATE_METADATA_STATUS = """
          UPDATE sync_metadata
          SET 
              status = ?,
              updated_at = ?
          WHERE id = 1
      """
    }
}