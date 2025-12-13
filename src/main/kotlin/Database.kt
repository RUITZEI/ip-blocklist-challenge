package com.ruitzei

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import javax.sql.DataSource
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger

fun Application.configureDatabases() {
    // Create HikariCP DataSource
    val dataSource: DataSource = createHikariDataSource()

    // Initialize services with DataSource
    val cityService = CityService(dataSource)
    val ipsumService = IpsumService(dataSource)

    // Register in Koin
    org.koin.core.context.GlobalContext.get().apply {
        declare(dataSource)
        declare(cityService)
        declare(ipsumService)
    }

    // Shutdown hook for graceful pool closure
    environment.monitor.subscribe(ApplicationStopped) {
        log.info("Shutting down HikariCP connection pool...")
        if (dataSource is com.zaxxer.hikari.HikariDataSource) {
            dataSource.close()
            log.info("HikariCP pool closed successfully")
        }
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