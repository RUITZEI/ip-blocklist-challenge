package com.ruitzei

import com.ruitzei.logger.AppLogger
import com.ruitzei.logger.CustomerLogger
import com.ruitzei.real.*
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.blocklist.BlocklistDaoImpl
import com.ruitzei.real.metadata.MetadataManager
import com.ruitzei.real.metadata.MetadataManagerImpl
import com.ruitzei.real.metadata.SyncMetadataDaoImpl
import com.ruitzei.real.service.IpCheckerService
import com.ruitzei.real.service.IpCheckerServiceImpl
import com.ruitzei.real.service.SanityCheckerService
import com.ruitzei.real.service.SanityCheckerServiceImpl
import com.ruitzei.real.storage.BlocklistStorage
import com.ruitzei.real.storage.BlocklistStorageImpl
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
            // Configuration (singleton, shared across app)
            single<AppConfig> {
                appConfig
            }

            // Infrastructure - HttpClient (singleton, shared across app)
            single<HttpClient> {
                createHttpClient(get())
            }

            // Infrastructure - DataSource (will be set from Database.kt)
            // We'll use declare() to register it after creation

            // Services
            // Other dependencies
            single<AppLogger> {
                CustomerLogger(logger = log)
            }

            single<SyncMetadataDao> {
                SyncMetadataDaoImpl(get(), get())
            }

            single<BlocklistDao> {
                BlocklistDaoImpl(get(), get())
            }

            single<BlocklistClient> {
                BlocklistClientImpl(get(), get())
            }

            single<BlocklistCache> {
                BlockListCacheImpl()
            }

            // Facade layers
            single<MetadataManager> {
                MetadataManagerImpl(get())
            }

            single<BlocklistStorage> {
                BlocklistStorageImpl(get(), get())
            }

            single<BlockListRepository> {
                BlocklistRepositoryImpl(
                    get(),  // BlocklistClient
                    get(),  // MetadataManager
                    get(),  // BlocklistStorage
                    get()   // AppLogger
                )
            }

            single<IpCheckerService> {
                IpCheckerServiceImpl(get())
            }

            single<SanityCheckerService> {
                SanityCheckerServiceImpl(
                    get(),  // MetadataManager
                    get(),  // BlocklistStorage
                    get(),  // AppLogger
                    get()   // AppConfig
                )
            }
        })
    }
}
