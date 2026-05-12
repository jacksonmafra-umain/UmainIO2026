package com.umain.io2026.auth

import android.content.Context
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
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
            AuthResult.Failure(e.localizedMessage ?: "Registration failed")
        }
}
