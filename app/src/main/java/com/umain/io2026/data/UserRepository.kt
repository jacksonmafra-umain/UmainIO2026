package com.umain.io2026.data

import com.umain.io2026.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory store for the authenticated user.
 *
 * The repository exposes the current user as a [StateFlow] so the entire UI tree
 * can recompose when sign-in / sign-out happens. There is no persistence — every
 * cold start lands the user on the login screen, which is what the Credential
 * Manager showcase relies on to demonstrate the passkey / password flow.
 */
object UserRepository {
    private val _currentUser = MutableStateFlow<User?>(null)

    /** The currently authenticated user, or `null` when signed out. */
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    /**
     * Builds a fake user out of the credentials the caller obtained from
     * [androidx.credentials.CredentialManager] and marks the app as signed in.
     */
    fun signIn(
        id: String,
        displayName: String? = null,
    ) {
        _currentUser.value =
            User(
                id = id,
                displayName = displayName ?: id.substringBefore('@').replaceFirstChar(Char::uppercase),
                email = if ('@' in id) id else "$id@example.com",
                loyaltyPoints = SEED_POINTS,
                memberSince = 2024,
            )
    }

    /** Clears the cached user. */
    fun signOut() {
        _currentUser.value = null
    }

    /**
     * Default starting balance for a fresh sign-in. Picked so that the rewards
     * screen has both unlocked and locked tiers to show off.
     */
    private const val SEED_POINTS = 3450
}
