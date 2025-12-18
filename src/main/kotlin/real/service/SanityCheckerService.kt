package com.ruitzei.real.service

import com.ruitzei.AppConfig
import com.ruitzei.logger.AppLogger
import com.ruitzei.real.metadata.MetadataManager
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.metadata.SyncMetadata
import com.ruitzei.real.storage.BlocklistRepository
import java.time.Duration
import java.time.Instant

interface SanityCheckerService {
    suspend operator fun invoke(): Unit
}

class SanityCheckerServiceImpl(
    private val metadataManager: MetadataManager,
    private val repository: BlocklistRepository,
    private val appLogger: AppLogger,
    private val config: AppConfig
) : SanityCheckerService {

    override suspend operator fun invoke() {
        val metadata = metadataManager.getCurrentMetadata()

        if (shouldInvalidateData(metadata)) {
            repository.clearBlocklist()
            metadataManager.markAsExpired()
            appLogger.info("Blocklist data invalidated.")
        }
    }

    private fun shouldInvalidateData(metadata: SyncMetadata?): Boolean {
        if (metadata == null || metadata.status == MetadataStatus.NEVER_RUN) {
            return false  // First run, no cache to clear yet
        }

        if (metadata.status == MetadataStatus.EXPIRED) {
            appLogger.error("Data is EXPIRED")
            return true
        }

        if (metadata.consecutiveFailures >= config.blocklist.consecutiveFailureThreshold) {
            appLogger.error("Too many failures: ${metadata.consecutiveFailures} / ${config.blocklist.consecutiveFailureThreshold} allowed")
            return true
        }

        val lastSuccess = metadata.lastSuccessfulSync ?: return true
        val ageMinutes = Duration.between(lastSuccess, Instant.now())
        val maxAge = Duration.ofMinutes(config.blocklist.maxDataAgeMinutes)
        if (ageMinutes > maxAge) {
            appLogger.error("Data is stale: $ageMinutes minutes old")
            return true
        }

        return false
    }
}
