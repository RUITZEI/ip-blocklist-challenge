package com.ruitzei.real.storage

import com.ruitzei.real.BlocklistCache
import com.ruitzei.real.blocklist.BlocklistDao

interface BlocklistStorage {
    suspend fun store(ips: List<String>)
    fun getAll(): Set<String>
    fun initializeCache(ips: Set<String>)
    fun isCacheInitialized(): Boolean
    fun isCacheEmpty(): Boolean
    fun isBlocked(ip: String): Boolean
    suspend fun clearAll()
}

class BlocklistStorageImpl(
    private val blocklistDao: BlocklistDao,
    private val blocklistCache: BlocklistCache
) : BlocklistStorage {

    override suspend fun store(ips: List<String>) {
        blocklistDao.storeItems(ips)
        // TODO: check this
//        blocklistCache.initCache(ips.toHashSet())
    }

    override fun getAll(): Set<String> {
        return blocklistDao.getAll()
    }

    override fun initializeCache(ips: Set<String>) {
        blocklistCache.initCache(ips.toHashSet())
    }

    override fun isCacheInitialized(): Boolean {
        return blocklistCache.isInitialized()
    }

    override fun isCacheEmpty(): Boolean {
        return blocklistCache.isEmpty()
    }

    override fun isBlocked(ip: String): Boolean {
        return blocklistCache.isIpBlocked(ip)
    }

    override suspend fun clearAll() {
        blocklistDao.dropTable()
        blocklistCache.clearCache()
    }
}
