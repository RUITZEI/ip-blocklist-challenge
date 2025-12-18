package com.ruitzei.blocklist.data.dao

import com.ruitzei.blocklist.data.model.SyncMetadata

interface SyncMetadataManager {
    suspend fun getCurrentMetadata(): SyncMetadata?
    suspend fun recordSyncStart(etag: String?)
    suspend fun recordSyncSuccess(etag: String)
    suspend fun recordSyncFailure()
    suspend fun recordEtagMatch()
    suspend fun markAsExpired()
}

class SyncMetadataManagerImpl(
    private val metadataDao: SyncMetadataDao
) : SyncMetadataManager {

    override suspend fun getCurrentMetadata(): SyncMetadata? {
        return metadataDao.getSyncMetadata()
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
        val current = metadataDao.getSyncMetadata() ?: SyncMetadata()
        metadataDao.processFailure(current)
    }

    override suspend fun recordEtagMatch() {
        metadataDao.processSyncedAtUpdate()
    }

    override suspend fun markAsExpired() {
        metadataDao.processExpired()
    }
}
