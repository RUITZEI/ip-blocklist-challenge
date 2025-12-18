package com.ruitzei.real.service

import com.ruitzei.AppConfig
import com.ruitzei.BlocklistConfig
import com.ruitzei.logger.AppLogger
import com.ruitzei.real.metadata.MetadataManager
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.metadata.SyncMetadata
import com.ruitzei.real.storage.BlocklistRepository
import io.mockk.*
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test

class SanityCheckerServiceTest {

    private val metadataManager = mockk<MetadataManager>()
    private val storage = mockk<BlocklistRepository>()
    private val appLogger = mockk<AppLogger>(relaxed = true)
    private val config = mockk<AppConfig>()
    private val blocklistConfig = mockk<BlocklistConfig>()

    private val service = SanityCheckerServiceImpl(
        metadataManager = metadataManager,
        repository = storage,
        appLogger = appLogger,
        config = config
    )

    @Test
    fun `check does nothing on first run with NEVER_RUN status`() = runTest {
        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(status = MetadataStatus.NEVER_RUN)

        service()

        coVerify(exactly = 0) { storage.clearBlocklist() }
        coVerify(exactly = 0) { metadataManager.markAsExpired() }
    }

    @Test
    fun `check does nothing when metadata is null`() = runTest {
        coEvery { metadataManager.getCurrentMetadata() } returns null

        service()

        coVerify(exactly = 0) { storage.clearBlocklist() }
        coVerify(exactly = 0) { metadataManager.markAsExpired() }
    }

    @Test
    fun `check clears cache when status is EXPIRED`() = runTest {
        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(status = MetadataStatus.EXPIRED)
        coEvery { storage.clearBlocklist() } just Runs
        coEvery { metadataManager.markAsExpired() } just Runs

        service()

        coVerify { storage.clearBlocklist() }
        coVerify { metadataManager.markAsExpired() }
    }

    @Test
    fun `check clears cache when too many consecutive failures`() = runTest {
        every { config.blocklist } returns blocklistConfig
        every { blocklistConfig.consecutiveFailureThreshold } returns 3

        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(
            status = MetadataStatus.ERROR,
            consecutiveFailures = 5,
            lastSuccessfulSync = Instant.now()
        )
        coEvery { storage.clearBlocklist() } just Runs
        coEvery { metadataManager.markAsExpired() } just Runs

        service()

        coVerify { storage.clearBlocklist() }
        coVerify { metadataManager.markAsExpired() }
    }

    @Test
    fun `check clears cache when data is stale`() = runTest {
        every { config.blocklist } returns blocklistConfig
        every { blocklistConfig.consecutiveFailureThreshold } returns 3
        every { blocklistConfig.maxDataAgeMinutes } returns 60L

        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(
            status = MetadataStatus.SUCCESS,
            consecutiveFailures = 0,
            lastSuccessfulSync = Instant.now().minusSeconds(3600 * 2)
        )
        coEvery { storage.clearBlocklist() } just Runs
        coEvery { metadataManager.markAsExpired() } just Runs

        service()

        coVerify { storage.clearBlocklist() }
        coVerify { metadataManager.markAsExpired() }
    }

    @Test
    fun `check does not clear cache when data is fresh and healthy`() = runTest {
        every { config.blocklist } returns blocklistConfig
        every { blocklistConfig.consecutiveFailureThreshold } returns 3
        every { blocklistConfig.maxDataAgeMinutes } returns 60L

        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(
            status = MetadataStatus.SUCCESS,
            consecutiveFailures = 0,
            lastSuccessfulSync = Instant.now().minusSeconds(60)
        )

        service()

        coVerify(exactly = 0) { storage.clearBlocklist() }
        coVerify(exactly = 0) { metadataManager.markAsExpired() }
    }
}
