package com.umain.io2026.server.layouts

import androidx.compose.remote.creation.dsl.Modifier
import androidx.compose.remote.creation.dsl.RcColumnVerticalPositioning
import androidx.compose.remote.creation.dsl.RcFontWeight
import androidx.compose.remote.creation.dsl.RcHorizontalPositioning
import androidx.compose.remote.creation.dsl.RcRowHorizontalPositioning
import androidx.compose.remote.creation.dsl.RcScope
import androidx.compose.remote.creation.dsl.RcTextAlign
import androidx.compose.remote.creation.dsl.RcVerticalPositioning
import androidx.compose.remote.creation.dsl.background
import androidx.compose.remote.creation.dsl.fillMaxSize
import androidx.compose.remote.creation.dsl.fillMaxWidth
import androidx.compose.remote.creation.dsl.padding
import androidx.compose.remote.creation.dsl.rdp
import androidx.compose.remote.creation.dsl.rsp
import androidx.compose.remote.creation.dsl.size

// Palette — chosen to read well against the Android host's dark background.
private const val Bg = 0xFF13161B.toInt()
private const val Surface = 0xFF1E2128.toInt()
private const val Accent = 0xFF6CE3C4.toInt()
private const val OnBg = 0xFFFFFFFF.toInt()
private const val OnAccent = 0xFF13161B.toInt()
private const val Muted = 0xFFB7BCC7.toInt()

private val classicProfile: RcScope.() -> Unit = {
    Column(
        modifier = Modifier.fillMaxSize().background(Bg).padding(24.rdp),
        horizontal = RcHorizontalPositioning.Center,
        vertical = RcColumnVerticalPositioning.Top,
    ) {
        // Avatar placeholder — a coloured tile with the user's initial.
        Box(
            modifier = Modifier.size(96.rdp).background(Accent),
            horizontal = RcHorizontalPositioning.Center,
            vertical = RcVerticalPositioning.Center,
        ) {
            Text(
                text = "AV",
                color = OnAccent,
                fontSize = 28.rsp,
                fontWeight = RcFontWeight.Bold,
            )
        }
        Box(modifier = Modifier.size(16.rdp).background(Bg)) {}
        Text(
            text = "User Name",
            color = OnBg,
            fontSize = 22.rsp,
            fontWeight = RcFontWeight.Bold,
            textAlign = RcTextAlign.Center,
        )
        Box(modifier = Modifier.size(8.rdp).background(Bg)) {}
        Text(
            text = "A short bio that describes the user in a sentence or two.",
            color = Muted,
            fontSize = 14.rsp,
            textAlign = RcTextAlign.Center,
        )
        Box(modifier = Modifier.size(24.rdp).background(Bg)) {}
        Box(
            modifier = Modifier.fillMaxWidth().background(Accent).padding(12.rdp),
            horizontal = RcHorizontalPositioning.Center,
            vertical = RcVerticalPositioning.Center,
        ) {
            Text(
                text = "Edit Profile",
                color = OnAccent,
                fontSize = 16.rsp,
                fontWeight = RcFontWeight.Bold,
            )
        }
    }
}

private val minimalProfile: RcScope.() -> Unit = {
    // Outer column fills the viewport and paints the dark surface; the
    // content row sits at the top at its intrinsic height. Switching the
    // row itself to `fillMaxSize` would stretch its children, so we keep
    // the layering instead.
    Column(modifier = Modifier.fillMaxSize().background(Bg)) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.rdp),
        horizontal = RcRowHorizontalPositioning.SpaceBetween,
        vertical = RcVerticalPositioning.Center,
    ) {
        Column(
            modifier = Modifier.padding(end = 12f),
            horizontal = RcHorizontalPositioning.Start,
        ) {
            Text(
                text = "User Name",
                color = OnBg,
                fontSize = 18.rsp,
                fontWeight = RcFontWeight.Bold,
            )
            Text(
                text = "Short bio",
                color = Muted,
                fontSize = 13.rsp,
            )
        }
        Box(
            modifier = Modifier.size(36.rdp).background(Surface),
            horizontal = RcHorizontalPositioning.Center,
            vertical = RcVerticalPositioning.Center,
        ) {
            Text(
                text = "⚙",
                color = OnBg,
                fontSize = 18.rsp,
            )
        }
    }
    }
}

private val businessProfile: RcScope.() -> Unit = {
    Column(
        modifier = Modifier.fillMaxSize().background(Bg).padding(20.rdp),
        horizontal = RcHorizontalPositioning.Start,
    ) {
        Text(
            text = "User Name",
            color = OnBg,
            fontSize = 22.rsp,
            fontWeight = RcFontWeight.Bold,
        )
        Text(
            text = "Senior Software Engineer",
            color = Muted,
            fontSize = 14.rsp,
        )
        Box(modifier = Modifier.size(20.rdp).background(Bg)) {}
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontal = RcRowHorizontalPositioning.SpaceBetween,
            vertical = RcVerticalPositioning.Top,
        ) {
            stat(label = "Posts", value = "12")
            stat(label = "Followers", value = "1.2k")
            stat(label = "Following", value = "184")
        }
    }
}

/**
 * Three Compose-Remote documents authored with the pure-JVM `RcScope` DSL
 * in `remote-creation-core`. The Android client picks one via the
 * `layout=` query parameter on `/ui/profile`.
 */
val ProfileLayouts: Map<String, RcScope.() -> Unit> = mapOf(
    "classic" to classicProfile,
    "minimal" to minimalProfile,
    "business" to businessProfile,
)

private fun RcScope.stat(label: String, value: String) {
    Column(
        modifier = Modifier.background(Surface).padding(12.rdp),
        horizontal = RcHorizontalPositioning.Center,
    ) {
        Text(
            text = value,
            color = OnBg,
            fontSize = 18.rsp,
            fontWeight = RcFontWeight.Bold,
        )
        Text(
            text = label,
            color = Muted,
            fontSize = 12.rsp,
        )
    }
}
