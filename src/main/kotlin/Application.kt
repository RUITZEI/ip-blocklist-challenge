package com.ruitzei

import com.ruitzei.real.presentation.blockListCheckerRouting
import io.ktor.server.application.*
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.*

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureFrameworks()
    configureDatabases()
    configureScheduledTasks()  // Start background tasks
    configureRouting()
    blockListCheckerRouting()
}
