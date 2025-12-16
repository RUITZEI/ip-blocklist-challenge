package com.ruitzei.real.presentation

import com.ruitzei.real.service.IpCheckerService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject

fun Application.blockListCheckerRouting() {
    val ipCheckerService: IpCheckerService by inject()

    routing {
        get("/checker/{ip}") {
            val ip = call.parameters["ip"]
            val isValidIP = ip?.isValidIPv4()


            if (isValidIP == true) {
                try {
                    val isBlocked = ipCheckerService.isBlocked(ip).toString()
                    call.respondText(isBlocked)
                } catch (e: IllegalStateException) {
                    call.respond(HttpStatusCode.ServiceUnavailable)
                }
            } else {
                call.respondText("Not a valid IP", status = HttpStatusCode.BadRequest)
            }
        }
    }
}

fun String.isValidIPv4(): Boolean {
    val ipv4Regex = Regex(
        "^((25[0-5]|(2[0-4]|1\\d|[1-9]|)\\d)\\.?\\b){4}$"
    )
    return ipv4Regex.matches(this)
}