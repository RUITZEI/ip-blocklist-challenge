package com.ruitzei.blocklist

import com.ruitzei.blocklist.client.BlocklistClient
import com.ruitzei.blocklist.data.dao.SyncMetadataManager
import com.ruitzei.blocklist.data.model.MetadataStatus
import com.ruitzei.blocklist.data.model.SyncMetadata
import com.ruitzei.logger.AppLogger
import com.ruitzei.blocklist.service.BlocklistSyncServiceImpl
import com.ruitzei.blocklist.data.BlocklistRepository
import io.mockk.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class BlocklistRepositoryImplTest {

    private val blocklistClient = mockk<BlocklistClient>()
    private val syncMetadataManager = mockk<SyncMetadataManager>()
    private val repository = mockk<BlocklistRepository>()
    private val appLogger = mockk<AppLogger>(relaxed = true)

    private val syncService = BlocklistSyncServiceImpl(
        blocklistClient = blocklistClient,
        repository = repository,
        syncMetadataManager = syncMetadataManager,
        appLogger = appLogger
    )

    @Test
    fun `test records failure when remote etag is empty`() = runTest {
        coEvery { syncMetadataManager.getCurrentMetadata() } returns SyncMetadata(status = MetadataStatus.SUCCESS)
        coEvery { blocklistClient.fetchBlockListETag() } returns ""
        coEvery { syncMetadataManager.recordSyncFailure() } just Runs

        syncService()

        coVerify { syncMetadataManager.recordSyncFailure() }
        coVerify(exactly = 0) { blocklistClient.fetchBlockList() }
    }

    @Test
    fun `test performs full sync on NEVER_RUN status`() = runTest {
        val remoteEtag = "abc123"
        val ips = listOf("1.2.3.4", "5.6.7.8")

        coEvery { syncMetadataManager.getCurrentMetadata() } returns SyncMetadata(status = MetadataStatus.NEVER_RUN)
        coEvery { blocklistClient.fetchBlockListETag() } returns remoteEtag
        coEvery { syncMetadataManager.recordSyncStart(null) } just Runs
        coEvery { blocklistClient.fetchBlockList() } returns ips
        coEvery { repository.store(ips) } just Runs
        coEvery { syncMetadataManager.recordSyncSuccess(remoteEtag) } just Runs

        syncService()

        coVerify { syncMetadataManager.recordSyncStart(null) }
        coVerify { blocklistClient.fetchBlockList() }
        coVerify { repository.store(ips) }
        coVerify { syncMetadataManager.recordSyncSuccess(remoteEtag) }
    }

    @Test
    fun `test skips sync when etag matches`() = runTest {
        val matchingEtag = "same-etag"

        coEvery { syncMetadataManager.getCurrentMetadata() } returns SyncMetadata(
            status = MetadataStatus.SUCCESS,
            eTag = matchingEtag
        )
        coEvery { blocklistClient.fetchBlockListETag() } returns matchingEtag
        coEvery { syncMetadataManager.recordEtagMatch() } just Runs

        syncService()

        coVerify { syncMetadataManager.recordEtagMatch() }
        coVerify(exactly = 0) { blocklistClient.fetchBlockList() }
    }

    @Test
    fun `test syncs when etag differs`() = runTest {
        val storedEtag = "old-etag"
        val newEtag = "new-etag"
        val ips = listOf("192.168.1.1")

        coEvery { syncMetadataManager.getCurrentMetadata() } returns SyncMetadata(
            status = MetadataStatus.SUCCESS,
            eTag = storedEtag
        )
        coEvery { blocklistClient.fetchBlockListETag() } returns newEtag
        coEvery { syncMetadataManager.recordSyncStart(newEtag) } just Runs
        coEvery { blocklistClient.fetchBlockList() } returns ips
        coEvery { repository.store(ips) } just Runs
        coEvery { syncMetadataManager.recordSyncSuccess(newEtag) } just Runs

        syncService()

        coVerify { syncMetadataManager.recordSyncStart(newEtag) }
        coVerify { repository.store(ips) }
        coVerify { syncMetadataManager.recordSyncSuccess(newEtag) }
    }

}
