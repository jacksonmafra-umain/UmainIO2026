package com.umain.io2026.auth

import android.content.Context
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
 * Owns the `AuthUiState` rendered by both screens, plus the suspend
 * Credential Manager calls that drive sign-in / registration. The
 * biometric step lives in the Composable layer (see
 * [BiometricGate.rememberBiometricSignInLauncher]) because the new
 * `androidx.biometric:biometric-compose` API is launcher-shaped and
 * needs a Composable context to register its `ActivityResultContract`.
 *
 * Flow on the sign-in path:
 *
 *  1. The screen marks loading via [beginSignIn] (or calls `signInWithCredentialManager`
 *     directly inside a coroutine — both keep the state in sync).
 *  2. The result of [signInWithCredentialManager] is dispatched by the
 *     screen: a `Success` either gates through a biometric launcher and
 *     then calls [commit], or commits immediately when no biometric is
 *     enrolled. Errors / cancellations go to [reportError].
 *
 * On a successful flow the resulting identifier is written to
 * [UserRepository] which the rest of the app reads to decide what to
 * render.
 */
class AuthViewModel(
    private val credentialAuthClient: CredentialAuthClient,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())

    /** Stream of auth UI states for the login / register screens. */
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    /**
     * Marks the UI as loading and asks Credential Manager for a saved
     * credential. The screen consumes the returned [AuthResult] and
     * decides whether to gate it through biometrics before calling
     * [commit].
     */
    suspend fun signInWithCredentialManager(activity: FragmentActivity): AuthResult {
        _uiState.value = _uiState.value.copy(loading = true, message = null)
        return credentialAuthClient.signIn(activity)
    }

    /** Convenience for screens that want to flip the loading state without awaiting a coroutine. */
    fun beginSignIn() {
        _uiState.value = _uiState.value.copy(loading = true, message = null)
    }

    /** Persists a successful auth result and clears the loading state. */
    fun commit(success: AuthResult.Success) {
        UserRepository.signIn(success.identifier, success.displayName)
        _uiState.value = AuthUiState(loading = false, message = null)
    }

    /** Surfaces an error message on the screen and clears the loading state. */
    fun reportError(message: String) {
        _uiState.value = _uiState.value.copy(loading = false, message = message)
    }

    /** Registers a brand-new password credential through Credential Manager. */
    fun register(
        activity: FragmentActivity,
        identifier: String,
        password: String,
    ) {
        viewModelScope.launch {
            if (identifier.isBlank() || password.length < 8) {
                reportError("Use a valid email and a password of 8+ characters")
                return@launch
            }
            _uiState.value = _uiState.value.copy(loading = true, message = null)
            when (val result = credentialAuthClient.register(activity, identifier, password)) {
                is AuthResult.Success -> commit(result)
                AuthResult.Cancelled -> reportError("Registration cancelled")
                AuthResult.NoCredentialAvailable -> reportError("Provider unavailable")
                is AuthResult.Failure -> reportError(result.message)
            }
        }
    }

    /** Clears the cached user — bound to the "Sign out" item in the drawer. */
    fun signOut() {
        UserRepository.signOut()
        _uiState.value = AuthUiState()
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
