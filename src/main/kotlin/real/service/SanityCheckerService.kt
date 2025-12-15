package com.ruitzei.real.service

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.BlocklistCache
import com.ruitzei.real.SyncMetadataDao
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.metadata.SyncMetadata
import java.time.Duration
import java.time.Instant

interface SanityCheckerService {
    suspend fun check(): Unit
}

class SanityCheckerServiceImpl(
    private val blocklistDao: BlocklistDao,
    private val metadataDao: SyncMetadataDao,
    private val blocklistCache: BlocklistCache,
    private val appLogger: AppLogger,
): SanityCheckerService {
    override suspend fun check() {
        val metadata = metadataDao.getIpsumMetadata()

        if (shouldClearCache(metadata)) {
            blocklistDao.dropTable()
            blocklistCache.clearCache()

            metadataDao.processExpired()
        }
    }

    private fun shouldClearCache(metadata: SyncMetadata?): Boolean {
        if (metadata == null || metadata.status == MetadataStatus.NEVER_RUN) {
            return false  // First run, no cache to clear yet
        }

        // Clear if marked EXPIRED
        if (metadata.status == MetadataStatus.EXPIRED) {
            appLogger.error("Data is EXPIRED")
            return true
        }

        // Clear if too many failures
        if (metadata.consecutiveFailures >= CONSECUTIVE_FAILURE_THRESHOLD) {
            appLogger.error("Too many failures: ${metadata.consecutiveFailures}")
            return true
        }

        // Clear if data is too old
        val lastSuccess = metadata.lastSuccessfulSync ?: return true
        val ageMinutes = Duration.between(lastSuccess, Instant.now()).toMinutes()
        if (ageMinutes > MAX_DATA_AGE_MINUTES) {
            appLogger.error("Data is stale: $ageMinutes minutes old")
            return true
        }

        return false
    }

    companion object {
        private const val MAX_DATA_AGE_MINUTES = 60L
        private const val CONSECUTIVE_FAILURE_THRESHOLD = 5
    }
}