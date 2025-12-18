package com.ruitzei.real.service

import com.ruitzei.real.storage.BlocklistRepository

fun interface IpCheckerService {
    operator fun invoke(ip: String): Boolean?
}

class IpCheckerServiceImpl(
    private val blockListRepository: BlocklistRepository
) : IpCheckerService {
    override operator fun invoke(ip: String): Boolean? {
        return blockListRepository.isBlocked(ip)
    }
}