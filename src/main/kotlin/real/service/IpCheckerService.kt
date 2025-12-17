package com.ruitzei.real.service

import com.ruitzei.real.BlockListRepository

fun interface IpCheckerService {
    fun isBlocked(ip: String): Boolean?
}

class IpCheckerServiceImpl(
    private val blockListRepository: BlockListRepository
) : IpCheckerService {
    override fun isBlocked(ip: String): Boolean? {
        return blockListRepository.isBlocked(ip)
    }
}