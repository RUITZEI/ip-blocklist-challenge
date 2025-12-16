package com.ruitzei

import io.ktor.server.application.*
import org.koin.ktor.ext.inject
import javax.sql.DataSource

fun Application.configureDatabases() {
    val appConfig by inject<AppConfig>()

    // Create and register DataSource in Koin
    val dataSource: DataSource = createHikariDataSource(appConfig)
    org.koin.core.context.GlobalContext.get().declare(dataSource)

    // Get services from Koin (they'll be created with injected dependencies)
    val httpClient by inject<io.ktor.client.HttpClient>()

    // Shutdown hooks for graceful cleanup
    monitor.subscribe(ApplicationStopped) {
        log.info("Shutting down resources...")

        // Close HikariCP pool
        if (dataSource is com.zaxxer.hikari.HikariDataSource) {
            dataSource.close()
            log.info("HikariCP pool closed")
        }

        // Close HTTP client
        httpClient.close()
        log.info("HTTP client closed")
    }
}