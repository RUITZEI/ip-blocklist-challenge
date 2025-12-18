package com.ruitzei.infrastructure.di

import com.ruitzei.blocklist.client.BlocklistClient
import com.ruitzei.blocklist.client.BlocklistClientImpl
import com.ruitzei.blocklist.data.cache.BlocklistCache
import com.ruitzei.blocklist.data.cache.BlocklistCacheImpl
import com.ruitzei.blocklist.data.dao.BlocklistDao
import com.ruitzei.blocklist.data.dao.BlocklistDaoImpl
import com.ruitzei.blocklist.data.dao.SyncMetadataDao
import com.ruitzei.blocklist.data.dao.SyncMetadataDaoImpl
import com.ruitzei.blocklist.data.dao.SyncMetadataManager
import com.ruitzei.blocklist.data.dao.SyncMetadataManagerImpl
import com.ruitzei.logger.AppLogger
import com.ruitzei.logger.CustomerLogger
import com.ruitzei.blocklist.service.*
import com.ruitzei.blocklist.data.BlocklistRepository
import com.ruitzei.blocklist.data.BlocklistRepositoryImpl
import com.ruitzei.config.AppConfig
import com.ruitzei.config.createHttpClient
import com.ruitzei.config.loadConfig
import io.ktor.client.*
import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger

fun Application.configureFrameworks() {
    val appConfig = loadConfig()

    install(Koin) {
        slf4jLogger()
        modules(module {
            single<AppConfig> {
                appConfig
            }
            single<AppLogger> {
                CustomerLogger(logger = log)
            }

            single<HttpClient> {
                createHttpClient(get())
            }
            single<BlocklistClient> {
                BlocklistClientImpl(get(), get())
            }

            single<SyncMetadataDao> {
                SyncMetadataDaoImpl(get(), get())
            }
            single<BlocklistDao> {
                BlocklistDaoImpl(get(), get())
            }
            single<BlocklistCache> {
                BlocklistCacheImpl()
            }
            single<SyncMetadataManager> {
                SyncMetadataManagerImpl(get())
            }

            single<BlocklistRepository> {
                BlocklistRepositoryImpl(
                    get(),
                    get(),
                    get(),
                )
            }

            /**
             * Services
             */
            single<BlocklistSyncService> {
                BlocklistSyncServiceImpl(
                    get(),
                    get(),
                    get(),
                    get()
                )
            }
            single<IpCheckerService> {
                IpCheckerServiceImpl(get())
            }
            single<SanityCheckerService> {
                SanityCheckerServiceImpl(
                    get(),
                    get(),
                    get(),
                    get()
                )
            }
        })
    }
}
