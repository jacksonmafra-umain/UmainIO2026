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

    // 600 dp is the Material 3 compact-to-medium width breakpoint. Reading
    // `screenWidthDp` from `LocalConfiguration` keeps us off the deprecated
    // `currentWindowAdaptiveInfo` + `WindowWidthSizeClass` surface.
    val isCompact = LocalConfiguration.current.screenWidthDp < 600

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ProfileDrawerContent(
                user = user,
                onSignOut = {
                    scope.launch { drawerState.close() }
                    authViewModel.signOut()
                },
                onClose = { scope.launch { drawerState.close() } },
            )
        },
    ) {
        if (isCompact) {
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
        // The title bar is no longer pinned in the Scaffold's topBar slot —
        // it is rendered *inside* each screen's scrolling container so it
        // scrolls off in landscape. See [DestinationHost.header].
        bottomBar = {
            UmainBottomTabBar(
                destinations = TopLevelDestination.values().toList(),
                selected = selected,
                onSelect = onSelect,
            )
        },
        // The title bar (status-bar inset aware) and the bottom tab bar
        // (navigation-bar inset aware) both handle their own system-bar
        // padding, so the Scaffold itself should not consume the insets —
        // otherwise the yellow title bar would not reach edge-to-edge under
        // the status bar.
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpandedScaffold(
    selected: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // NavigationSuiteScaffold derives its layout type from the current
    // window adaptive info (compact -> NavigationBar, medium -> NavigationRail,
    // expanded -> NavigationDrawer). The compact branch is already handled by
    // CompactScaffold above, so we only reach this code path on medium and
    // expanded windows where the rail / permanent drawer is the right choice.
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
            // Title bar lives inside each screen's scrolling container, not
            // pinned by the Scaffold — matches the CompactScaffold above.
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
