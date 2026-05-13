package com.umain.io2026.platform.remote

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.remote.creation.compose.ExperimentalRemoteCreationComposeApi
import androidx.compose.remote.creation.compose.capture.rememberRemoteDocument
import androidx.compose.remote.player.core.RemoteDocument
import androidx.compose.remote.player.view.RemoteComposePlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Compose-side host for the [RewardsBadgeRemoteDoc] Compose Remote document.
 *
 * Lifecycle:
 *  1. [rememberRemoteDocument] runs [RewardsBadgeRemoteDoc] in a virtual
 *     display once per parameter change and returns a `MutableState<CoreDocument?>`.
 *     The state starts `null` while the document is being captured on a
 *     background coroutine, then flips to a populated [androidx.compose.remote.core.CoreDocument]
 *     when the capture lands.
 *  2. While the document is null we draw a fixed-size empty Box so the
 *     surrounding layout doesn't jump when the badge arrives.
 *  3. Once the document is ready we wrap it in [RemoteDocument] (the player
 *     core's transport type) and hand it to a [RemoteComposePlayer] view —
 *     hosted inside an [AndroidView] so the rest of the screen stays
 *     Compose-native. The `update` block re-attaches the document if the
 *     parameters change, which lets the badge animate as the user's points
 *     climb across tier thresholds.
 *
 * Why the `AndroidView` route: `remote-player-compose`'s
 * `RemoteDocumentPlayer` is the official Compose wrapper, but every entry
 * point in that artifact is `@RestrictTo(LIBRARY_GROUP)` in the current
 * alpha. The View-backed `RemoteComposePlayer.setDocument(RemoteDocument)`
 * call is fully public, so it stays under the lint baseline. When the
 * Compose wrapper graduates, the body of this composable shrinks to a
 * single `RemoteDocumentPlayer(...)` call.
 *
 * Known alpha noise: the Compose Remote compiler plugin emits two
 * `Calling a UI Composable …` warnings for [Box] / [AndroidView] inside
 * this function. The applier inference treats every reference to a
 * `@RemoteComposable` (even one trapped behind a lambda) as if the
 * surrounding scope were RemoteCompose-typed. Tracked upstream; ignoring
 * here so the warnings don't drown out real issues.
 *
 * @param tier The user's current tier label.
 * @param points The user's current loyalty points balance.
 * @param accent The tier-ring colour, forwarded to [RewardsBadgeRemoteDoc].
 * @param sizeDp The on-screen square size of the badge in dp. The remote
 *   document is authored at logical 200×200, scaled by the player.
 * @param modifier The Compose modifier applied to the hosting [AndroidView].
 */
@SuppressLint("RestrictedApi")
@OptIn(ExperimentalRemoteCreationComposeApi::class)
@Composable
fun RewardsBadge(
    tier: String,
    points: Int,
    accent: Color,
    sizeDp: Int = 200,
    modifier: Modifier = Modifier,
) {
    val docState =
        rememberRemoteDocument(content = { RewardsBadgeRemoteDoc(tier = tier, points = points, accent = accent) })
    val coreDocument by docState

    if (coreDocument == null) {
        Box(modifier = modifier.size(sizeDp.dp))
        return
    }

    val remoteDocument = RemoteDocument(coreDocument!!)
    AndroidView(
        modifier = modifier.size(sizeDp.dp),
        factory = { context -> RemoteComposePlayer(context) },
        update = { player -> player.setDocument(remoteDocument) },
    )
}
