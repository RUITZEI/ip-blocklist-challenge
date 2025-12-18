package com.ruitzei.blocklist.data.dao

import com.ruitzei.blocklist.data.model.MetadataStatus
import com.ruitzei.blocklist.data.model.SyncMetadata
import com.ruitzei.logger.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Timestamp
import java.time.Instant
import javax.sql.DataSource

interface SyncMetadataDao {
    suspend fun getSyncMetadata(): SyncMetadata?
    suspend fun processSyncedAtUpdate()
    suspend fun processInProgress(metadata: SyncMetadata)
    suspend fun processSuccess(etag: String)
    suspend fun processFailure(metadata: SyncMetadata)
    suspend fun processExpired()
}

class SyncMetadataDaoImpl(
    private val dataSource: DataSource,
    private val appLogger: AppLogger
) : SyncMetadataDao {
    init {
        appLogger.info("Initializing SyncMetadata DB...")
        dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                statement.executeUpdate(CREATE_TABLE)
                statement.execute(INSERT_FIRST)
                statement.executeUpdate(MIGRATION1)
                statement.executeUpdate(MIGRATION_2)
            }
        }
    }

    // Get current metadata from database
    override suspend fun getSyncMetadata(): SyncMetadata? = withContext(Dispatchers.IO) {
        dataSource.connection.use { connection ->
            connection.prepareStatement(GET_ELEMENT).use { statement ->
                statement.executeQuery().use { resultSet ->
                    if (resultSet.next()) {
                        SyncMetadata(
                            id = resultSet.getInt("id"),
                            eTag = resultSet.getString("etag"),
                            updatedAt = resultSet.getTimestamp("updated_at")?.toInstant(),
                            lastSuccessfulSync = resultSet.getTimestamp("last_successful_sync")?.toInstant(),
                            consecutiveFailures = resultSet.getInt("consecutive_failures"),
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

    override suspend fun processSyncedAtUpdate(): Unit = withContext(Dispatchers.IO) {
        val now = Instant.now()

        dataSource.connection.use { connection ->
            connection.prepareStatement(METADATA_SYNC_UPDATE).use { statement ->
                statement.setTimestamp(1, Timestamp.from(now))
                statement.setTimestamp(2, Timestamp.from(now))
                statement.setInt(3, 0)
                statement.executeUpdate()
            }
        }
    }

    override suspend fun processInProgress(metadata: SyncMetadata): Unit = withContext(Dispatchers.IO) {
        val now = Instant.now()

        dataSource.connection.use { connection ->
            connection.prepareStatement(METADATA_RECORD_IN_PROGRESS).use { statement ->
                statement.setString(1, metadata.eTag)
                statement.setString(2, MetadataStatus.IN_PROGRESS.name)
                statement.setTimestamp(3, Timestamp.from(now))
                statement.executeUpdate()
            }
        }
    }

    override suspend fun processSuccess(etag: String): Unit = withContext(Dispatchers.IO) {
        val now = Instant.now()

        dataSource.connection.use { connection ->
            connection.prepareStatement(METADATA_RECORD_SUCCESS).use { statement ->
                statement.setString(1, etag)
                statement.setString(2, MetadataStatus.SUCCESS.name)
                statement.setTimestamp(3, Timestamp.from(now))
                statement.setTimestamp(4, Timestamp.from(now))
                statement.setInt(5, 0)
                statement.executeUpdate()
            }
        }
    }

    override suspend fun processFailure(metadata: SyncMetadata): Unit = withContext(Dispatchers.IO) {
        val now = Instant.now()

        dataSource.connection.use { connection ->
            connection.prepareStatement(METADATA_RECORD_ERROR).use { statement ->
                statement.setString(1, metadata.eTag)
                statement.setString(2, metadata.status.name)
                statement.setTimestamp(3, Timestamp.from(now))
                statement.setInt(4, metadata.consecutiveFailures + 1)
                statement.executeUpdate()
            }
        }
    }

    override suspend fun processExpired(): Unit = withContext(Dispatchers.IO) {
        val now = Instant.now()

        dataSource.connection.use { connection ->
            connection.prepareStatement(METADATA_RECORD_EXPIRED).use { statement ->
                statement.setString(1, MetadataStatus.EXPIRED.name)
                statement.setTimestamp(2, Timestamp.from(now))
                statement.executeUpdate()
            }
        }
    }

    companion object {
        private const val CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS sync_metadata (
                id INTEGER PRIMARY KEY DEFAULT 1 CHECK (id = 1),
                etag VARCHAR(255),
                updated_at TIMESTAMP WITH TIME ZONE,
                status VARCHAR(20) DEFAULT 'NEVER_RUN'
            );
        """

        private const val INSERT_FIRST = "INSERT INTO sync_metadata (id) VALUES (1) ON CONFLICT (id) DO NOTHING"

        private const val GET_ELEMENT = "SELECT * FROM sync_metadata WHERE id = 1"

        private const val METADATA_SYNC_UPDATE = """
          UPDATE sync_metadata
          SET
            updated_at = ?,
            last_successful_sync = ?,
            consecutive_failures = ?
          WHERE id = 1
      """

        private const val METADATA_RECORD_EXPIRED = """
          UPDATE sync_metadata
          SET 
            status = ?,
            updated_at = ?
          WHERE id = 1
      """

        private const val METADATA_RECORD_IN_PROGRESS = """
          UPDATE sync_metadata
          SET 
            etag = ?,
            status = ?,
            updated_at = ?
          WHERE id = 1
      """

        private const val METADATA_RECORD_SUCCESS = """
          UPDATE sync_metadata
          SET 
            etag = ?,
            status = ?,
            updated_at = ?,
            last_successful_sync = ?,
            consecutive_failures = ?
          WHERE id = 1
      """

        private const val METADATA_RECORD_ERROR = """
          UPDATE sync_metadata
          SET 
            etag = ?,
            status = ?,
            updated_at = ?,
            consecutive_failures = ?
          WHERE id = 1
      """

        private const val MIGRATION1 = """
            ALTER TABLE sync_metadata
            ADD COLUMN IF NOT EXISTS last_successful_sync TIMESTAMP WITH TIME ZONE;
        """

        private const val MIGRATION_2 = """
            ALTER TABLE sync_metadata
            ADD COLUMN IF NOT EXISTS consecutive_failures INTEGER DEFAULT 0;
        """
    }
}