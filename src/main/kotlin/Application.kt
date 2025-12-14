package com.ruitzei

import com.ruitzei.real.presentation.blockListCheckerRouting
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*

fun main(args: Array<String>) {
    // Read PORT from environment (Railway, Heroku, etc.) or default to 8080
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    println("Starting server on port: $port")

    embeddedServer(Netty, port = port, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    configureFrameworks()
    configureSerialization()
    configureDatabases()
    configureRouting()
    configureIpsumRouting()
    blockListCheckerRouting()
}
