package com.ruitzei.blocklist.data

import com.ruitzei.blocklist.data.cache.BlocklistCache
import com.ruitzei.blocklist.data.dao.BlocklistDao
import com.ruitzei.logger.AppLogger

interface BlocklistRepository {
    suspend fun store(ips: List<String>)
    fun isBlocked(ip: String): Boolean?
    suspend fun clearBlocklist()
}

class BlocklistRepositoryImpl(
    private val blocklistDao: BlocklistDao,
    private val blocklistCache: BlocklistCache,
    private val appLogger: AppLogger
) : BlocklistRepository {

    override suspend fun store(ips: List<String>) {
        blocklistDao.storeItems(ips)
        blocklistCache.initCache(ips.toHashSet())
    }

    /**
     * The general idea is to be able to differentiate an empty cache against an absent value.
     * Since we're using the cache as Single Source of Truth, it being empty means that we have
     * invalidated our data, or that the service is not yet fully initialized.
     *
     * In the future, we could (and probably should) return more information regarding the current service state
     * instead of just returning null, but just tried to keep it simple for now.
     */
    override fun isBlocked(ip: String): Boolean? {
        ensureCacheInitialized()

        if (blocklistCache.isEmpty()) {
            return null
        }

        return blocklistCache.isIpBlocked(ip)
    }

    override suspend fun clearBlocklist() {
        blocklistDao.dropTable()
        blocklistCache.clearCache()
    }

    private fun ensureCacheInitialized() {
        if (!blocklistCache.isInitialized()) {
            appLogger.info("Cache not initialized - loading from storage")
            val ips = blocklistDao.getAll()
            blocklistCache.initCache(ips.toHashSet())
            appLogger.info("Cache initialized with ${ips.size} elements")
        }
    }
}
