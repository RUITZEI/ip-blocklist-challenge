package com.ruitzei.blocklist.service

import com.ruitzei.blocklist.data.BlocklistRepository
import io.mockk.*
import kotlin.test.Test
import kotlin.test.assertEquals

class IpCheckerServiceTest {

    private val blocklistRepository = mockk<BlocklistRepository>()
    private val service = IpCheckerServiceImpl(blocklistRepository)

    @Test
    fun `invoke returns true when repository says IP is blocked`() {
        val blockedIp = "1.2.3.4"
        every { blocklistRepository.isBlocked(blockedIp) } returns true

        val result = service(blockedIp)

        assertEquals(result, true)
        verify { blocklistRepository.isBlocked(blockedIp) }
    }

    @Test
    fun `invoke returns false when repository says IP is not blocked`() {
        val safeIp = "8.8.8.8"
        every { blocklistRepository.isBlocked(safeIp) } returns false

        val result = service(safeIp)

        assertEquals(result, false)
        verify { blocklistRepository.isBlocked(safeIp) }
    }
}
