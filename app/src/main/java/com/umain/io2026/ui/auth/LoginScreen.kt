package com.umain.io2026.ui.auth

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skydoves.compose.stability.runtime.TraceRecomposition
import com.umain.io2026.R
import com.umain.io2026.auth.AuthViewModel
import com.umain.io2026.ui.common.ButtonSpec
import com.umain.io2026.ui.common.UmainEmptyState
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Login landing screen — stateful entry point.
 *
 * Pulls UI state out of [AuthViewModel] and delegates rendering to
 * [LoginScreenContent]. The primary CTA invokes Credential Manager (and, when
 * supported, a biometric prompt as the second factor); the secondary CTA
 * navigates to the registration flow.
 */
@Composable
@TraceRecomposition(tag = "LoginScreen")
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    LoginScreenContent(
        loading = state.loading,
        message = state.message,
        onSignIn = { viewModel.signIn(activity as FragmentActivity) },
        onRegister = onNavigateToRegister,
        modifier = modifier,
    )
}

/**
 * Stateless body of the login screen. Each preview drives this with a static
 * snapshot so neither Credential Manager nor a ViewModel is needed.
 */
@Composable
fun LoginScreenContent(
    loading: Boolean,
    message: String?,
    onSignIn: () -> Unit,
    onRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceMainLayer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // The Big Mac illustration is 200dp tall — together with the
                // title, body and two CTAs the empty state overflows the
                // available height in landscape. Wrap in verticalScroll so
                // every action stays reachable.
                .verticalScroll(rememberScrollState())
                .padding(horizontal = UmainDimens.M),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            UmainEmptyState(
                illustrationRes = R.drawable.illustration_big_mac,
                title = "Welcome to Umain",
                body = "Sign in with a saved credential to pick up where you left off.",
                primaryAction = ButtonSpec(label = "Sign in", onClick = onSignIn),
                secondaryAction = ButtonSpec(label = "Create account", onClick = onRegister),
            )

            Spacer(modifier = Modifier.height(UmainDimens.L))

            message?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyLarge,
                    color = UmainColors.Red500,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(UmainColors.SurfaceMainLayer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = UmainColors.Gold400)
            }
        }
    }
}

@Preview(name = "Login — idle", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun LoginScreenContentPreview() {
    UmainIO2026Theme {
        LoginScreenContent(loading = false, message = null, onSignIn = {}, onRegister = {})
    }
}

@Preview(name = "Login — error", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun LoginScreenContentErrorPreview() {
    UmainIO2026Theme {
        LoginScreenContent(
            loading = false,
            message = "No saved credential — register to continue",
            onSignIn = {},
            onRegister = {},
        )
    }
}

@Preview(name = "Login — loading", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun LoginScreenContentLoadingPreview() {
    UmainIO2026Theme {
        LoginScreenContent(loading = true, message = null, onSignIn = {}, onRegister = {})
    }
}
