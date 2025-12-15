package com.ruitzei

import com.ruitzei.logger.AppLogger
import com.ruitzei.logger.CustomerLogger
import com.ruitzei.real.*
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.blocklist.BlocklistDaoImpl
import com.ruitzei.real.metadata.SyncMetadataDaoImpl
import com.ruitzei.real.service.IpCheckerService
import com.ruitzei.real.service.IpCheckerServiceImpl
import com.ruitzei.real.service.SanityCheckerService
import com.ruitzei.real.service.SanityCheckerServiceImpl
import io.ktor.client.*
import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger

fun Application.configureFrameworks() {
    install(Koin) {
        slf4jLogger()
        modules(module {
            // Infrastructure - HttpClient (singleton, shared across app)
            single<HttpClient> {
                createHttpClient()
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
                BlocklistClientImpl(get())
            }

            single<BlocklistCache> {
                BlockListCacheImpl()
            }

            single<BlockListRepository> {
                BlocklistRepositoryImpl(
                    get(), get(), get(), get(), get(),
                )
            }

            single<IpCheckerService> {
                IpCheckerServiceImpl(get())
            }

            single<SanityCheckerService> {
                SanityCheckerServiceImpl(get(), get(), get(), get())
            }
        })
    }
}
