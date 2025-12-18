package com.ruitzei.blocklist.service

import com.ruitzei.logger.AppLogger
import com.ruitzei.blocklist.client.BlocklistClient
import com.ruitzei.blocklist.data.dao.SyncMetadataManager
import com.ruitzei.blocklist.data.model.MetadataStatus
import com.ruitzei.blocklist.data.BlocklistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun interface BlocklistSyncService {
    suspend operator fun invoke()
}

class BlocklistSyncServiceImpl(
    private val blocklistClient: BlocklistClient,
    private val repository: BlocklistRepository,
    private val syncMetadataManager: SyncMetadataManager,
    private val appLogger: AppLogger
) : BlocklistSyncService {
    override suspend fun invoke(): Unit = withContext(Dispatchers.IO) {
        val storedMetadata = syncMetadataManager.getCurrentMetadata()

        if (storedMetadata == null) {
            appLogger.error("Corrupted state. Null stored metadata")
            return@withContext
        }

        val remoteETag = blocklistClient.fetchBlockListETag()
        when {
            remoteETag.isEmpty() -> {
                appLogger.error("Service returned empty eTag")
                syncMetadataManager.recordSyncFailure()
            }

            storedMetadata.status == MetadataStatus.NEVER_RUN ||
                    storedMetadata.status == MetadataStatus.EXPIRED -> {
                appLogger.info("First sync or expired - fetching blocklist")
                syncMetadataManager.recordSyncStart(null)
                performSync(remoteETag)
            }

            storedMetadata.eTag == remoteETag -> {
                appLogger.info("ETag match - data is up-to-date")
                syncMetadataManager.recordEtagMatch()
            }

            storedMetadata.eTag != remoteETag -> {
                appLogger.info("ETag mismatch - syncing")
                syncMetadataManager.recordSyncStart(remoteETag)
                performSync(remoteETag)
            }
        }
    }

    private suspend fun performSync(etag: String) {
        try {
            val ips = blocklistClient.fetchBlockList()
            repository.store(ips)
            syncMetadataManager.recordSyncSuccess(etag)
            appLogger.info("Sync succeeded: ${ips.size} IPs")
        } catch (e: Exception) {
            syncMetadataManager.recordSyncFailure()
            appLogger.error("Sync failed", e)
        }
    }
}