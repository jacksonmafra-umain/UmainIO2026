package com.umain.io2026.auth

import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.fragment.app.FragmentActivity

/**
 * Compose-friendly entry into `androidx.biometric:biometric-compose`.
 *
 * Exposes:
 *
 *  - [canAuthenticate] — synchronous check used to decide whether to
 *    bother prompting at all. Returns `true` when class-3 biometrics
 *    are enrolled or the device credential (PIN / pattern / password)
 *    can be used as a fallback.
 *  - [rememberBiometricSignInLauncher] — a `@Composable` factory that
 *    returns a `() -> Unit` ready to be wired into a button's
 *    `onClick`. The lambda triggers the system biometric prompt and
 *    routes the result back to the supplied [onSuccess] / [onError]
 *    callbacks.
 *
 * The helper replaces the previous suspend `BiometricAuthenticator.authenticate`
 * which wrapped `BiometricPrompt.authenticate` in a continuation. The new
 * API is launcher-shaped, matches the
 * `androidx.activity.result.ActivityResultLauncher` contract, and is the
 * canonical way to use BiometricPrompt from Compose.
 */
object BiometricGate {

    private val allowedAuthenticators = BIOMETRIC_STRONG or DEVICE_CREDENTIAL

    /**
     * Returns `true` when [activity] has biometrics (or a usable device
     * credential fallback) the system can prompt for.
     */
    fun canAuthenticate(activity: FragmentActivity): Boolean {
        val status =
            BiometricManager
                .from(activity)
                .canAuthenticate(allowedAuthenticators)
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }
}

/**
 * Builds a one-shot biometric launcher.
 *
 * The returned `() -> Unit` triggers
 * `androidx.biometric.compose.rememberAuthenticationLauncher.launch`
 * with a [biometricRequest] configured with [title] and [subtitle] and
 * `DeviceCredential` as the fallback. Latest [onSuccess] / [onError]
 * callbacks are tracked in `MutableState` boxes so the launcher always
 * dispatches to the current lambda even when the call site re-composes
 * with new closures.
 *
 * `AuthenticationResult.CustomFallbackSelected` is forwarded to
 * [onError] with the fallback's label — the showcase doesn't surface a
 * custom fallback so the branch should never fire, but covering it
 * keeps the launcher exhaustive.
 *
 * @param title Headline shown inside the system biometric sheet.
 * @param subtitle Optional secondary line under the title.
 * @param onSuccess Invoked when the user authenticates successfully.
 * @param onError Invoked when the system surfaces an error (cancel /
 *   no biometrics / failure). The argument is a human-readable
 *   message taken from `AuthenticationResult.Error.errString`.
 */
@Composable
fun rememberBiometricSignInLauncher(
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit = {},
): () -> Unit {
    val successRef = remember { mutableStateOf(onSuccess) }
    val errorRef = remember { mutableStateOf(onError) }
    successRef.value = onSuccess
    errorRef.value = onError

    val launcher = rememberAuthenticationLauncher { result ->
        when (result) {
            is AuthenticationResult.Success -> successRef.value()
            is AuthenticationResult.Error -> errorRef.value(result.errString.toString())
            is AuthenticationResult.CustomFallbackSelected ->
                errorRef.value("Fallback selected: ${result.fallback.text}")
        }
    }

    return remember(launcher, title, subtitle) {
        {
            launcher.launch(
                biometricRequest(
                    title = title,
                    AuthenticationRequest.Biometric.Fallback.DeviceCredential,
                ) {
                    setSubtitle(subtitle)
                },
            )
        }
    }
}
