package com.ruitzei

import com.ruitzei.logger.AppLogger
import com.ruitzei.logger.CustomerLogger
import com.ruitzei.prueba.Prueba
import com.ruitzei.prueba.PruebaImpl
import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger

fun Application.configureFrameworks() {
    install(Koin) {
        slf4jLogger()
        modules(module {
            single<AppLogger> {
                CustomerLogger(logger = log)
            }
            single<HelloService> {
                HelloService {
                    println(environment.log.info("Hello, World!"))
                }
            }
            single<Prueba> {
                PruebaImpl()
            }
            // IpsumService will be registered from Database.kt
            // after database connection is established
        })
    }
}
