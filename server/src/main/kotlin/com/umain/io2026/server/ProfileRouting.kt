package com.umain.io2026.server

import com.umain.io2026.server.layouts.ProfileLayouts
import com.umain.io2026.server.layouts.buildRcDocument
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import java.util.concurrent.ConcurrentHashMap

/**
 * `GET /ui/profile?layout=classic|minimal|business`
 *
 * Picks a layout builder from [ProfileLayouts], encodes it to the
 * Compose-Remote wire format, and streams the bytes back as a raw
 * `application/octet-stream` payload — exactly what the Android player
 * accepts via `RemoteDocument(byte[])`.
 *
 * Buffers are deterministic for a given layout, so we memoise them
 * on first request. The 3 documents combined are well under a kilobyte
 * each, so a tiny in-memory cache is fine for a demo. Drop the cache if
 * you want to stress-test the encoder on every request.
 */
fun Route.profileUiRoutes() {
    val cache = ConcurrentHashMap<String, ByteArray>()

    get("/ui/profile") {
        val key = call.request.queryParameters["layout"]?.lowercase() ?: "classic"
        val builder = ProfileLayouts[key]
        if (builder == null) {
            call.respond(
                HttpStatusCode.BadRequest,
                "Unknown layout '$key'. Try one of: ${ProfileLayouts.keys.sorted().joinToString()}",
            )
            return@get
        }
        val bytes = cache.computeIfAbsent(key) { buildRcDocument(builder) }
        call.respondBytes(bytes, ContentType.Application.OctetStream)
    }
}
