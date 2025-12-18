package com.ruitzei.real

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.metadata.MetadataManager
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.metadata.SyncMetadata
import com.ruitzei.real.service.BlocklistSyncServiceImpl
import com.ruitzei.real.storage.BlocklistRepository
import io.mockk.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class BlocklistRepositoryImplTest {

    private val blocklistClient = mockk<BlocklistClient>()
    private val metadataManager = mockk<MetadataManager>()
    private val repository = mockk<BlocklistRepository>()
    private val appLogger = mockk<AppLogger>(relaxed = true)

    private val syncService = BlocklistSyncServiceImpl(
        blocklistClient = blocklistClient,
        repository = repository,
        metadataManager = metadataManager,
        appLogger = appLogger
    )

    @Test
    fun `test records failure when remote etag is empty`() = runTest {
        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(status = MetadataStatus.SUCCESS)
        coEvery { blocklistClient.fetchBlockListETag() } returns ""
        coEvery { metadataManager.recordSyncFailure() } just Runs

        syncService()

        coVerify { metadataManager.recordSyncFailure() }
        coVerify(exactly = 0) { blocklistClient.fetchBlockList() }
    }

    @Test
    fun `test performs full sync on NEVER_RUN status`() = runTest {
        val remoteEtag = "abc123"
        val ips = listOf("1.2.3.4", "5.6.7.8")

        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(status = MetadataStatus.NEVER_RUN)
        coEvery { blocklistClient.fetchBlockListETag() } returns remoteEtag
        coEvery { metadataManager.recordSyncStart(null) } just Runs
        coEvery { blocklistClient.fetchBlockList() } returns ips
        coEvery { repository.store(ips) } just Runs
        coEvery { metadataManager.recordSyncSuccess(remoteEtag) } just Runs

        syncService()

        coVerify { metadataManager.recordSyncStart(null) }
        coVerify { blocklistClient.fetchBlockList() }
        coVerify { repository.store(ips) }
        coVerify { metadataManager.recordSyncSuccess(remoteEtag) }
    }

    @Test
    fun `test skips sync when etag matches`() = runTest {
        val matchingEtag = "same-etag"

        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(
            status = MetadataStatus.SUCCESS,
            eTag = matchingEtag
        )
        coEvery { blocklistClient.fetchBlockListETag() } returns matchingEtag
        coEvery { metadataManager.recordEtagMatch() } just Runs

        syncService()

        coVerify { metadataManager.recordEtagMatch() }
        coVerify(exactly = 0) { blocklistClient.fetchBlockList() }
    }

    @Test
    fun `test syncs when etag differs`() = runTest {
        val storedEtag = "old-etag"
        val newEtag = "new-etag"
        val ips = listOf("192.168.1.1")

        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(
            status = MetadataStatus.SUCCESS,
            eTag = storedEtag
        )
        coEvery { blocklistClient.fetchBlockListETag() } returns newEtag
        coEvery { metadataManager.recordSyncStart(newEtag) } just Runs
        coEvery { blocklistClient.fetchBlockList() } returns ips
        coEvery { repository.store(ips) } just Runs
        coEvery { metadataManager.recordSyncSuccess(newEtag) } just Runs

        syncService()

        coVerify { metadataManager.recordSyncStart(newEtag) }
        coVerify { repository.store(ips) }
        coVerify { metadataManager.recordSyncSuccess(newEtag) }
    }

}
