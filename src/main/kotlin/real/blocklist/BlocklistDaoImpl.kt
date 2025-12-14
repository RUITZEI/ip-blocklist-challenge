package com.ruitzei.real.blocklist

import com.ruitzei.logger.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.h2.command.CommandInterface.DROP_TABLE
import javax.sql.DataSource

class BlocklistDaoImpl(
    private val dataSource: DataSource,
    private val appLogger: AppLogger
) : BlocklistDao {

    init {
        appLogger.info("Initializing blocked IPs DB...")
        dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                statement.executeUpdate(CREATE_TABLE)
            }
        }
    }

    override suspend fun dropTable() {
        withContext(Dispatchers.IO) {
            dataSource.connection.use { connection ->
                connection.createStatement().use { statement ->
                    statement.executeUpdate(TRUNCATE_TABLE)
                }
            }
        }
    }


    override suspend fun storeItems(ips: List<String>) {
        dataSource.connection.use { connection ->
            connection.autoCommit = false
            var totalInserted = 0

            try {
                // First truncate the table
                val truncated = connection.createStatement().use { statement ->
                    statement.executeUpdate(TRUNCATE_TABLE)  // ✅ Use executeUpdate, not execute
                }
                appLogger.info("Truncated blocklist table")

                // Batch insert
                connection.prepareStatement(INSERT_IPS).use { statement ->
                    ips.chunked(1000).forEachIndexed { batchIndex, batch ->
                        batch.forEach { ip ->
                            statement.setString(1, ip)
                            statement.addBatch()
                        }

                        val batchResults = statement.executeBatch()  // ✅ Returns int[] with row counts
                        val batchInserted = batchResults.sum()
                        totalInserted += batchInserted

                        statement.clearBatch()  // ✅ Good practice: clear after execution

                        // Log progress every batch
                        appLogger.info("Batch ${batchIndex + 1}: Inserted $batchInserted IPs (Total: $totalInserted/${ips.size})")
                    }
                }

                connection.commit()  // ✅ Commit transaction
                appLogger.info("✅ Successfully inserted $totalInserted IP addresses")

            } catch (e: Exception) {
                connection.rollback()  // ✅ Rollback on error
                appLogger.error("❌ Failed to insert IPs, rolled back. Error: ${e.message}")
                throw e  // Re-throw to let caller handle
            }
        }
    }

    override fun getAll(): Set<String> {
        dataSource.connection.use { connection ->
            val ips = mutableListOf<String>()
            connection.createStatement().executeQuery(GET_ALL).use { rs ->
                while (rs.next()) {
                    ips.add(rs.getString(1))
                }
            }

            return ips.toSet()
        }
    }

    companion object {
        private const val CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS blocked_ips (
                ip INET PRIMARY KEY
            );
            CREATE INDEX IF NOT EXISTS idx_blocked_ips_ip ON blocked_ips(ip);
        """

        private const val TRUNCATE_TABLE = """
            TRUNCATE TABLE blocked_ips
        """

        private const val INSERT_IPS = """
            INSERT INTO blocked_ips (ip) VALUES (?::inet)
        """

        private const val GET_ALL = """
            SELECT ip::text FROM blocked_ips
        """
    }
}