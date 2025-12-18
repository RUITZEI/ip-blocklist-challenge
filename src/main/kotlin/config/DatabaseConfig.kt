package com.ruitzei.config

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.*

data class DatabaseSettings(
    val jdbcUrl: String,
    val username: String,
    val password: String,
    val driverClassName: String
)

fun Application.createHikariDataSource(appConfig: AppConfig): HikariDataSource {
    val settings = getDatabaseSettings(appConfig)
    val hikariPoolConfig = appConfig.database.hikari

    val config = HikariConfig().apply {
        jdbcUrl = settings.jdbcUrl
        username = settings.username
        password = settings.password
        driverClassName = settings.driverClassName

        maximumPoolSize = hikariPoolConfig.maximumPoolSize
        minimumIdle = hikariPoolConfig.minimumIdle
        connectionTimeout = hikariPoolConfig.connectionTimeoutMs
        idleTimeout = hikariPoolConfig.idleTimeoutMs
        maxLifetime = hikariPoolConfig.maxLifetimeMs

        connectionTestQuery = "SELECT 1"
        validationTimeout = hikariPoolConfig.validationTimeoutMs
        poolName = "MuunHikariPool"
        isAutoCommit = true

        leakDetectionThreshold = hikariPoolConfig.leakDetectionThresholdMs

        log.info("HikariCP initialized: maxPoolSize=$maximumPoolSize, minIdle=$minimumIdle")
    }

    return HikariDataSource(config)
}

fun Application.getDatabaseSettings(appConfig: AppConfig): DatabaseSettings {
    log.info("Connecting to PostgresSQL: ${appConfig.database.url}")

    return DatabaseSettings(
        jdbcUrl = appConfig.database.url,
        username = appConfig.database.user,
        password = appConfig.database.password,
        driverClassName = "org.postgresql.Driver"
    )
}
