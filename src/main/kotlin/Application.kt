package com.ruitzei

import com.ruitzei.real.presentation.blockListCheckerRouting
import io.ktor.server.application.*
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.*

fun main(args: Array<String>) {
    EngineMain.main(args)
//    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
//    embeddedServer(Netty, port = port, host = "0.0.0.0", module = Application::module)
//        .start(wait = true)
}

fun Application.module() {
    configureFrameworks()
    configureDatabases()
    configureScheduledTasks()  // Start background tasks
    configureRouting()
    blockListCheckerRouting()
}
