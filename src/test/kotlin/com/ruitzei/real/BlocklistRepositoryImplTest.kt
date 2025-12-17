package com.ruitzei.real

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.metadata.MetadataManager
import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.metadata.SyncMetadata
import com.ruitzei.real.storage.BlocklistStorage
import io.mockk.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class BlocklistRepositoryImplTest {

    private val blocklistClient = mockk<BlocklistClient>()
    private val metadataManager = mockk<MetadataManager>()
    private val storage = mockk<BlocklistStorage>()
    private val appLogger = mockk<AppLogger>(relaxed = true)

    private val repository = BlocklistRepositoryImpl(
        blocklistClient = blocklistClient,
        metadataManager = metadataManager,
        storage = storage,
        appLogger = appLogger
    )

    @Test
    fun `test records failure when remote etag is empty`() = runTest {
        coEvery { metadataManager.getCurrentMetadata() } returns SyncMetadata(status = MetadataStatus.SUCCESS)
        coEvery { blocklistClient.fetchBlockListETag() } returns ""
        coEvery { metadataManager.recordSyncFailure() } just Runs

        repository.test()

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
        coEvery { storage.store(ips) } just Runs
        coEvery { metadataManager.recordSyncSuccess(remoteEtag) } just Runs

        repository.test()

        coVerify { metadataManager.recordSyncStart(null) }
        coVerify { blocklistClient.fetchBlockList() }
        coVerify { storage.store(ips) }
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

        repository.test()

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
        coEvery { storage.store(ips) } just Runs
        coEvery { metadataManager.recordSyncSuccess(newEtag) } just Runs

        repository.test()

        coVerify { metadataManager.recordSyncStart(newEtag) }
        coVerify { storage.store(ips) }
        coVerify { metadataManager.recordSyncSuccess(newEtag) }
    }

    @Test
    fun `isBlocked initializes cache on first call`() {
        val storedIps = setOf("1.2.3.4", "5.6.7.8")

        every { storage.isCacheInitialized() } returns false
        every { storage.getAll() } returns storedIps
        every { storage.initializeCache(storedIps) } just Runs
        every { storage.isCacheEmpty() } returns false
        every { storage.isBlocked("1.2.3.4") } returns true

        val result = repository.isBlocked("1.2.3.4")

        assertEquals(result, true)
        verify { storage.initializeCache(storedIps) }
    }

    @Test
    fun `isBlocked returns result from cache when initialized`() {
        every { storage.isCacheInitialized() } returns true
        every { storage.isCacheEmpty() } returns false
        every { storage.isBlocked("8.8.8.8") } returns false

        val result = repository.isBlocked("8.8.8.8")

        assertEquals(false, result)
        verify(exactly = 0) { storage.getAll() }
    }

    @Test
    fun `isBlocked returns null when cache is empty`() {
        every { storage.isCacheInitialized() } returns true
        every { storage.isCacheEmpty() } returns true

        assertNull(repository.isBlocked("1.2.3.4"))
    }
}
