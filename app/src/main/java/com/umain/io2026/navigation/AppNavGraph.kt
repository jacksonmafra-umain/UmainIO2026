package com.umain.io2026.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.umain.io2026.auth.AuthViewModel
import com.umain.io2026.data.UserRepository
import com.umain.io2026.ui.auth.LoginScreen
import com.umain.io2026.ui.auth.RegisterScreen
import com.umain.io2026.ui.main.MainScaffold

/**
 * Root composable that decides between the auth flow and the signed-in app.
 *
 * Splitting the two into separate sub-graphs (rather than a single
 * [androidx.navigation.compose.NavHost] with a dynamic `startDestination`) is
 * deliberate: `NavHost.startDestination` is read once at composition time, so
 * flipping the auth state mid-session would never trigger the screen swap.
 *
 * Wrapping the conditional in [AnimatedContent] gives us a free cross-fade
 * between sign-in and the home feed.
 */
@Composable
fun AppNavGraph(authViewModel: AuthViewModel) {
    val user by UserRepository.currentUser.collectAsState()
    val signedIn = user != null

    AnimatedContent(
        targetState = signedIn,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "auth-vs-main",
    ) { isSignedIn ->
        if (isSignedIn) {
            MainScaffold(authViewModel = authViewModel)
        } else {
            AuthGraph(authViewModel = authViewModel)
        }
    }
}

/**
 * Self-contained nav graph for the login and registration screens.
 *
 * Lives behind its own [androidx.navigation.NavHostController] so popping back
 * out of `Register` returns to `Login` without leaking into the main graph.
 */
@Composable
private fun AuthGraph(authViewModel: AuthViewModel) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.Login) {
        composable(Routes.Login) {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToRegister = { navController.navigate(Routes.Register) },
            )
        }
        composable(Routes.Register) {
            RegisterScreen(
                viewModel = authViewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
