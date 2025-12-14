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

fun Application.createHikariDataSource(): HikariDataSource {
    val settings = getDatabaseSettings()
    val config = HikariConfig().apply {
        jdbcUrl = settings.jdbcUrl
        username = settings.username
        password = settings.password
        driverClassName = settings.driverClassName

        maximumPoolSize = if (settings.isEmbedded) 5 else 10
        minimumIdle = if (settings.isEmbedded) 2 else 5
        connectionTimeout = 30000
        idleTimeout = 600000
        maxLifetime = 1800000

        connectionTestQuery = "SELECT 1"
        validationTimeout = 5000
        poolName = "MuunHikariPool"
        isAutoCommit = true

        leakDetectionThreshold = if (settings.isEmbedded) 60000 else 0

        log.info("HikariCP initialized: maxPoolSize=$maximumPoolSize, minIdle=$minimumIdle")
    }

    return HikariDataSource(config)
}

fun Application.getDatabaseSettings(): DatabaseSettings {
    val envEmbedded = System.getenv("KTOR_DATABASE_EMBEDDED")
    val configEmbedded = environment.config.propertyOrNull("database.embedded")?.getString()
    val isEmbedded = (envEmbedded ?: configEmbedded)?.toBoolean() ?: true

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
        // Check for Railway's DATABASE_URL first (try multiple formats)
        val databaseUrl = System.getenv("DATABASE_URL") 
            ?: System.getenv("DATABASE_PUBLIC_URL")
            ?: System.getenv("DATABASE_PRIVATE_URL")

        log.info("DATABASE_URL present: ${databaseUrl != null}")
        log.info("PGHOST present: ${System.getenv("PGHOST") != null}")

        if (databaseUrl != null && databaseUrl.startsWith("postgresql://")) {
            // Parse Railway's DATABASE_URL format: postgresql://user:password@host:port/database
            log.info("Using DATABASE_URL from Railway")
            val uri = java.net.URI(databaseUrl)
            val userInfo = uri.userInfo?.split(":") ?: listOf("", "")
            val port = if (uri.port > 0) uri.port else 5432

            DatabaseSettings(
                jdbcUrl = "jdbc:postgresql://${uri.host}:${port}${uri.path}",
                username = userInfo[0],
                password = userInfo.getOrNull(1) ?: "",
                driverClassName = "org.postgresql.Driver",
                isEmbedded = false
            )
        } else if (System.getenv("PGHOST") != null) {
            // Railway also provides individual PG* environment variables
            log.info("Using Railway PG* environment variables")
            val host = System.getenv("PGHOST")
            val port = System.getenv("PGPORT") ?: "5432"
            val database = System.getenv("PGDATABASE") ?: "railway"
            val user = System.getenv("PGUSER") ?: "postgres"
            val password = System.getenv("PGPASSWORD") ?: ""

            DatabaseSettings(
                jdbcUrl = "jdbc:postgresql://${host}:${port}/${database}",
                username = user,
                password = password,
                driverClassName = "org.postgresql.Driver",
                isEmbedded = false
            )
        } else {
            // Fallback to individual environment variables or config
            log.info("Using individual environment variables for PostgreSQL")
            val url = System.getenv("KTOR_POSTGRES_URL")
                ?: environment.config.property("postgres.url").getString()
            val user = System.getenv("KTOR_POSTGRES_USER")
                ?: environment.config.property("postgres.user").getString()
            val password = System.getenv("KTOR_POSTGRES_PASSWORD")
                ?: environment.config.property("postgres.password").getString()

            log.info("Connecting to: $url")

            DatabaseSettings(
                jdbcUrl = url,
                username = user,
                password = password,
                driverClassName = "org.postgresql.Driver",
                isEmbedded = false
            )
        }
    }
}
