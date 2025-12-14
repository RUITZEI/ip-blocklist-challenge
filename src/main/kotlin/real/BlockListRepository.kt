package com.ruitzei.real

import com.ruitzei.IpsumFile
import com.ruitzei.real.metadata.SyncMetadata
import java.time.Instant

interface BlockListRepository {
    fun test()
}

interface BlocklistCache {
    fun initCache(ips: HashSet<String>)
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
}