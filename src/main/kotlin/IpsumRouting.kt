package com.ruitzei

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject

fun Application.configureIpsumRouting() {
    val ipsumService by inject<IpsumService>()

    routing {
        route("/ipsum") {
            // Check if update is needed (doesn't download)
            get("/check") {
                val result = ipsumService.checkForUpdates()
                call.respond(HttpStatusCode.OK, result)
            }

            // Get current metadata from database
            get("/metadata") {
                val metadata = ipsumService.getMetadata()
                if (metadata != null) {
                    call.respond(HttpStatusCode.OK, metadata)
                } else {
                    call.respond(
                        HttpStatusCode.NotFound,
                        mapOf("message" to "No ipsum data found. Call /ipsum/update first.")
                    )
                }
            }

            // Force download and update
            post("/update") {
                val checkResult = ipsumService.checkForUpdates()

                if (checkResult.needsUpdate) {
                    val ips = ipsumService.downloadAndProcess()
                    call.respond(
                        HttpStatusCode.OK,
                        UpdateResult(
                            message = "Downloaded and updated",
                            reason = checkResult.reason,
                            ipCount = ips.size,
                            newEtag = checkResult.remoteEtag,
                            sample = ips.take(5)
                        )
                    )
                } else {
                    call.respond(
                        HttpStatusCode.OK,
                        UpdateResult(
                            message = "Already up to date",
                            reason = checkResult.reason,
                            etag = checkResult.localEtag
                        )
                    )
                }
            }

            // Smart update - only downloads if needed
            post("/sync") {
                val checkResult = ipsumService.checkForUpdates()

                if (checkResult.needsUpdate) {
                    log.info("Syncing ipsum: ${checkResult.reason}")
                    val ips = ipsumService.downloadAndProcess()
                    call.respond(
                        HttpStatusCode.OK,
                        SyncResult(
                            updated = true,
                            reason = checkResult.reason,
                            ipCount = ips.size,
                            oldEtag = checkResult.localEtag,
                            newEtag = checkResult.remoteEtag
                        )
                    )
                } else {
                    log.info("Ipsum already up to date")
                    call.respond(
                        HttpStatusCode.OK,
                        SyncResult(
                            updated = false,
                            reason = checkResult.reason,
                            oldEtag = checkResult.localEtag,
                            newEtag = checkResult.remoteEtag
                        )
                    )
                }
            }
        }
    }
}
