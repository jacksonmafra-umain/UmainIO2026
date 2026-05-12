package com.umain.io2026.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
 * Composes the four "top-level destinations" inside a [Scaffold] with:
 *  - A solid gold [UmainTitleBar] as the top bar (with a profile shortcut that
 *    opens the drawer).
 *  - A floating pill-shaped [UmainBottomTabBar] at the bottom that switches
 *    between [TopLevelDestination]s.
 *  - A [ModalNavigationDrawer] wrapper providing the profile menu — the
 *    Compose equivalent of `androidx.drawerlayout.widget.DrawerLayout`.
 *
 * The selected tab is tracked locally instead of going through a
 * [androidx.navigation.NavController] so the bottom-bar swap stays instant.
 * The auth flow lives in a separate graph (see [com.umain.io2026.MainActivity]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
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
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                UmainTitleBar(
                    title = selected.label,
                    onProfileClick = { scope.launch { drawerState.open() } },
                )
            },
            bottomBar = {
                UmainBottomTabBar(
                    destinations = TopLevelDestination.values().toList(),
                    selected = selected,
                    onSelect = { selected = it },
                )
            },
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
        ) { padding ->
            DestinationHost(
                destination = selected,
                padding = padding,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun DestinationHost(
    destination: TopLevelDestination,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.padding(padding)) {
        when (destination) {
            TopLevelDestination.ForYou -> HomeScreen()
            TopLevelDestination.Menu -> MenuScreen()
            TopLevelDestination.Rewards -> RewardsScreen()
            TopLevelDestination.MobileCode -> MobileCodeScreen()
        }
    }
}

/**
 * Saver that lets [rememberSaveable] persist the selected destination across
 * configuration changes without forcing the enum to be `Parcelable`.
 */
private val TopLevelDestinationSaver = androidx.compose.runtime.saveable.Saver<TopLevelDestination, String>(
    save = { it.name },
    restore = { TopLevelDestination.valueOf(it) },
)
