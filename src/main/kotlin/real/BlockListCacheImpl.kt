package com.ruitzei.real

import java.util.concurrent.atomic.AtomicReference

class BlockListCacheImpl : BlocklistCache {
    private val cache = AtomicReference<Set<String>>(emptySet())

    override fun initCache(ips: HashSet<String>) {
        cache.set(ips)
    }

    override fun isEmpty(): Boolean {
        return cache.get().isEmpty()
    }

    override fun clearCache(): Boolean {
        return cache.get().isEmpty().also {
            cache.set(emptySet())
        }
    }

    override fun isIpBlocked(ip: String): Boolean {
        return cache.get().contains(ip)
    }
}