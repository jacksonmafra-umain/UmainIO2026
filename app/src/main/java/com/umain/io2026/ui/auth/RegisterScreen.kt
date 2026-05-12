package com.umain.io2026.ui.auth

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skydoves.compose.stability.runtime.TraceRecomposition
import com.umain.io2026.auth.AuthViewModel
import com.umain.io2026.ui.common.PrimaryButton
import com.umain.io2026.ui.common.SecondaryButton
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Account creation screen — stateful entry point.
 *
 * Collects an email + password pair and hands them to [AuthViewModel.register],
 * which persists the credential through Credential Manager so the next cold
 * start can sign the user in with one tap.
 */
@Composable
@TraceRecomposition(tag = "RegisterScreen")
fun RegisterScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as FragmentActivity

    RegisterScreenContent(
        loading = state.loading,
        message = state.message,
        onRegister = { email, password ->
            viewModel.register(activity, email.trim(), password)
        },
        onBack = onBack,
        modifier = modifier,
    )
}

/** Stateless body of the registration screen. */
@Composable
fun RegisterScreenContent(
    loading: Boolean,
    message: String?,
    onRegister: (email: String, password: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceMainLayer)
            // Title + body + two text fields + optional message + two
            // buttons overflows the available height in landscape, and
            // the soft keyboard eats more of it when an OutlinedTextField
            // is focused. \`verticalScroll\` + \`imePadding\` keep the
            // currently-focused field visible above the keyboard.
            .verticalScroll(rememberScrollState())
            .imePadding()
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

        message?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyLarge,
                color = UmainColors.Red500,
            )
        }

        PrimaryButton(
            label = if (loading) "Saving…" else "Create account",
            enabled = !loading,
            onClick = { onRegister(email, password) },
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

@Preview(name = "Register — idle", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun RegisterScreenContentPreview() {
    UmainIO2026Theme {
        RegisterScreenContent(loading = false, message = null, onRegister = { _, _ -> }, onBack = {})
    }
}

@Preview(name = "Register — error", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun RegisterScreenContentErrorPreview() {
    UmainIO2026Theme {
        RegisterScreenContent(
            loading = false,
            message = "Use a valid email and a password of 8+ characters",
            onRegister = { _, _ -> },
            onBack = {},
        )
    }
}
