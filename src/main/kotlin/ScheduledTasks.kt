package com.ruitzei

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.BlockListRepository
import com.ruitzei.real.service.SanityCheckerService
import io.ktor.server.application.*
import kotlinx.coroutines.*
import org.koin.ktor.ext.inject
import kotlin.time.Duration.Companion.minutes

/**
 * Configure scheduled background tasks
 */
fun Application.configureScheduledTasks() {
    val repository: BlockListRepository by inject()
    val sanityCheckerService: SanityCheckerService by inject()
    val logger: AppLogger by inject()
    val config: AppConfig by inject()

    // Subscribe to application lifecycle
    monitor.subscribe(ApplicationStarted) {
        logger.info("🚀 Application started - scheduling background tasks")

        // Launch the periodic task in a coroutine
        CoroutineScope(Dispatchers.Default + SupervisorJob()).launch {
            runBlocklistSync(repository, logger, sanityCheckerService, config)
        }
    }

    monitor.subscribe(ApplicationStopped) {
        logger.info("🛑 Application stopping - background tasks will be cancelled")
    }
}

/**
 * Runs the blocklist sync periodically
 */
private suspend fun runBlocklistSync(
    repository: BlockListRepository,
    logger: AppLogger,
    sanityCheckerService: SanityCheckerService,
    config: AppConfig
) {
    // Initial delay before first run (e.g., wait for app to fully initialize)
    delay(config.sync.initialDelaySeconds * 1000)

    while (true) {
        try {
            logger.info("⏰ Running scheduled blocklist sync...")
            repository.test()
            logger.info("✅ Scheduled blocklist sync completed")
            sanityCheckerService.check()
            logger.info("✅ Sanity check completed")
        } catch (e: CancellationException) {
            logger.info("Scheduled task cancelled")
            throw e // Re-throw to properly cancel the coroutine
        } catch (e: Exception) {
            logger.error("❌ Scheduled blocklist sync failed: ${e.message}", e)
        }

        delay(config.sync.intervalMinutes.minutes)
    }
}
