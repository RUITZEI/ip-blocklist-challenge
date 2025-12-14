package com.ruitzei.real.blocklist

interface BlocklistDao {
    suspend fun dropTable()
    suspend fun storeItems(ips: List<String>)
    fun getAll(): Set<String>
}