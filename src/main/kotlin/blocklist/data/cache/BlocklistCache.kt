package com.ruitzei.blocklist.data.cache

import java.util.concurrent.atomic.AtomicReference

interface BlocklistCache {
    fun initCache(ips: HashSet<String>)
    fun isInitialized(): Boolean
    fun isEmpty(): Boolean
    fun clearCache(): Boolean
    fun isIpBlocked(ip: String): Boolean
}

class BlocklistCacheImpl : BlocklistCache {
    private val cache = AtomicReference<Set<String>?>(null)

    override fun initCache(ips: HashSet<String>) {
        cache.set(ips)
    }

    override fun isInitialized(): Boolean {
        return cache.get() != null
    }

    override fun isEmpty(): Boolean {
        return cache.get()?.isEmpty() == true
    }

    override fun clearCache(): Boolean {
        return (cache.get()?.isEmpty() == true).also {
            cache.set(emptySet())
        }
    }

    override fun isIpBlocked(ip: String): Boolean {
        return cache.get()?.contains(ip) == true
    }
}