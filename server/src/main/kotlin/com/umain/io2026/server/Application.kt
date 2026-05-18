package com.umain.io2026.server

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import org.slf4j.event.Level

/**
 * Entry point for the Compose-Remote demo server.
 *
 * Run with `./gradlew run` (the `application` plugin in `build.gradle.kts`
 * points `main` here). The Android client reads
 * `umain.server.baseUrl=http://10.0.2.2:8080` from the app's
 * `gradle.properties` and pulls the layout bytes from this process via
 * `GET /ui/profile?layout=…`.
 *
 * The CIO engine is chosen for parity with the client side — both ends
 * use the same Ktor 3.x line, which keeps surprises out of the wire
 * format on the way through.
 */
fun main() {
    embeddedServer(CIO, port = 8080, host = "0.0.0.0", module = Application::module).start(wait = true)
}

fun Application.module() {
    install(CallLogging) { level = Level.INFO }
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            call.respond(HttpStatusCode.InternalServerError, "Internal error: ${cause.message}")
        }
    }
    routing {
        get("/") {
            call.respondText(
                "Compose-Remote demo server. Try /ui/profile?layout=classic",
                ContentType.Text.Plain,
            )
        }
        profileUiRoutes()
    }
}
