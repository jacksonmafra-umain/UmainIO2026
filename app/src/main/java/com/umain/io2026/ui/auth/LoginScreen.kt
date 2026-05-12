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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.umain.io2026.ui.common.ButtonSpec
import com.umain.io2026.ui.common.UmainEmptyState
import com.umain.io2026.R
import com.umain.io2026.auth.AuthViewModel
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens

/**
 * Login landing screen.
 *
 * Shown on cold start before the user signs in. The primary CTA invokes
 * Credential Manager (and, when supported, a biometric prompt as the second
 * factor). The secondary CTA navigates to the registration flow.
 */
@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceMainLayer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = UmainDimens.M),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            UmainEmptyState(
                illustrationRes = R.drawable.illustration_big_mac,
                title = "Welcome to Umain",
                body = "Sign in with a saved credential to pick up where you left off.",
                primaryAction = ButtonSpec(label = "Sign in") {
                    viewModel.signIn(activity as FragmentActivity)
                },
                secondaryAction = ButtonSpec(label = "Create account", onClick = onNavigateToRegister),
            )

            Spacer(modifier = Modifier.height(UmainDimens.L))

            state.message?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = UmainColors.Red500,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (state.loading) {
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

