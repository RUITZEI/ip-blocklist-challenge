package com.ruitzei.blocklist.presentation

import com.ruitzei.logger.AppLogger
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject

fun Application.configureRouting() {
    val logger: AppLogger by inject()

    routing {
        get("/ping") {
            logger.info("Ping received")
            call.respond("ok")
        }
    }
}
