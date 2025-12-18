package com.ruitzei.blocklist.presentation

import com.ruitzei.blocklist.service.IpCheckerService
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
                ipCheckerService(ip)?.let {
                    call.respondText(it.toString())
                } ?: run {
                    call.respond(HttpStatusCode.ServiceUnavailable)
                }
            } else {
                call.respond(HttpStatusCode.BadRequest)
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
