package com.ruitzei.real

import com.ruitzei.real.metadata.MetadataStatus
import com.ruitzei.real.metadata.SyncMetadata

interface BlockListRepository {
    suspend fun test()
    fun isBlocked(ip: String): Boolean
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
    suspend fun updateMetadata(metadata: SyncMetadata)
    suspend fun updateMetadataStatus(status: MetadataStatus)
}