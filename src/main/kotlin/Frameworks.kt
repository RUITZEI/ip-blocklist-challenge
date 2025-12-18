package com.ruitzei

import com.ruitzei.logger.AppLogger
import com.ruitzei.logger.CustomerLogger
import com.ruitzei.real.BlockListCacheImpl
import com.ruitzei.real.BlocklistCache
import com.ruitzei.real.BlocklistClient
import com.ruitzei.real.BlocklistClientImpl
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.blocklist.BlocklistDaoImpl
import com.ruitzei.real.service.*
import com.ruitzei.real.repository.BlocklistRepository
import com.ruitzei.real.repository.BlocklistRepositoryImpl
import com.ruitzei.real.syncMetadata.SyncMetadataManager
import com.ruitzei.real.syncMetadata.SyncMetadataManagerImpl
import com.ruitzei.real.syncMetadata.SyncMetadataDao
import com.ruitzei.real.syncMetadata.SyncMetadataDaoImpl
import io.ktor.client.*
import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger

fun Application.configureFrameworks() {
    // Load application configuration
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
                BlockListCacheImpl()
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
