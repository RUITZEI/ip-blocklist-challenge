package com.ruitzei.real.service

import com.ruitzei.real.BlockListRepository

fun interface BlocklistSyncService {
    suspend operator fun invoke()
}

class BlocklistSyncServiceImpl(
    private val blockListRepository: BlockListRepository
) : BlocklistSyncService {
    override suspend fun invoke() {
        blockListRepository
    }
}