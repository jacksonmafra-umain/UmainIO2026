package com.umain.io2026.server.layouts

import androidx.compose.remote.core.CoreDocument
import androidx.compose.remote.core.RcPlatformServices
import androidx.compose.remote.core.RcProfiles
import androidx.compose.remote.creation.CreationDisplayInfo
import androidx.compose.remote.creation.RemoteComposeWriter
import androidx.compose.remote.creation.dsl.RcProfile
import androidx.compose.remote.creation.dsl.RcScope
import androidx.compose.remote.creation.dsl.createRcBuffer
import androidx.compose.remote.creation.profile.Profile
import androidx.compose.remote.creation.profile.RemoteComposeWriterFactory

/**
 * Bridges the pure-JVM `RcScope` authoring DSL in `remote-creation-core`
 * onto the Compose-Remote wire format the Android player consumes.
 *
 * The Android player (`RemoteComposePlayer.setDocument(byte[])`) only
 * accepts documents tagged with the `PROFILE_ANDROIDX` operation set —
 * see [CoreDocument.PROFILE]. We pin that profile here so a server-built
 * document is byte-identical to one captured on-device.
 *
 * `RcPlatformServices.None` is the no-op platform implementation shipped
 * with `remote-core`. It throws on bitmap / path operations the JVM can't
 * meaningfully service, which is fine for these layouts: they're pure
 * text + colored boxes.
 *
 * The [RemoteComposeWriterFactory] passed into [Profile] is required by
 * the constructor but isn't actually invoked by [createRcBuffer] — the
 * DSL builds its own writer through the public `Profile`-only constructor.
 * A stub keeps the surface honest without ever running.
 */
private val androidxProfile: Profile =
    Profile(
        CoreDocument.getDocumentApiLevel(),
        RcProfiles.PROFILE_ANDROIDX,
        RcPlatformServices.None,
        RemoteComposeWriterFactory { displayInfo, profile, callback ->
            RemoteComposeWriter(displayInfo, "", profile, callback)
        },
    )

private val rcProfile = RcProfile(androidxProfile)

/** Logical document size — the player rescales to the host viewport. */
private val displayInfo = CreationDisplayInfo(400, 800, 320)

/**
 * Renders [content] into a Compose-Remote document and returns the
 * portable wire bytes. The returned ByteArray is what the Android side
 * hands to `RemoteDocument(byte[])`.
 */
fun buildRcDocument(content: RcScope.() -> Unit): ByteArray = createRcBuffer(rcProfile, content = content)
