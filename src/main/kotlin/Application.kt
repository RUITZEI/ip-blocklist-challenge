package com.ruitzei

import com.ruitzei.infrastructure.di.configureFrameworks
import com.ruitzei.infrastructure.database.configureDatabases
import com.ruitzei.infrastructure.scheduler.configureScheduledTasks
import com.ruitzei.blocklist.presentation.configureRouting
import com.ruitzei.blocklist.presentation.blockListCheckerRouting
import io.ktor.server.application.*
import io.ktor.server.netty.*

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureFrameworks()
    configureDatabases()
    configureScheduledTasks()
    configureRouting()
    blockListCheckerRouting()
}
