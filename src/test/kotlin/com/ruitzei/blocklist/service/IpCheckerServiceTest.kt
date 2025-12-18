package com.ruitzei.blocklist.service

import com.ruitzei.blocklist.data.BlocklistRepository
import com.ruitzei.blocklist.data.BlocklistRepositoryImpl
import com.ruitzei.blocklist.data.cache.BlocklistCacheImpl
import io.mockk.*
import org.junit.jupiter.api.assertNull
import kotlin.test.Test
import kotlin.test.assertEquals

class IpCheckerServiceTest {

    private val cache = BlocklistCacheImpl()
    private val blocklistRepository = BlocklistRepositoryImpl(
        blocklistDao = mockk(),
        blocklistCache = cache,
        appLogger = mockk()
    )
    private val service = IpCheckerServiceImpl(blocklistRepository)

    @Test
    fun `invoke returns true when repository says IP is blocked`() {
        val blockedIp = "1.2.3.4"
        cache.initCache(hashSetOf(blockedIp))

        val result = service(blockedIp)

        assertEquals(result, true)
    }

    @Test
    fun `invoke returns false when repository says IP is not blocked`() {
        val safeIp = "8.8.8.8"
        val blockedIp = "1.2.3.4"
        cache.initCache(hashSetOf(blockedIp))

        val result = service(safeIp)

        assertEquals(result, false)
    }

    @Test
    fun `invoke returns null when cache is empty`() {
        val ip = "8.8.8.8"

        cache.initCache(hashSetOf())

        val result = service(ip)

        assertNull(result)
    }
}
