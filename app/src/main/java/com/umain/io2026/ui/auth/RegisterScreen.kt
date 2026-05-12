package com.umain.io2026.ui.auth

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.text.KeyboardOptions
import com.umain.io2026.auth.AuthViewModel
import com.umain.io2026.ui.common.PrimaryButton
import com.umain.io2026.ui.common.SecondaryButton
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens

/**
 * Account creation screen.
 *
 * Collects an email + password pair and hands them to
 * [AuthViewModel.register], which persists the credential through Credential
 * Manager so the next cold start can sign the user in with one tap.
 */
@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as FragmentActivity

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceMainLayer)
            .padding(horizontal = UmainDimens.M, vertical = UmainDimens.Xl),
        verticalArrangement = Arrangement.spacedBy(UmainDimens.M),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Create your account",
            style = MaterialTheme.typography.headlineLarge,
            color = UmainColors.TextHighEmphasis,
        )

        Text(
            text = "We'll save your credentials with the system so you can sign in with a passkey or biometric next time.",
            style = MaterialTheme.typography.bodyLarge,
            color = UmainColors.TextMediumEmphasis,
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(UmainDimens.RadiusM),
            colors = neutralFieldColors(),
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(UmainDimens.RadiusM),
            colors = neutralFieldColors(),
        )

        state.message?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = UmainColors.Red500,
            )
        }

        PrimaryButton(
            label = if (state.loading) "Saving…" else "Create account",
            enabled = !state.loading,
            onClick = { viewModel.register(activity, email.trim(), password) },
        )

        SecondaryButton(label = "Back to sign in", onClick = onBack)
    }
}

@Composable
private fun neutralFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = UmainColors.SurfaceInteractiveLayer,
    unfocusedContainerColor = UmainColors.SurfaceInteractiveLayer,
    focusedIndicatorColor = UmainColors.Gold400,
    unfocusedIndicatorColor = UmainColors.BorderButtonSecondary,
)

