package com.ruitzei.real

import com.ruitzei.IpsumFile

interface BlockListRepository {
    fun test()
}

interface BlocklistCache {
    fun initCache(ips: HashSet<String>)
    fun isEmpty(): Boolean
    fun clearCache(): Boolean
    fun isIpBlocked(ip: String): Boolean
}

interface BlockListService {
    suspend fun fetchBlockListETag(): String
    suspend fun fetchBlockList(): List<String>
}

interface MetadataDao {
    suspend fun getIpsumMetadata(): IpsumFile?
    fun upsertIpsum(ipsum: MetadataDto)
    fun updateLastChecked(ipsum: IpsumFile)
}

interface MetadataService {
    suspend fun fetchIpsumMetadata(url: String): MetadataDto?
}