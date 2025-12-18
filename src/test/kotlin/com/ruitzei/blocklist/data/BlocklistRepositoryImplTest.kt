package com.ruitzei.blocklist.data

import com.ruitzei.blocklist.data.cache.BlocklistCacheImpl
import com.ruitzei.blocklist.data.dao.BlocklistDao
import com.ruitzei.logger.AppLogger
import io.mockk.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BlocklistRepositoryImplTest {

    private val blocklistDao = mockk<BlocklistDao>()
    private val cache = BlocklistCacheImpl()
    private val appLogger = mockk<AppLogger>(relaxed = true)

    private val repository = BlocklistRepositoryImpl(
        blocklistDao = blocklistDao,
        blocklistCache = cache,
        appLogger = appLogger
    )

    @Test
    fun `store saves IPs to DAO and initializes cache`() = runTest {
        val ips = listOf("1.2.3.4", "5.6.7.8")
        coEvery { blocklistDao.storeItems(ips) } just Runs

        repository.store(ips)

        coVerify { blocklistDao.storeItems(ips) }
        assertEquals(true, cache.isIpBlocked("1.2.3.4"))
        assertEquals(true, cache.isIpBlocked("5.6.7.8"))
    }

    @Test
    fun `store handles empty list`() = runTest {
        val ips = emptyList<String>()
        coEvery { blocklistDao.storeItems(ips) } just Runs

        repository.store(ips)

        coVerify { blocklistDao.storeItems(ips) }
        assertEquals(true, cache.isEmpty())
    }

    @Test
    fun `isBlocked returns true when IP is in cache`() {
        cache.initCache(hashSetOf("1.2.3.4", "5.6.7.8"))

        val result = repository.isBlocked("1.2.3.4")

        assertEquals(true, result)
    }

    @Test
    fun `isBlocked returns false when IP is not in cache`() {
        cache.initCache(hashSetOf("1.2.3.4"))

        val result = repository.isBlocked("8.8.8.8")

        assertEquals(false, result)
    }

    @Test
    fun `isBlocked returns null when cache is empty`() {
        cache.initCache(hashSetOf())

        val result = repository.isBlocked("1.2.3.4")

        assertNull(result)
    }

    @Test
    fun `isBlocked initializes cache from DAO when not initialized`() {
        val storedIps = setOf("1.2.3.4", "5.6.7.8")
        every { blocklistDao.getAll() } returns storedIps

        val result = repository.isBlocked("1.2.3.4")

        assertEquals(true, result)
        verify { blocklistDao.getAll() }
    }
}

