package com.ruitzei

import com.ruitzei.real.SyncMetadataDao
import com.ruitzei.real.metadata.SyncMetadataDaoImpl
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import javax.sql.DataSource
import org.koin.dsl.module
import org.koin.ktor.ext.inject
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger

fun Application.configureDatabases() {
    // Create and register DataSource in Koin
    val dataSource: DataSource = createHikariDataSource()
    org.koin.core.context.GlobalContext.get().declare(dataSource)

    // Get services from Koin (they'll be created with injected dependencies)
    val cityService by inject<CityService>()
    val ipsumService by inject<IpsumService>()
    val httpClient by inject<io.ktor.client.HttpClient>()
    val syncMetadataDao by inject<SyncMetadataDao>()

    // Shutdown hooks for graceful cleanup
    environment.monitor.subscribe(ApplicationStopped) {
        log.info("Shutting down resources...")

        // Close HikariCP pool
        if (dataSource is com.zaxxer.hikari.HikariDataSource) {
            dataSource.close()
            log.info("HikariCP pool closed")
        }

        // Close HTTP client
        httpClient.close()
        log.info("HTTP client closed")
    }

    routing {

        // Create city
        post("/cities") {
            val city = call.receive<City>()
            val id = cityService.create(city)
            call.respond(HttpStatusCode.Created, id)
        }

        // Read city
        get("/cities/{id}") {
            val id = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid ID")
            try {
                val city = cityService.read(id)
                call.respond(HttpStatusCode.OK, city)
            } catch (e: Exception) {
                call.respond(HttpStatusCode.NotFound)
            }
        }

        // Update city
        put("/cities/{id}") {
            val id = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid ID")
            val user = call.receive<City>()
            cityService.update(id, user)
            call.respond(HttpStatusCode.OK)
        }

        // Delete city
        delete("/cities/{id}") {
            val id = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid ID")
            cityService.delete(id)
            call.respond(HttpStatusCode.OK)
        }
    }
}