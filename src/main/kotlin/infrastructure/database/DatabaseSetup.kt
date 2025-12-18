package com.ruitzei.infrastructure.database

import com.ruitzei.config.AppConfig
import com.ruitzei.config.createHikariDataSource
import io.ktor.client.HttpClient
import io.ktor.server.application.*
import org.koin.core.context.GlobalContext
import org.koin.ktor.ext.inject
import javax.sql.DataSource

fun Application.configureDatabases() {
    val appConfig by inject<AppConfig>()

    val dataSource: DataSource = createHikariDataSource(appConfig)
    GlobalContext.get().declare(dataSource)

    val httpClient by inject<HttpClient>()

    monitor.subscribe(ApplicationStopped) {
        log.info("Shutting down resources...")

        if (dataSource is com.zaxxer.hikari.HikariDataSource) {
            dataSource.close()
            log.info("HikariCP pool closed")
        }

        httpClient.close()
        log.info("HTTP client closed")
    }
}
