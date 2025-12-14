package com.ruitzei.real.blocklist

import com.ruitzei.logger.AppLogger
import javax.sql.DataSource

class BlocklistDaoImpl(
    private val dataSource: DataSource,
    private val appLogger: AppLogger
) : BlocklistDao {

    override suspend fun dropTable() {
        TODO("Not yet implemented")
    }

    override suspend fun storeItems(ips: List<String>) {
        TODO("Not yet implemented")
    }

    override fun getAll(): Set<String> {
        TODO("Not yet implemented")
    }

    companion object {
        private const val CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS blocked_ips (
                ip INET PRIMARY KEY
            );
            CREATE INDEX IF NOT EXISTS idx_blocked_ips_ip ON blocked_ips(ip);
        """
    }
}