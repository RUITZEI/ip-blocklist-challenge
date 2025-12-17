package com.ruitzei.real.service

import com.ruitzei.real.BlockListRepository
import io.mockk.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class IpCheckerServiceTest {

    private val blockListRepository = mockk<BlockListRepository>()
    private val service = IpCheckerServiceImpl(blockListRepository)

    @Test
    fun `isBlocked returns true when repository says IP is blocked`() {
        val blockedIp = "1.2.3.4"
        every { blockListRepository.isBlocked(blockedIp) } returns true

        val result = service.isBlocked(blockedIp)

        assertEquals(result, true)
        verify { blockListRepository.isBlocked(blockedIp) }
    }

    @Test
    fun `isBlocked returns false when repository says IP is not blocked`() {
        val safeIp = "8.8.8.8"
        every { blockListRepository.isBlocked(safeIp) } returns false

        val result = service.isBlocked(safeIp)

        assertEquals(result, false)
        verify { blockListRepository.isBlocked(safeIp) }
    }
}
