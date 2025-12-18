package com.ruitzei.blocklist.service

import com.ruitzei.blocklist.data.BlocklistRepository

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