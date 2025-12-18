package com.ruitzei

import com.ruitzei.logger.AppLogger
import com.ruitzei.logger.CustomerLogger
import com.ruitzei.real.*
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.blocklist.BlocklistDaoImpl
import com.ruitzei.real.metadata.MetadataManager
import com.ruitzei.real.metadata.MetadataManagerImpl
import com.ruitzei.real.metadata.SyncMetadataDaoImpl
import com.ruitzei.real.service.BlocklistSyncService
import com.ruitzei.real.service.BlocklistSyncServiceImpl
import com.ruitzei.real.service.IpCheckerService
import com.ruitzei.real.service.IpCheckerServiceImpl
import com.ruitzei.real.service.SanityCheckerService
import com.ruitzei.real.service.SanityCheckerServiceImpl
import com.ruitzei.real.storage.BlocklistRepository
import com.ruitzei.real.storage.BlocklistRepositoryImpl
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
            single<MetadataManager> {
                MetadataManagerImpl(get())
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
