package com.ruitzei.logger

import io.ktor.util.logging.Logger


class CustomerLogger(private val logger: Logger): AppLogger {
    override fun info(message: String) {
        logger.info(message)
    }

    override fun error(msg: String, ex: Throwable?) {
        logger.error(msg)
    }
}