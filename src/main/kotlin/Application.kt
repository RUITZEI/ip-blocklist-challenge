package com.ruitzei

import com.ruitzei.real.presentation.blockListCheckerRouting
import io.ktor.server.application.*

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {
    configureFrameworks()
    configureSerialization()
    configureDatabases()
    configureRouting()
    configureIpsumRouting()
    blockListCheckerRouting()
}
