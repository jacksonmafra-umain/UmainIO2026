package com.umain.io2026.auth

/**
 * Outcome of a single sign-in / sign-up attempt.
 *
 * The auth layer never throws to its callers — every failure path is encoded as
 * a value so the UI can render a stable error state in Compose.
 */
sealed interface AuthResult {
    /**
     * Credentials were accepted.
     *
     * @property identifier User identifier (email or username) returned by
     *           Credential Manager.
     * @property displayName Optional display name returned alongside passkey
     *           credentials.
     */
    data class Success(
        val identifier: String,
        val displayName: String? = null,
    ) : AuthResult

    /** The user dismissed the system credential picker. */
    data object Cancelled : AuthResult

    /** The provider returned no matching credential. */
    data object NoCredentialAvailable : AuthResult

    /** A generic failure with a human-readable [message]. */
    data class Failure(
        val message: String,
    ) : AuthResult
}
