package com.umain.io2026.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.umain.io2026.platform.remote.DynamicProfileScreen
import com.umain.io2026.ui.theme.UmainDimens

/**
 * Host for the server-driven [DynamicProfileScreen] overlay. Provides:
 *
 *  - a top app bar with a back arrow so the user can return to the main
 *    scaffold (also wired to the system back gesture via [BackHandler]);
 *  - a row of [FilterChip]s that re-issues the request with a different
 *    `layout` query param. The same `/ui/profile` endpoint returns three
 *    different Compose-Remote documents — flipping a chip is what makes
 *    the server-driven aspect tangible in the demo.
 *
 * Kept separate from [DynamicProfileScreen] itself so the platform-level
 * composable stays a pure "fetch + render bytes" surface, while this file
 * carries the UI-side wrapper that knows about app navigation and theme.
 *
 * @param onBack Invoked when the user dismisses the screen (back arrow or
 *   system back). The host clears the overlay state and the main scaffold
 *   takes over again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicProfileHost(onBack: () -> Unit) {
    var layout: ProfileLayout by rememberSaveable { mutableStateOf(ProfileLayout.Classic) }

    BackHandler(onBack = onBack)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LayoutSelector(
                selected = layout,
                onSelect = { layout = it },
                modifier = Modifier.fillMaxWidth().padding(UmainDimens.M),
            )
            DynamicProfileScreen(layoutType = layout.queryValue)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LayoutSelector(
    selected: ProfileLayout,
    onSelect: (ProfileLayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(UmainDimens.Xs),
    ) {
        ProfileLayout.entries.forEach { entry ->
            FilterChip(
                selected = entry == selected,
                onClick = { onSelect(entry) },
                label = { Text(entry.label) },
            )
        }
    }
}

/**
 * The three layouts the Ktor server serves through `/ui/profile`. [queryValue]
 * is the string passed verbatim as the `layout` query parameter.
 */
enum class ProfileLayout(
    val queryValue: String,
    val label: String,
) {
    Classic(queryValue = "classic", label = "Classic"),
    Minimal(queryValue = "minimal", label = "Minimal"),
    Business(queryValue = "business", label = "Business"),
}
