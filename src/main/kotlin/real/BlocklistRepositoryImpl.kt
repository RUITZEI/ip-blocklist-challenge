package com.ruitzei.real

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.metadata.SyncMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BlocklistRepositoryImpl(
    private val blocklistClient: BlocklistClient,
    private val syncMetadataDao: SyncMetadataDao,
    private val blocklistDao: BlocklistDao,
    private val blocklistCache: BlocklistCache,
    private val appLogger: AppLogger
) : BlockListRepository {

    override suspend fun test(): Unit = withContext(Dispatchers.IO) {
        val storedMetadata = syncMetadataDao.getIpsumMetadata()
        val remoteEtag = blocklistClient.fetchBlockListETag()

        storedMetadata ?: run {
            appLogger.error("Corrupted state. Null Stored Metadata")
            return@withContext
        }

        if (remoteEtag.isEmpty()) {
            appLogger.error("Service return empty etag")
            syncMetadataDao.processFailure(
                SyncMetadata(
                    eTag = storedMetadata.eTag,
                    consecutiveFailures = storedMetadata.consecutiveFailures,
                    status = storedMetadata.status
                )
            )
            return@withContext
        }

        when {
            storedMetadata.status == MetadataStatus.NEVER_RUN || storedMetadata.status == MetadataStatus.EXPIRED -> {
                appLogger.info("Expired or initiated with NEVER_RUN")
                // We don't have any stored metadata -> We should just fetch the file
                // first update
                syncMetadataDao.processInProgress(
                    SyncMetadata()
                )

                val fetchResult = fetchBlocklist()

                if (fetchResult) {
                    syncMetadataDao.processSuccess(remoteEtag)
                } else {
                    syncMetadataDao.processFailure(
                        SyncMetadata(
                            eTag = storedMetadata.eTag,
                            updatedAt = storedMetadata.updatedAt,
                            lastSuccessfulSync = storedMetadata.lastSuccessfulSync,
                            consecutiveFailures = storedMetadata.consecutiveFailures,
                            status = storedMetadata.status
                        )
                    )
                }
            }

            storedMetadata.eTag == remoteEtag -> {
                appLogger.info("stored eTag and remoteEtag match -> Do nothing.")
                // Do nothing, the etag is the same
                syncMetadataDao.processSyncedAtUpdate()
            }

            storedMetadata.eTag != remoteEtag -> {
                appLogger.info("Different eTags -> Should Sync!")
                syncMetadataDao.processInProgress(
                    SyncMetadata(
                        eTag = remoteEtag,
                    )
                )

                val fetchResult = fetchBlocklist()

                if (fetchResult) {
                    syncMetadataDao.processSuccess(remoteEtag)
                } else {
                    syncMetadataDao.processFailure(
                        SyncMetadata(
                            eTag = storedMetadata.eTag,
                            updatedAt = storedMetadata.updatedAt,
                            lastSuccessfulSync = storedMetadata.lastSuccessfulSync,
                            consecutiveFailures = storedMetadata.consecutiveFailures,
                            status = storedMetadata.status
                        )
                    )
                }
            }
        }
    }

    private suspend fun fetchBlocklist(): Boolean {
        val fetchedIps: List<String>
        try {
            fetchedIps = blocklistClient.fetchBlockList()
            blocklistDao.storeItems(fetchedIps).also {
                blocklistCache.apply {
                    // not necessary
//                    clearCache()
                    appLogger.info("Cached init with ${fetchedIps.size} elements")
                    initCache(fetchedIps.toHashSet())
                }
            }
        } catch (e: Exception) {
            appLogger.error("Failed to fetch blocklist", e)
            return false
        }

        return true
    }

    override fun isBlocked(ip: String): Boolean {
        // lazy initialization of the in-memory cache.
        if (!blocklistCache.isInitialized()) {
            appLogger.info("Cache was not initialized -> initializing.")
            val ips = blocklistDao.getAll()
            blocklistCache.initCache(ips.toHashSet())
            appLogger.info("Cache initialized with ${ips.size} elements")
        }

        if (blocklistCache.isEmpty()) {
            appLogger.error("Blocklist cache is empty - data is stale")
            throw IllegalStateException("Blocklist data unavailable")
        }

        return blocklistCache.isIpBlocked(ip)
    }
}