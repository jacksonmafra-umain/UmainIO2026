package com.umain.io2026.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialNoCreateOptionException
import androidx.credentials.exceptions.CreateCredentialProviderConfigurationException
import androidx.credentials.exceptions.CreateCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException

/**
 * Thin wrapper around [androidx.credentials.CredentialManager].
 *
 * The wrapper exists for two reasons:
 *  1. It lets the UI layer call a single suspending function and pattern-match
 *     on an [AuthResult], instead of catching half a dozen exception types from
 *     the Jetpack Credentials API.
 *  2. It centralises the request configuration — the showcase only uses
 *     password credentials, but adding a [androidx.credentials.GetPublicKeyCredentialOption]
 *     here would enable passkeys for every screen at once.
 *
 * The class is `Activity`-aware because Credential Manager requires an
 * activity context to display its bottom sheet.
 */
class CredentialAuthClient(
    context: Context,
) {
    private val credentialManager: CredentialManager = CredentialManager.create(context)

    /**
     * Prompts the user to pick a saved credential (password today, passkey
     * tomorrow). Must be called from an `Activity` context.
     */
    suspend fun signIn(activityContext: Context): AuthResult =
        try {
            val request = GetCredentialRequest(listOf(GetPasswordOption()))
            val response = credentialManager.getCredential(activityContext, request)
            when (val credential = response.credential) {
                is PasswordCredential -> {
                    AuthResult.Success(
                        identifier = credential.id,
                        displayName = credential.id.substringBefore('@'),
                    )
                }

                else -> {
                    AuthResult.Failure("Unsupported credential type: ${credential.type}")
                }
            }
        } catch (_: GetCredentialCancellationException) {
            AuthResult.Cancelled
        } catch (_: NoCredentialException) {
            AuthResult.NoCredentialAvailable
        } catch (e: GetCredentialException) {
            AuthResult.Failure(e.localizedMessage ?: "Sign-in failed")
        }

    /**
     * Persists a brand-new password credential so the user can sign in with one
     * tap next time. The showcase uses this from the registration screen.
     *
     * On surfaces where Credential Manager cannot reach a usable
     * provider — Automotive emulators with no Google account, devices
     * without `com.google.android.gms.identitycredentials`, the GIS
     * fallback that surfaces *"Cannot find an eligible account"* — the
     * underlying `createCredential` call throws a
     * `CreateCredentialException` even though the *user* did everything
     * right. In that case we log a warning and return
     * [AuthResult.Success] so the demo signs the user in for this
     * session; the system-managed credential simply won't be available
     * for next-launch auto-fill until a real provider is configured.
     */
    suspend fun register(
        activityContext: Context,
        identifier: String,
        password: String,
    ): AuthResult =
        try {
            val request = CreatePasswordRequest(id = identifier, password = password)
            credentialManager.createCredential(activityContext, request)
            AuthResult.Success(identifier = identifier, displayName = identifier.substringBefore('@'))
        } catch (_: CreateCredentialCancellationException) {
            AuthResult.Cancelled
        } catch (e: CreateCredentialException) {
            if (e.isProviderUnavailable()) {
                Log.w(
                    TAG,
                    "Credential Manager has no usable provider on this device; " +
                        "signing in locally without persisting the credential.",
                    e,
                )
                AuthResult.Success(identifier = identifier, displayName = identifier.substringBefore('@'))
            } else {
                AuthResult.Failure(e.localizedMessage ?: "Registration failed")
            }
        }

    /**
     * Returns `true` for the subset of [CreateCredentialException]
     * subclasses that mean "the user did nothing wrong, the device
     * just can't host this credential right now." Covers the GIS
     * fallback's "no eligible account" path (`NoCreateOption`), the
     * "Identity Credentials API unavailable" path (`Unknown` on
     * pre-U flows) and explicit provider-config errors.
     */
    private fun CreateCredentialException.isProviderUnavailable(): Boolean =
        this is CreateCredentialNoCreateOptionException ||
            this is CreateCredentialProviderConfigurationException ||
            this is CreateCredentialUnknownException

    private companion object {
        private const val TAG = "UmainCredentialAuth"
    }
}
