package com.ruitzei.real.service

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.metadata.MetadataManager
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.metadata.SyncMetadata
import com.ruitzei.real.storage.BlocklistStorage
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

interface SanityCheckerService {
    suspend fun check(): Unit
}

class SanityCheckerServiceImpl(
    private val metadataManager: MetadataManager,
    private val storage: BlocklistStorage,
    private val appLogger: AppLogger,
) : SanityCheckerService {

    override suspend fun check() {
        val metadata = metadataManager.getCurrentMetadata()

        if (shouldClearCache(metadata)) {
            appLogger.info("Clearing stale data")
            storage.clearAll()
            metadataManager.markAsExpired()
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
        val ageMinutes = Duration.between(lastSuccess, Instant.now())
        if (ageMinutes > MAX_AGE.toJavaDuration()) {
            appLogger.error("Data is stale: $ageMinutes minutes old")
            return true
        }

        return false
    }

    companion object {
        private val MAX_AGE = 60.minutes
        private const val CONSECUTIVE_FAILURE_THRESHOLD = 5
    }
}
