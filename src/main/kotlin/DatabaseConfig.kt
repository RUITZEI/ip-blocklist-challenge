package com.ruitzei

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.*

data class DatabaseSettings(
    val jdbcUrl: String,
    val username: String,
    val password: String,
    val driverClassName: String,
    val isEmbedded: Boolean
)

fun Application.createHikariDataSource(appConfig: AppConfig): HikariDataSource {
    val settings = getDatabaseSettings(appConfig)
    val hikariPoolConfig = appConfig.database.hikari

    val config = HikariConfig().apply {
        jdbcUrl = settings.jdbcUrl
        username = settings.username
        password = settings.password
        driverClassName = settings.driverClassName

        // Use config values, with special handling for embedded mode
        maximumPoolSize = if (settings.isEmbedded) 5 else hikariPoolConfig.maximumPoolSize
        minimumIdle = if (settings.isEmbedded) 2 else hikariPoolConfig.minimumIdle
        connectionTimeout = hikariPoolConfig.connectionTimeoutMs
        idleTimeout = hikariPoolConfig.idleTimeoutMs
        maxLifetime = hikariPoolConfig.maxLifetimeMs

        connectionTestQuery = "SELECT 1"
        validationTimeout = hikariPoolConfig.validationTimeoutMs
        poolName = "MuunHikariPool"
        isAutoCommit = true

        leakDetectionThreshold = if (settings.isEmbedded) 60000 else hikariPoolConfig.leakDetectionThresholdMs

        log.info("HikariCP initialized: maxPoolSize=$maximumPoolSize, minIdle=$minimumIdle")
    }

    return HikariDataSource(config)
}

fun Application.getDatabaseSettings(appConfig: AppConfig): DatabaseSettings {
    val isEmbedded = appConfig.database.embedded

    log.info("Database mode: ${if (isEmbedded) "H2 Embedded" else "PostgreSQL"}")

    return if (isEmbedded) {
        DatabaseSettings(
            jdbcUrl = "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
            username = "root",
            password = "",
            driverClassName = "org.h2.Driver",
            isEmbedded = true
        )
    } else {
        log.info("Connecting to PostgreSQL: ${appConfig.database.url}")

        DatabaseSettings(
            jdbcUrl = appConfig.database.url,
            username = appConfig.database.user,
            password = appConfig.database.password,
            driverClassName = "org.postgresql.Driver",
            isEmbedded = false
        )
    }
}
