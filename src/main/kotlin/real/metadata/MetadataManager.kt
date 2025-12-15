package com.ruitzei.real.metadata

import com.ruitzei.real.SyncMetadataDao

interface MetadataManager {
    suspend fun getCurrentMetadata(): SyncMetadata?
    suspend fun recordSyncStart(etag: String?)
    suspend fun recordSyncSuccess(etag: String)
    suspend fun recordSyncFailure()
    suspend fun recordEtagMatch()
    suspend fun markAsExpired()
}

class MetadataManagerImpl(
    private val metadataDao: SyncMetadataDao
) : MetadataManager {

    override suspend fun getCurrentMetadata(): SyncMetadata? {
        return metadataDao.getIpsumMetadata()
    }

    override suspend fun recordSyncStart(etag: String?) {
        metadataDao.processInProgress(
            SyncMetadata(eTag = etag)
        )
    }

    override suspend fun recordSyncSuccess(etag: String) {
        metadataDao.processSuccess(etag)
    }

    override suspend fun recordSyncFailure() {
        val current = metadataDao.getIpsumMetadata() ?: SyncMetadata()
        metadataDao.processFailure(current)
    }

    override suspend fun recordEtagMatch() {
        metadataDao.processSyncedAtUpdate()
    }

    override suspend fun markAsExpired() {
        metadataDao.processExpired()
    }
}
