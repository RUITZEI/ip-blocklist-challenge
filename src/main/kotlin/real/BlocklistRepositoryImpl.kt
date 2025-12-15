package com.ruitzei.real

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.metadata.MetadataManager
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.storage.BlocklistStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BlocklistRepositoryImpl(
    private val blocklistClient: BlocklistClient,
    private val metadataManager: MetadataManager,
    private val storage: BlocklistStorage,
    private val appLogger: AppLogger
) : BlockListRepository {

    override suspend fun test(): Unit = withContext(Dispatchers.IO) {
        val storedMetadata = metadataManager.getCurrentMetadata()

        if (storedMetadata == null) {
            appLogger.error("Corrupted state. Null stored metadata")
            return@withContext
        }

        val remoteEtag = blocklistClient.fetchBlockListETag()

        if (remoteEtag.isEmpty()) {
            appLogger.error("Service returned empty eTag")
            metadataManager.recordSyncFailure()
            return@withContext
        }

        when {
            storedMetadata.status == MetadataStatus.NEVER_RUN ||
            storedMetadata.status == MetadataStatus.EXPIRED -> {
                appLogger.info("First sync or expired - fetching blocklist")
                metadataManager.recordSyncStart(null)
                performSync(remoteEtag)
            }

            storedMetadata.eTag == remoteEtag -> {
                appLogger.info("ETag match - data is current")
                metadataManager.recordEtagMatch()
            }

            storedMetadata.eTag != remoteEtag -> {
                appLogger.info("ETag mismatch - syncing")
                metadataManager.recordSyncStart(remoteEtag)
                performSync(remoteEtag)
            }
        }
    }

    private suspend fun performSync(etag: String) {
        try {
            val ips = blocklistClient.fetchBlockList()
            storage.store(ips)
            metadataManager.recordSyncSuccess(etag)
            appLogger.info("Sync succeeded: ${ips.size} IPs")
        } catch (e: Exception) {
            appLogger.error("Sync failed", e)
            metadataManager.recordSyncFailure()
        }
    }

    override fun isBlocked(ip: String): Boolean {
        // Lazy initialization of the in-memory cache
        if (!storage.isCacheInitialized()) {
            appLogger.info("Cache not initialized - loading from storage")
            val ips = storage.getAll()
            storage.initializeCache(ips)
            appLogger.info("Cache initialized with ${ips.size} elements")
        }

        if (storage.isCacheEmpty()) {
            appLogger.error("Blocklist cache is empty - data is stale")
            throw IllegalStateException("Blocklist data unavailable")
        }

        return storage.isBlocked(ip)
    }
}
