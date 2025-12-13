package com.ruitzei

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.sql.Connection
import java.sql.DriverManager
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger

fun Application.configureDatabases() {
    // Read from environment variable first, then fall back to config file
    val envEmbedded = System.getenv("KTOR_DATABASE_EMBEDDED")
    val configEmbedded = environment.config.propertyOrNull("database.embedded")?.getString()
    val embeddedStr = envEmbedded ?: configEmbedded
    log.info("Environment KTOR_DATABASE_EMBEDDED: $envEmbedded")
    log.info("Config database.embedded: $configEmbedded")
    log.info("Final embedded value: $embeddedStr")
    val useEmbedded = embeddedStr?.toBoolean() ?: true
    log.info("Using embedded database: $useEmbedded")
    val dbConnection: Connection = connectToPostgres(embedded = useEmbedded)
    val cityService = CityService(dbConnection)
    val ipsumService = IpsumService(dbConnection)

    // Register IpsumService in Koin
    org.koin.core.context.GlobalContext.get().declare(ipsumService)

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
/**
 * Makes a connection to a Postgres database.
 *
 * In order to connect to your running Postgres process,
 * please specify the following parameters in your configuration file:
 * - postgres.url -- Url of your running database process.
 * - postgres.user -- Username for database connection
 * - postgres.password -- Password for database connection
 *
 * If you don't have a database process running yet, you may need to [download]((https://www.postgresql.org/download/))
 * and install Postgres and follow the instructions [here](https://postgresapp.com/).
 * Then, you would be able to edit your url,  which is usually "jdbc:postgresql://host:port/database", as well as
 * user and password values.
 *
 *
 * @param embedded -- if [true] defaults to an embedded database for tests that runs locally in the same process.
 * In this case you don't have to provide any parameters in configuration file, and you don't have to run a process.
 *
 * @return [Connection] that represent connection to the database. Please, don't forget to close this connection when
 * your application shuts down by calling [Connection.close]
 * */
fun Application.connectToPostgres(embedded: Boolean): Connection {
    Class.forName("org.postgresql.Driver")
    if (embedded) {
        log.info("Using embedded H2 database for testing; replace this flag to use postgres")
        return DriverManager.getConnection("jdbc:h2:mem:test;DB_CLOSE_DELAY=-1", "root", "")
    } else {
        // Read from environment variables first, then fall back to config
        val url = System.getenv("KTOR_POSTGRES_URL")
            ?: environment.config.property("postgres.url").getString()
        val user = System.getenv("KTOR_POSTGRES_USER")
            ?: environment.config.property("postgres.user").getString()
        val password = System.getenv("KTOR_POSTGRES_PASSWORD")
            ?: environment.config.property("postgres.password").getString()

        log.info("Connecting to postgres database at $url with user $user")
        return DriverManager.getConnection(url, user, password)
    }
}