package com.ruitzei.real

class MetadataRepository(
    private val metadataService: MetadataService,
    private val metadataDao: MetadataDao
) {
    suspend fun performCheck(url: String) {
        val dto = metadataService.fetchIpsumMetadata(url)
        val dao = metadataDao.getIpsumMetadata()

        dto?.let {
            // Compare both of them
            metadataDao.upsertIpsum(it)
        }
    }
}