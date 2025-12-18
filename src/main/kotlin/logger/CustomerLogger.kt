package com.ruitzei.logger

import io.ktor.util.logging.Logger


class CustomerLogger(private val logger: Logger): AppLogger {
    override fun info(message: String) {
        logger.info(message)
    }

    override fun error(msg: String, throwable: Throwable?) {
        if (throwable != null) {
            logger.error(msg, throwable)
        } else {
            logger.error(msg)
        }
    }

    override fun warn(message: String) {
        logger.warn(message)
    }
}