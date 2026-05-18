package com.umain.io2026.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import com.skydoves.compose.stability.runtime.TraceRecomposition
import com.umain.io2026.auth.AuthViewModel
import com.umain.io2026.data.UserRepository
import com.umain.io2026.navigation.TopLevelDestination
import com.umain.io2026.ui.common.UmainBottomTabBar
import com.umain.io2026.ui.common.UmainTitleBar
import com.umain.io2026.ui.home.HomeScreen
import com.umain.io2026.ui.menu.MenuScreen
import com.umain.io2026.ui.mobilecode.MobileCodeScreen
import com.umain.io2026.ui.profile.DynamicProfileHost
import com.umain.io2026.ui.profile.ProfileDrawerContent
import com.umain.io2026.ui.rewards.RewardsScreen
import kotlinx.coroutines.launch

/**
 * Top-level UI for the signed-in experience.
 *
 * On compact (phone) windows the four [TopLevelDestination]s are surfaced
 * through the bespoke [UmainBottomTabBar] inside a Material 3 [Scaffold]; on
 * medium and expanded windows (foldable, tablet, large foldable) Compose
 * Material 3 Adaptive's [NavigationSuiteScaffold] swaps the bar for a side
 * navigation rail without changing any of the screen composables.
 *
 * The compact/expanded split keys on `screenWidthDp < 600` (the Material 3
 * compact-to-medium breakpoint) read straight from `LocalConfiguration`,
 * which keeps us off the deprecated `currentWindowAdaptiveInfo` +
 * `WindowWidthSizeClass` surface.
 *
 * The profile drawer wraps everything via [ModalNavigationDrawer] — the
 * Compose equivalent of `androidx.drawerlayout.widget.DrawerLayout`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@TraceRecomposition(tag = "MainScaffold")
fun MainScaffold(
    authViewModel: AuthViewModel,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable(stateSaver = TopLevelDestinationSaver) {
        mutableStateOf(TopLevelDestination.ForYou)
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val user by UserRepository.currentUser.collectAsState()

    val isCompact = LocalConfiguration.current.screenWidthDp < 600

    // The server-driven profile overlay isn't a NavHost destination because
    // the rest of the scaffold uses enum-keyed state routing. A nullable
    // flag is enough: when non-null, the profile host replaces the main
    // content; when null, the four tabs render as usual.
    var showProfileOverlay by rememberSaveable { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !showProfileOverlay,
        drawerContent = {
            ProfileDrawerContent(
                user = user,
                onSignOut = {
                    scope.launch { drawerState.close() }
                    authViewModel.signOut()
                },
                onClose = { scope.launch { drawerState.close() } },
                onProfileClick = {
                    scope.launch { drawerState.close() }
                    showProfileOverlay = true
                },
            )
        },
    ) {
        if (showProfileOverlay) {
            DynamicProfileHost(onBack = { showProfileOverlay = false })
        } else if (isCompact) {
            CompactScaffold(
                selected = selected,
                onSelect = { selected = it },
                onOpenDrawer = { scope.launch { drawerState.open() } },
                modifier = modifier,
            )
        } else {
            ExpandedScaffold(
                selected = selected,
                onSelect = { selected = it },
                onOpenDrawer = { scope.launch { drawerState.open() } },
                modifier = modifier,
            )
        }
    }
}

/**
 * Compact (phone-width) layout. The bottom tab bar is the only system-bar
 * aware decoration the Scaffold renders — the title bar is pushed into
 * each screen's scrolling container via [DestinationHost.header] so it
 * scrolls off in landscape. `contentWindowInsets = WindowInsets(0, 0, 0, 0)`
 * because both the title bar and the bottom tab bar handle their own
 * status / navigation bar insets; letting Scaffold consume them too would
 * stop the yellow bar from reaching edge-to-edge under the status bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactScaffold(
    selected: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            UmainBottomTabBar(
                destinations = TopLevelDestination.values().toList(),
                selected = selected,
                onSelect = onSelect,
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        DestinationHost(
            destination = selected,
            padding = padding,
            onOpenDrawer = onOpenDrawer,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Medium / expanded layout. `NavigationSuiteScaffold` picks the right
 * layout type from the current window adaptive info — `NavigationRail`
 * on medium widths and `NavigationDrawer` (permanent) on expanded ones.
 * The compact branch is already served by [CompactScaffold], so this
 * function only runs when the rail / permanent drawer is the right
 * call. The title bar lives inside each screen's scrolling container,
 * matching [CompactScaffold].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpandedScaffold(
    selected: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationSuiteScaffold(
        modifier = modifier.fillMaxSize(),
        navigationSuiteItems = {
            TopLevelDestination.values().forEach { destination ->
                item(
                    selected = destination == selected,
                    onClick = { onSelect(destination) },
                    icon = {
                        Icon(
                            painter = painterResource(destination.iconRes),
                            contentDescription = destination.label,
                        )
                    },
                    label = { Text(destination.label) },
                )
            }
        },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            DestinationHost(
                destination = selected,
                padding = padding,
                onOpenDrawer = onOpenDrawer,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Dispatches to the screen Composable for the selected destination. The
 * title bar is hoisted out of [Scaffold.topBar] and passed as a `header`
 * slot so each screen can place it inside its own scrolling container —
 * that's what lets the yellow header scroll off in landscape.
 */
@Composable
private fun DestinationHost(
    destination: TopLevelDestination,
    padding: PaddingValues,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val header: @Composable () -> Unit = {
        UmainTitleBar(title = destination.label, onProfileClick = onOpenDrawer)
    }
    Box(modifier = modifier.padding(padding)) {
        when (destination) {
            TopLevelDestination.ForYou -> HomeScreen(header = header)
            TopLevelDestination.Menu -> MenuScreen(header = header)
            TopLevelDestination.Rewards -> RewardsScreen(header = header)
            TopLevelDestination.MobileCode -> MobileCodeScreen(header = header)
        }
    }
}

/**
 * Saver that lets [rememberSaveable] persist the selected destination across
 * configuration changes without forcing the enum to be `Parcelable`.
 */
private val TopLevelDestinationSaver = Saver<TopLevelDestination, String>(
    save = { it.name },
    restore = { TopLevelDestination.valueOf(it) },
)
