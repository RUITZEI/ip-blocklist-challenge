package com.ruitzei.blocklist

import com.ruitzei.blocklist.data.cache.BlocklistCacheImpl
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BlocklistCacheImplTest {

    @Test
    fun `isInitialized returns false before initialization`() {
        val cache = BlocklistCacheImpl()
        assertFalse(cache.isInitialized())
    }

    @Test
    fun `isInitialized returns true after initialization`() {
        val cache = BlocklistCacheImpl()
        cache.initCache(hashSetOf("1.2.3.4"))
        assertTrue(cache.isInitialized())
    }

    @Test
    fun `isIpBlocked returns true for blocked IP`() {
        val cache = BlocklistCacheImpl()
        cache.initCache(hashSetOf("1.2.3.4", "5.6.7.8"))

        assertTrue(cache.isIpBlocked("1.2.3.4"))
        assertTrue(cache.isIpBlocked("5.6.7.8"))
    }

    @Test
    fun `isEmpty returns true for empty cache`() {
        val cache = BlocklistCacheImpl()
        cache.initCache(hashSetOf())
        assertTrue(cache.isEmpty())
    }

    @Test
    fun `isEmpty returns false for non-empty cache`() {
        val cache = BlocklistCacheImpl()
        cache.initCache(hashSetOf("1.2.3.4"))
        assertFalse(cache.isEmpty())
    }

    @Test
    fun `clearCache empties the cache`() {
        val cache = BlocklistCacheImpl()
        cache.initCache(hashSetOf("1.2.3.4", "5.6.7.8"))

        cache.clearCache()

        assertTrue(cache.isEmpty())
        assertFalse(cache.isIpBlocked("1.2.3.4"))
    }

    @Test
    fun `reinitializing cache replaces old data`() {
        val cache = BlocklistCacheImpl()
        cache.initCache(hashSetOf("1.1.1.1"))
        assertTrue(cache.isIpBlocked("1.1.1.1"))

        cache.initCache(hashSetOf("2.2.2.2"))

        assertFalse(cache.isIpBlocked("1.1.1.1"))
        assertTrue(cache.isIpBlocked("2.2.2.2"))
    }
}
