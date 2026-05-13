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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skydoves.compose.stability.runtime.TraceRecomposition
import com.umain.io2026.R
import com.umain.io2026.auth.AuthResult
import com.umain.io2026.auth.AuthViewModel
import com.umain.io2026.auth.BiometricGate
import com.umain.io2026.auth.rememberBiometricSignInLauncher
import com.umain.io2026.ui.common.ButtonSpec
import com.umain.io2026.ui.common.UmainEmptyState
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme
import kotlinx.coroutines.launch

/**
 * Login landing screen — stateful entry point.
 *
 * Pulls UI state out of [AuthViewModel] and delegates rendering to
 * [LoginScreenContent]. The primary CTA invokes Credential Manager and,
 * when biometrics are enrolled, gates the result behind a system
 * biometric prompt rendered by
 * [rememberBiometricSignInLauncher] (the
 * `androidx.biometric:biometric-compose` launcher API). The secondary
 * CTA navigates to the registration flow.
 *
 * The biometric step lives here rather than inside the view model
 * because `rememberAuthenticationLauncher` registers an
 * `ActivityResultContract` and therefore needs a Composable context.
 * The Credential Manager call still runs through the view model's
 * suspend function so the loading / error state stays single-sourced.
 */
@Composable
@TraceRecomposition(tag = "LoginScreen")
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as FragmentActivity
    val scope = rememberCoroutineScope()

    /**
     * Holds the Credential Manager success while the biometric prompt
     * is on-screen. The launcher callback below reads this when the
     * user authenticates and forwards the identifier to
     * `viewModel.commit`.
     */
    val pendingSuccess = remember { mutableStateOf<AuthResult.Success?>(null) }

    val launchBiometric = rememberBiometricSignInLauncher(
        title = "Confirm it's you",
        subtitle = "Unlock to finish signing in",
        onSuccess = {
            pendingSuccess.value?.let { viewModel.commit(it) }
            pendingSuccess.value = null
        },
        onError = { errString ->
            pendingSuccess.value = null
            viewModel.reportError(errString)
        },
    )

    val onSignIn: () -> Unit = {
        scope.launch {
            when (val cm = viewModel.signInWithCredentialManager(activity)) {
                is AuthResult.Success -> {
                    if (BiometricGate.canAuthenticate(activity)) {
                        pendingSuccess.value = cm
                        launchBiometric()
                    } else {
                        viewModel.commit(cm)
                    }
                }
                AuthResult.Cancelled -> viewModel.reportError("Sign-in cancelled")
                AuthResult.NoCredentialAvailable ->
                    viewModel.reportError("No saved credential — register to continue")
                is AuthResult.Failure -> viewModel.reportError(cm.message)
            }
        }
    }

    LoginScreenContent(
        loading = state.loading,
        message = state.message,
        onSignIn = onSignIn,
        onRegister = onNavigateToRegister,
        modifier = modifier,
    )
}

/**
 * Stateless body of the login screen. Each preview drives this with a static
 * snapshot so neither Credential Manager nor a ViewModel is needed.
 *
 * The Big Wac illustration is 200dp tall and the empty state stacks
 * title + body + two CTAs on top of it, overflowing the available
 * height in landscape. The Column is wrapped in `verticalScroll` so
 * every action stays reachable.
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = UmainDimens.M),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            UmainEmptyState(
                illustrationRes = R.drawable.illustration_wcdonalds_logo,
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
