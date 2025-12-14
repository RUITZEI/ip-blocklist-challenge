package com.ruitzei

import com.ruitzei.logger.AppLogger
import com.ruitzei.prueba.Prueba
import com.ruitzei.real.BlockListRepository
import com.ruitzei.real.SyncMetadataDao
import com.ruitzei.real.blocklist.BlocklistDao
import com.ruitzei.real.metadata.MetadataStatus
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject
import java.time.Instant
import java.time.LocalDate

fun Application.configureRouting() {
    val logger: AppLogger by inject()
    val prueba: Prueba by inject()

    routing {
        get("/") {
            call.respondText("Hello World!")

            val syncMetadataDao: SyncMetadataDao by inject()
            val metadata = syncMetadataDao.getIpsumMetadata()
            if (metadata != null) {
                syncMetadataDao.updateMetadata(
                    metadata.copy(
                        eTag = "AAAA-BBBBB-CCCCC",
                        updatedAt = Instant.now(),
                        status = MetadataStatus.EXPIRED
                    )
                )
            }

            val ipsDao: BlocklistDao by inject()
            ipsDao.getAll()

            val repository: BlockListRepository by inject()
            repository.test()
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
                logger.info("Prueba value: ${prueba.probanding()}")
            } else {
                application.environment.log.info("Returning an error")
                call.respondText("Super errro", status = HttpStatusCode.InternalServerError)
            }
        }
    }
}
