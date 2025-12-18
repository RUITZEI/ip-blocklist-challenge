package com.ruitzei.infrastructure.scheduler

import com.ruitzei.logger.AppLogger
import com.ruitzei.blocklist.service.BlocklistSyncService
import com.ruitzei.blocklist.service.SanityCheckerService
import com.ruitzei.config.AppConfig
import io.ktor.server.application.*
import kotlinx.coroutines.*
import org.koin.ktor.ext.inject
import kotlin.time.Duration.Companion.minutes

/**
 * Configure scheduled background tasks
 */
fun Application.configureScheduledTasks() {
    val blocklistSyncService: BlocklistSyncService by inject()
    val sanityCheckerService: SanityCheckerService by inject()
    val logger: AppLogger by inject()
    val config: AppConfig by inject()

    monitor.subscribe(ApplicationStarted) {
        logger.info("Application started - scheduling background tasks")

        launch {
            runBlocklistSync(blocklistSyncService, logger, sanityCheckerService, config)
        }
    }

    monitor.subscribe(ApplicationStopped) {
        logger.info("Application stopping - background tasks will be cancelled")
    }
}

/**
 * Runs the blocklist sync periodically
 */
private suspend fun runBlocklistSync(
    blocklistSyncService: BlocklistSyncService,
    logger: AppLogger,
    sanityCheckerService: SanityCheckerService,
    config: AppConfig
) {
    delay(config.sync.initialDelaySeconds * 1000)

    while (true) {
        try {
            logger.info("Running scheduled blocklist sync...")
            blocklistSyncService()
            logger.info("Scheduled blocklist sync completed")
        } catch (e: CancellationException) {
            logger.info("Scheduled task cancelled")
            throw e
        } catch (e: Exception) {
            logger.error("Scheduled blocklist sync failed: ${e.message}", e)
        }

        try {
            logger.info("Starting Sanity Check")
            sanityCheckerService()
            logger.info("Sanity check completed")
        } catch (e: CancellationException) {
            logger.info("Sanity check task cancelled")
            throw e
        } catch (e: Exception) {
            logger.error("Sanity check sync failed: ${e.message}", e)
        }

        delay(config.sync.intervalMinutes.minutes)
    }
}
