package com.ruitzei.real.service

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.BlocklistClient
import com.ruitzei.real.metadata.MetadataManager
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.storage.BlocklistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun interface BlocklistSyncService {
    suspend operator fun invoke()
}

class BlocklistSyncServiceImpl(
    private val blocklistClient: BlocklistClient,
    private val repository: BlocklistRepository,
    private val metadataManager: MetadataManager,
    private val appLogger: AppLogger
) : BlocklistSyncService {
    override suspend fun invoke(): Unit = withContext(Dispatchers.IO) {
        val storedMetadata = metadataManager.getCurrentMetadata()

        if (storedMetadata == null) {
            appLogger.error("Corrupted state. Null stored metadata")
            return@withContext
        }

        val remoteETag = blocklistClient.fetchBlockListETag()
        when {
            remoteETag.isEmpty() -> {
                appLogger.error("Service returned empty eTag")
                metadataManager.recordSyncFailure()
            }

            storedMetadata.status == MetadataStatus.NEVER_RUN ||
                    storedMetadata.status == MetadataStatus.EXPIRED -> {
                appLogger.info("First sync or expired - fetching blocklist")
                metadataManager.recordSyncStart(null)
                performSync(remoteETag)
            }

            storedMetadata.eTag == remoteETag -> {
                appLogger.info("ETag match - data is up-to-date")
                metadataManager.recordEtagMatch()
            }

            storedMetadata.eTag != remoteETag -> {
                appLogger.info("ETag mismatch - syncing")
                metadataManager.recordSyncStart(remoteETag)
                performSync(remoteETag)
            }
        }
    }

    private suspend fun performSync(etag: String) {
        try {
            val ips = blocklistClient.fetchBlockList()
            repository.store(ips)
            metadataManager.recordSyncSuccess(etag)
            appLogger.info("Sync succeeded: ${ips.size} IPs")
        } catch (e: Exception) {
            metadataManager.recordSyncFailure()
            appLogger.error("Sync failed", e)
        }
    }
}