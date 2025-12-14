package com.ruitzei.real

class BlocklistRepositoryImpl(
    private val blocklistClient: BlocklistClient,
    private val syncMetadataDao: SyncMetadataDao
): BlockListRepository {

    override fun test() {

    }
}