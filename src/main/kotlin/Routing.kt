package com.ruitzei

import com.ruitzei.logger.AppLogger
import com.ruitzei.real.BlockListRepository
import com.ruitzei.real.Konstants
import com.ruitzei.real.SyncMetadataDao
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.metadata.MetadataStatus
import io.ktor.client.HttpClient
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject
import java.time.Instant

fun Application.configureRouting() {
    val logger: AppLogger by inject()
    val httpClient: HttpClient by inject()
    val config: AppConfig by inject()

    routing {
        get("/") {
            val response = httpClient.fetchETagWithRetry(Konstants.FILE_URL, config.http.retry)
            logger.info("Response is ${response.orEmpty()}")

            call.respondText("Hello World!")
        }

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
