package com.ruitzei.blocklist.service

import com.ruitzei.blocklist.data.dao.SyncMetadataManager
import com.ruitzei.blocklist.data.model.MetadataStatus
import com.ruitzei.blocklist.data.model.SyncMetadata
import com.ruitzei.config.AppConfig
import com.ruitzei.logger.AppLogger
import com.ruitzei.blocklist.data.BlocklistRepository
import java.time.Duration
import java.time.Instant

interface SanityCheckerService {
    suspend operator fun invoke(): Unit
}

class SanityCheckerServiceImpl(
    private val syncMetadataManager: SyncMetadataManager,
    private val repository: BlocklistRepository,
    private val appLogger: AppLogger,
    private val config: AppConfig
) : SanityCheckerService {

    override suspend operator fun invoke() {
        val metadata = syncMetadataManager.getCurrentMetadata()

        if (shouldInvalidateData(metadata)) {
            repository.clearBlocklist()
            syncMetadataManager.markAsExpired()
            appLogger.info("Blocklist data invalidated.")
        }
    }

    private fun shouldInvalidateData(metadata: SyncMetadata?): Boolean {
        if (metadata == null || metadata.status == MetadataStatus.NEVER_RUN) {
            return false
        }

        if (metadata.status == MetadataStatus.EXPIRED) {
            appLogger.warn("Data is EXPIRED")
            return true
        }

        if (metadata.consecutiveFailures >= config.blocklist.consecutiveFailureThreshold) {
            appLogger.warn("Too many failures: ${metadata.consecutiveFailures} / ${config.blocklist.consecutiveFailureThreshold} allowed")
            return true
        }

        val lastSuccess = metadata.lastSuccessfulSync ?: return true
        val ageMinutes = Duration.between(lastSuccess, Instant.now())
        val maxAge = Duration.ofMinutes(config.blocklist.maxDataAgeMinutes)
        if (ageMinutes > maxAge) {
            appLogger.warn("Data is stale: $ageMinutes minutes old")
            return true
        }

        return false
    }
}
