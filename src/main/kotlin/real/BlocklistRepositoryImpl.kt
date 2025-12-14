package com.ruitzei.real

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.metadata.MetadataStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import kotlin.io.path.Path

class BlocklistRepositoryImpl(
    private val blocklistClient: BlocklistClient,
    private val syncMetadataDao: SyncMetadataDao,
    private val blocklistDao: BlocklistDao,
    private val blocklistCache: BlocklistCache,
    private val appLogger: AppLogger
) : BlockListRepository {

    override suspend fun test(): Unit = withContext(Dispatchers.IO) {
        syncMetadataDao.getIpsumMetadata()?.let { syncMetadata ->
            if (syncMetadata.eTag.isNullOrEmpty()) {
                appLogger.info("eTAG is null or empty")
                // Empty ETAG
            } else {
                // fetch and store.
                appLogger.info("eTAG not null or empty")

                val fetchedIps: List<String>
                try {
                    fetchedIps = blocklistClient.fetchBlockList()
                    blocklistDao.storeItems(fetchedIps).also {
                        blocklistCache.apply {
                            clearCache()
                            appLogger.info("Cached init with ${fetchedIps.size} elements")
                            initCache(fetchedIps.toHashSet())
                        }

                        // update the ETAG here my friend
                        appLogger.info("Updating ETAG")
                        syncMetadataDao.updateMetadata(
                            syncMetadata.copy(
                                eTag = "new ETAG",
                                updatedAt = Instant.now(),
                                status = MetadataStatus.SUCCESS
                            )
                        )
                    }
                } catch (e: Exception) {
                    // Make sure nothing bad happened here.
                    e.printStackTrace()
                    appLogger.error("Error runing the thing", e)
                }
            }
        }
    }

    override fun isBlocked(ip: String): Boolean {
        return blocklistCache.isIpBlocked(ip)
    }
}