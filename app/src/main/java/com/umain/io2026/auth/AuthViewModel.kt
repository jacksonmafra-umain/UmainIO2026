package com.umain.io2026.auth

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.umain.io2026.data.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * View model behind the login & register screens.
 *
 * Holds an [AuthUiState] and orchestrates two clients:
 *  - [CredentialAuthClient] for password / passkey retrieval.
 *  - [BiometricAuthenticator] as an optional second factor.
 *
 * On a successful flow the resulting identifier is written to
 * [UserRepository] which the rest of the app reads to decide what to render.
 */
class AuthViewModel(
    private val credentialAuthClient: CredentialAuthClient,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())

    /** Stream of auth UI states for the login / register screens. */
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    /**
     * Runs sign-in:
     *  1. Ask Credential Manager for a saved credential.
     *  2. If the device supports biometrics, gate the result behind a prompt.
     *  3. Store the user inside [UserRepository].
     */
    fun signIn(activity: FragmentActivity) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, message = null)
            when (val cmResult = credentialAuthClient.signIn(activity)) {
                is AuthResult.Success -> {
                    if (BiometricAuthenticator.canAuthenticate(activity)) {
                        when (
                            val bio =
                                BiometricAuthenticator.authenticate(
                                    activity = activity,
                                    title = "Confirm it's you",
                                    subtitle = "Unlock to finish signing in",
                                )
                        ) {
                            is AuthResult.Success -> commit(cmResult)
                            is AuthResult.Cancelled -> emit("Biometric prompt cancelled")
                            is AuthResult.Failure -> emit(bio.message)
                            AuthResult.NoCredentialAvailable -> commit(cmResult)
                        }
                    } else {
                        commit(cmResult)
                    }
                }

                AuthResult.Cancelled -> {
                    emit("Sign-in cancelled")
                }

                AuthResult.NoCredentialAvailable -> {
                    emit("No saved credential — register to continue")
                }

                is AuthResult.Failure -> {
                    emit(cmResult.message)
                }
            }
        }
    }

    /** Registers a brand-new password credential through Credential Manager. */
    fun register(
        activity: FragmentActivity,
        identifier: String,
        password: String,
    ) {
        viewModelScope.launch {
            if (identifier.isBlank() || password.length < 8) {
                emit("Use a valid email and a password of 8+ characters")
                return@launch
            }
            _uiState.value = _uiState.value.copy(loading = true, message = null)
            when (val result = credentialAuthClient.register(activity, identifier, password)) {
                is AuthResult.Success -> commit(result)
                AuthResult.Cancelled -> emit("Registration cancelled")
                AuthResult.NoCredentialAvailable -> emit("Provider unavailable")
                is AuthResult.Failure -> emit(result.message)
            }
        }
    }

    /** Clears the cached user — bound to the "Sign out" item in the drawer. */
    fun signOut() {
        UserRepository.signOut()
        _uiState.value = AuthUiState()
    }

    private fun commit(success: AuthResult.Success) {
        UserRepository.signIn(success.identifier, success.displayName)
        _uiState.value = AuthUiState(loading = false, message = null)
    }

    private fun emit(message: String) {
        _uiState.value = _uiState.value.copy(loading = false, message = message)
    }

    /**
     * Snapshot rendered by the login / register screens.
     *
     * @property loading `true` while a Credential Manager / Biometric flow is in flight.
     * @property message Optional human-readable error / status.
     */
    data class AuthUiState(
        val loading: Boolean = false,
        val message: String? = null,
    )

    companion object {
        /** Factory helper used by `viewModel { }` blocks inside Composables. */
        fun create(context: Context): AuthViewModel = AuthViewModel(CredentialAuthClient(context.applicationContext))
    }
}
