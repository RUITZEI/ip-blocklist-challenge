package com.ruitzei.real

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.metadata.SyncMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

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

        if (remoteEtag.isEmpty()) {
            appLogger.error("Service return empty etag")
            return@withContext
        }

        when {
            storedMetadata == null || storedMetadata.status == MetadataStatus.NEVER_RUN-> {
                appLogger.info("No stored metadata or initiated with NEVER_RUN")
                // We don't have any stored metadata -> We should just fetch the file
                // first update
                updateMetaData(
                    currentMetaData = SyncMetadata(),
                    newEtag = remoteEtag,
                    status = MetadataStatus.IN_PROGRESS
                )

                val fetchResult = fetchBlocklist()

                updateMetaDataStatus(
                    status = if (fetchResult) {
                        MetadataStatus.SUCCESS
                    } else {
                        MetadataStatus.ERROR
                    }
                )
            }

            storedMetadata.eTag == remoteEtag -> {
                appLogger.info("stored eTag and remoteEtag match -> Do nothing.")
                // Do nothing, the etag is the same
                updateMetaData(
                    currentMetaData = storedMetadata,
                    newEtag = null, // null means do not override.
                    status = MetadataStatus.SUCCESS
                )
            }

            storedMetadata.eTag != remoteEtag -> {
                appLogger.info("Different eTags -> Should Sync!")
                updateMetaData(
                    currentMetaData = storedMetadata,
                    newEtag = remoteEtag,
                    status = MetadataStatus.IN_PROGRESS
                )

                val fetchResult = fetchBlocklist()

                updateMetaDataStatus(
                    status = if (fetchResult) {
                        MetadataStatus.SUCCESS
                    } else {
                        MetadataStatus.ERROR
                    }
                )
            }
        }
    }

    private suspend fun updateMetaData(currentMetaData: SyncMetadata, newEtag: String?, status: MetadataStatus) {
        syncMetadataDao.updateMetadata(
            currentMetaData.copy(
                eTag = newEtag.takeIf { it != null } ?: currentMetaData.eTag,
                updatedAt = Instant.now(),
                status = status
            )
        )
    }

    private suspend fun updateMetaDataStatus(status: MetadataStatus) = withContext(Dispatchers.IO) {
        syncMetadataDao.updateMetadataStatus(status)
    }

    private suspend fun fetchBlocklist(): Boolean {
        val fetchedIps: List<String>
        try {
            fetchedIps = blocklistClient.fetchBlockList()
            blocklistDao.storeItems(fetchedIps).also {
                blocklistCache.apply {
                    clearCache()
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

        return blocklistCache.isIpBlocked(ip)
    }
}