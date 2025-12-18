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
