package com.ruitzei.blocklist.presentation

import com.ruitzei.logger.AppLogger
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject

fun Application.configureRouting() {
    val logger: AppLogger by inject()

    routing {
        get("/probanding") {
            logger.info("LOGEANDOOOOO")
            call.respond(mapOf("hello" to "world"))
        }

        get("/novinha") {
            call.respondText(
                "{" +
                        "\"novinha\": \"Coti\"" +
                        "}"

            )
        }

        get("/hello/{name}") {
            val name = call.parameters["name"]
            if (name != null) {
                application.environment.log.info("Hello $name")
                call.application.environment.log.info("Hello darknes my old friend")
                call.respondText("Hello mister $name!", status = HttpStatusCode.OK)
                logger.info("THIS IS INFORMATIOn")
                logger.error("THIS IS ErroooooOooOoOr")
            } else {
                application.environment.log.info("Returning an error")
                call.respondText("Super errro", status = HttpStatusCode.InternalServerError)
            }
        }
    }
}
