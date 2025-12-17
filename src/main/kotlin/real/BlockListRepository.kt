package com.ruitzei.real

import com.ruitzei.real.metadata.SyncMetadata

interface BlockListRepository {
    suspend fun test()
    fun isBlocked(ip: String): Boolean?
}

interface BlocklistCache {
    fun initCache(ips: HashSet<String>)
    fun isInitialized(): Boolean
    fun isEmpty(): Boolean
    fun clearCache(): Boolean
    fun isIpBlocked(ip: String): Boolean
}

interface BlocklistClient {
    suspend fun fetchBlockListETag(): String
    suspend fun fetchBlockList(): List<String>
}

interface SyncMetadataDao {
    suspend fun getIpsumMetadata(): SyncMetadata?
    suspend fun processSyncedAtUpdate()
    suspend fun processInProgress(metadata: SyncMetadata)
    suspend fun processSuccess(etag: String)
    suspend fun processFailure(metadata: SyncMetadata)
    suspend fun processExpired()
}