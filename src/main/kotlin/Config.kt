package com.ruitzei

import io.ktor.server.application.*

/**
 * Root application configuration
 */
data class AppConfig(
    val http: HttpConfig,
    val database: DatabaseConfig,
    val blocklist: BlocklistConfig,
    val sync: SyncConfig
)

/**
 * HTTP client and server configuration
 */
data class HttpConfig(
    val server: ServerConfig,
    val client: ClientConfig,
    val retry: RetryConfig
)

data class ServerConfig(
    val port: Int
)

data class ClientConfig(
    val maxConnectionsCount: Int,
    val maxConnectionsPerRoute: Int,
    val connectTimeoutMs: Long,
    val requestTimeoutMs: Long,
    val socketTimeoutMs: Long
)

data class RetryConfig(
    val maxRetries: Int,
    val initialDelayMs: Long,
    val maxDelayMs: Long,
    val factor: Double,
    val jitterMs: Long
)

/**
 * Database configuration
 */
data class DatabaseConfig(
    val embedded: Boolean,
    val url: String,
    val user: String,
    val password: String,
    val hikari: HikariPoolConfig
)

data class HikariPoolConfig(
    val maximumPoolSize: Int,
    val minimumIdle: Int,
    val connectionTimeoutMs: Long,
    val idleTimeoutMs: Long,
    val maxLifetimeMs: Long,
    val validationTimeoutMs: Long,
    val leakDetectionThresholdMs: Long
)

/**
 * Blocklist sync and validation configuration
 */
data class BlocklistConfig(
    val maxDataAgeMinutes: Long,
    val consecutiveFailureThreshold: Int,
    val url: String
)

/**
 * Sync scheduling configuration
 */
data class SyncConfig(
    val initialDelaySeconds: Long,
    val intervalMinutes: Long
)

/**
 * Load configuration from environment variables and application.yaml
 * Priority: ENV > YAML > defaults
 */
fun Application.loadConfig(): AppConfig {
    val config = environment.config

    return AppConfig(
        http = HttpConfig(
            server = ServerConfig(
                port = getEnvInt("PORT")
                    ?: config.propertyOrNull("ktor.deployment.port")?.getString()?.toIntOrNull()
                    ?: 8080
            ),
            client = ClientConfig(
                maxConnectionsCount = getEnvInt("HTTP_MAX_CONNECTIONS")
                    ?: config.propertyOrNull("http.client.maxConnectionsCount")?.getString()?.toIntOrNull()
                    ?: 100,
                maxConnectionsPerRoute = getEnvInt("HTTP_MAX_CONNECTIONS_PER_ROUTE")
                    ?: config.propertyOrNull("http.client.maxConnectionsPerRoute")?.getString()?.toIntOrNull()
                    ?: 20,
                connectTimeoutMs = getEnvLong("HTTP_CONNECT_TIMEOUT_MS")
                    ?: config.propertyOrNull("http.client.connectTimeoutMs")?.getString()?.toLongOrNull()
                    ?: 10_000,
                requestTimeoutMs = getEnvLong("HTTP_REQUEST_TIMEOUT_MS")
                    ?: config.propertyOrNull("http.client.requestTimeoutMs")?.getString()?.toLongOrNull()
                    ?: 60_000,
                socketTimeoutMs = getEnvLong("HTTP_SOCKET_TIMEOUT_MS")
                    ?: config.propertyOrNull("http.client.socketTimeoutMs")?.getString()?.toLongOrNull()
                    ?: 30_000
            ),
            retry = RetryConfig(
                maxRetries = getEnvInt("HTTP_RETRY_MAX_RETRIES")
                    ?: config.propertyOrNull("http.retry.maxRetries")?.getString()?.toIntOrNull()
                    ?: 3,
                initialDelayMs = getEnvLong("HTTP_RETRY_INITIAL_DELAY_MS")
                    ?: config.propertyOrNull("http.retry.initialDelayMs")?.getString()?.toLongOrNull()
                    ?: 1000,
                maxDelayMs = getEnvLong("HTTP_RETRY_MAX_DELAY_MS")
                    ?: config.propertyOrNull("http.retry.maxDelayMs")?.getString()?.toLongOrNull()
                    ?: 10_000,
                factor = getEnvDouble("HTTP_RETRY_FACTOR")
                    ?: config.propertyOrNull("http.retry.factor")?.getString()?.toDoubleOrNull()
                    ?: 2.0,
                jitterMs = getEnvLong("HTTP_RETRY_JITTER_MS")
                    ?: config.propertyOrNull("http.retry.jitterMs")?.getString()?.toLongOrNull()
                    ?: 500
            )
        ),
        database = DatabaseConfig(
            embedded = getEnvBoolean("KTOR_DATABASE_EMBEDDED")
                ?: config.propertyOrNull("database.embedded")?.getString()?.toBoolean()
                ?: false,
            url = getEnv("KTOR_POSTGRES_URL")
                ?: config.propertyOrNull("postgres.url")?.getString()
                ?: "jdbc:postgresql://localhost/default",
            user = getEnv("KTOR_POSTGRES_USER")
                ?: config.propertyOrNull("postgres.user")?.getString()
                ?: "username",
            password = getEnv("KTOR_POSTGRES_PASSWORD")
                ?: config.propertyOrNull("postgres.password")?.getString()
                ?: "password",
            hikari = HikariPoolConfig(
                maximumPoolSize = getEnvInt("DB_HIKARI_MAX_POOL_SIZE")
                    ?: config.propertyOrNull("database.hikari.maximumPoolSize")?.getString()?.toIntOrNull()
                    ?: 10,
                minimumIdle = getEnvInt("DB_HIKARI_MIN_IDLE")
                    ?: config.propertyOrNull("database.hikari.minimumIdle")?.getString()?.toIntOrNull()
                    ?: 5,
                connectionTimeoutMs = getEnvLong("DB_HIKARI_CONNECTION_TIMEOUT_MS")
                    ?: config.propertyOrNull("database.hikari.connectionTimeoutMs")?.getString()?.toLongOrNull()
                    ?: 30000,
                idleTimeoutMs = getEnvLong("DB_HIKARI_IDLE_TIMEOUT_MS")
                    ?: config.propertyOrNull("database.hikari.idleTimeoutMs")?.getString()?.toLongOrNull()
                    ?: 600000,
                maxLifetimeMs = getEnvLong("DB_HIKARI_MAX_LIFETIME_MS")
                    ?: config.propertyOrNull("database.hikari.maxLifetimeMs")?.getString()?.toLongOrNull()
                    ?: 1800000,
                validationTimeoutMs = getEnvLong("DB_HIKARI_VALIDATION_TIMEOUT_MS")
                    ?: config.propertyOrNull("database.hikari.validationTimeoutMs")?.getString()?.toLongOrNull()
                    ?: 5000,
                leakDetectionThresholdMs = getEnvLong("DB_HIKARI_LEAK_DETECTION_THRESHOLD_MS")
                    ?: config.propertyOrNull("database.hikari.leakDetectionThresholdMs")?.getString()?.toLongOrNull()
                    ?: 0
            )
        ),
        blocklist = BlocklistConfig(
            maxDataAgeMinutes = getEnvLong("BLOCKLIST_MAX_DATA_AGE_MINUTES")
                ?: config.propertyOrNull("blocklist.maxDataAgeMinutes")?.getString()?.toLongOrNull()
                ?: 60,
            consecutiveFailureThreshold = getEnvInt("BLOCKLIST_CONSECUTIVE_FAILURE_THRESHOLD")
                ?: config.propertyOrNull("blocklist.consecutiveFailureThreshold")?.getString()?.toIntOrNull()
                ?: 5,
            url = getEnv("BLOCKLIST_URL")
                ?: config.propertyOrNull("blocklist.url")?.getString()
                ?: "https://raw.githubusercontent.com/stamparm/ipsum/master/levels/1.txt",
        ),
        sync = SyncConfig(
            initialDelaySeconds = getEnvLong("SYNC_INITIAL_DELAY_SECONDS")
                ?: config.propertyOrNull("sync.initialDelaySeconds")?.getString()?.toLongOrNull()
                ?: 10,
            intervalMinutes = getEnvLong("SYNC_INTERVAL_MINUTES")
                ?: config.propertyOrNull("sync.intervalMinutes")?.getString()?.toLongOrNull()
                ?: 15
        )
    )
}

// Helper functions for environment variable loading
private fun getEnv(name: String): String? = System.getenv(name)

private fun getEnvInt(name: String): Int? = System.getenv(name)?.toIntOrNull()

private fun getEnvLong(name: String): Long? = System.getenv(name)?.toLongOrNull()

private fun getEnvDouble(name: String): Double? = System.getenv(name)?.toDoubleOrNull()

private fun getEnvBoolean(name: String): Boolean? = System.getenv(name)?.toBoolean()
