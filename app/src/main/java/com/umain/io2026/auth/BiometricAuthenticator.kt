package com.umain.io2026.auth

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Suspending wrapper around [androidx.biometric.BiometricPrompt].
 *
 * The showcase uses biometrics as a second factor right after Credential
 * Manager hands the user back — the function returns an [AuthResult] just like
 * [CredentialAuthClient] so both flows compose cleanly.
 *
 * Allowed authenticators are class-3 biometrics OR the device credential
 * (PIN / pattern / password), matching what the Biometric 1.4.0 alpha
 * documentation recommends as the default "strong" combination.
 */
object BiometricAuthenticator {
    private val allowedAuthenticators = BIOMETRIC_STRONG or DEVICE_CREDENTIAL

    /**
     * Returns `true` when the device has biometrics enrolled (or a fallback
     * device credential the user can use).
     */
    fun canAuthenticate(activity: FragmentActivity): Boolean {
        val status =
            BiometricManager
                .from(activity)
                .canAuthenticate(allowedAuthenticators)
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Shows the prompt and suspends until it resolves.
     */
    suspend fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
    ): AuthResult =
        suspendCancellableCoroutine { continuation ->
            val executor = activity.mainExecutor
            val prompt =
                BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            if (continuation.isActive) {
                                continuation.resume(AuthResult.Success(identifier = "biometric"))
                            }
                        }

                        override fun onAuthenticationError(
                            errorCode: Int,
                            errString: CharSequence,
                        ) {
                            if (!continuation.isActive) return
                            val mapped =
                                when (errorCode) {
                                    BiometricPrompt.ERROR_USER_CANCELED,
                                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                                    BiometricPrompt.ERROR_CANCELED,
                                    -> AuthResult.Cancelled

                                    BiometricPrompt.ERROR_NO_BIOMETRICS,
                                    BiometricPrompt.ERROR_HW_NOT_PRESENT,
                                    BiometricPrompt.ERROR_HW_UNAVAILABLE,
                                    -> AuthResult.NoCredentialAvailable

                                    else -> AuthResult.Failure(errString.toString())
                                }
                            continuation.resume(mapped)
                        }

                        override fun onAuthenticationFailed() {
                            /* No-op: a single failed attempt keeps the prompt open and
                               lets the user retry. Only `onAuthenticationError` is
                               terminal. */
                        }
                    },
                )

            val info =
                BiometricPrompt.PromptInfo
                    .Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setAllowedAuthenticators(allowedAuthenticators)
                    .build()

            prompt.authenticate(info)

            continuation.invokeOnCancellation { prompt.cancelAuthentication() }
        }
}
