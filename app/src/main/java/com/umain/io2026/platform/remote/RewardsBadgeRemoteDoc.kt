@file:OptIn(androidx.compose.remote.creation.compose.ExperimentalRemoteCreationComposeApi::class)

package com.umain.io2026.platform.remote

import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteArrangement
import androidx.compose.remote.creation.compose.layout.RemoteBox
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteText
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.background
import androidx.compose.remote.creation.compose.modifier.fillMaxSize
import androidx.compose.remote.creation.compose.modifier.padding
import androidx.compose.remote.creation.compose.modifier.size
import androidx.compose.remote.creation.compose.state.RemoteColor
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * The Compose Remote document for the rewards-tier badge.
 *
 * Authored with the Compose Remote DSL (`RemoteBox`, `RemoteColumn`,
 * `RemoteText`, `RemoteModifier`…). The output is **not** rendered inline:
 * `captureSingleRemoteDocument` walks this composable in a virtual display
 * and emits a portable byte buffer that any Compose Remote player can host —
 * a Wear watch face, an Android Auto cluster, a kiosk, another app. The
 * showcase plays it back on-device via
 * [com.umain.io2026.platform.remote.RewardsBadge] so the difference between
 * "this Compose call" and "this serialised document" is visible end to end.
 *
 * Why a separate composable: nodes inside `@RemoteComposable` must come from
 * the `androidx.compose.remote.creation.compose.*` package — regular Compose
 * UI nodes (`Box`, `Text`, …) cannot be mixed in. Keeping the document in
 * its own file makes the boundary obvious.
 *
 * @param tier The user's current tier label (e.g. `Bronze`, `Gold`).
 * @param points The user's current loyalty points balance.
 * @param accent The accent colour of the tier ring — passed in from the
 *   theme so the host palette stays in sync with the rest of the app.
 */
@Composable
@RemoteComposable
fun RewardsBadgeRemoteDoc(
    tier: String,
    points: Int,
    accent: Color,
) {
    RemoteBox(
        modifier =
            RemoteModifier
                .fillMaxSize()
                .background(Color(0xFF1F1A17)),
        contentAlignment = RemoteAlignment.Center,
    ) {
        RemoteBox(
            modifier =
                RemoteModifier
                    .size(180.rdp)
                    .background(accent),
            contentAlignment = RemoteAlignment.Center,
        ) {
            RemoteColumn(
                modifier = RemoteModifier.padding(16.rdp),
                verticalArrangement = RemoteArrangement.Center,
                horizontalAlignment = RemoteAlignment.CenterHorizontally,
            ) {
                RemoteText(
                    text = tier.uppercase().rs,
                    color = RemoteColor(Color.Black),
                    fontWeight = FontWeight.Bold,
                )
                RemoteText(
                    text = "$points pts".rs,
                    color = RemoteColor(Color.Black),
                )
            }
        }
    }
}
