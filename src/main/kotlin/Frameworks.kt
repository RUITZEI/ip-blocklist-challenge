package com.ruitzei

import com.ruitzei.logger.AppLogger
import com.ruitzei.logger.CustomerLogger
import com.ruitzei.prueba.Prueba
import com.ruitzei.prueba.PruebaImpl
import com.ruitzei.real.SyncMetadataDao
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.blocklist.BlocklistDaoImpl
import com.ruitzei.real.metadata.SyncMetadata
import com.ruitzei.real.metadata.SyncMetadataDaoImpl
import io.ktor.client.*
import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger
import javax.sql.DataSource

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
            single<CityService> {
                CityService(get())
            }

            single<IpsumService> {
                IpsumService(get(), get())
            }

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

            single<HelloService> {
                HelloService {
                    println(environment.log.info("Hello, World!"))
                }
            }

            single<Prueba> {
                PruebaImpl()
            }
        })
    }
}
