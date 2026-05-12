package com.umain.io2026.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.umain.io2026.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persistent store for the authenticated user.
 *
 * The repository exposes the current user as a [StateFlow] so the entire UI
 * tree can recompose when sign-in / sign-out happens. The user is also
 * mirrored to a private [SharedPreferences] file (`user_session.xml`) so the
 * signed-in state survives process death:
 *
 *  - [bootstrap] hydrates the flow from disk; call it once from
 *    `MainActivity.onCreate` before `setContent` so the nav graph routes to
 *    the correct destination on the first composition.
 *  - [signIn] writes the user back out so the next cold start lands on the
 *    main scaffold without re-prompting Credential Manager.
 *  - [signOut] clears both the flow and the on-disk record — the next cold
 *    start drops the user back on the login screen.
 *
 * SharedPreferences is deliberate (rather than DataStore): the on-disk
 * footprint is one record with five fields, and the synchronous read in
 * [bootstrap] keeps the launch path free of `runBlocking`.
 */
object UserRepository {

    private const val PREFS_NAME = "user_session"
    private const val KEY_ID = "id"
    private const val KEY_DISPLAY_NAME = "display_name"
    private const val KEY_EMAIL = "email"
    private const val KEY_LOYALTY_POINTS = "loyalty_points"
    private const val KEY_MEMBER_SINCE = "member_since"

    /**
     * Default starting balance for a fresh sign-in. Picked so that the rewards
     * screen has both unlocked and locked tiers to show off.
     */
    private const val SEED_POINTS = 3450

    /**
     * Default `memberSince` year used when no value is persisted yet. Kept as
     * a constant so an analytics / migration helper can find the same number.
     */
    private const val DEFAULT_MEMBER_SINCE = 2024

    private val _currentUser = MutableStateFlow<User?>(null)

    /** The currently authenticated user, or `null` when signed out. */
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    @Volatile
    private var preferences: SharedPreferences? = null

    /**
     * Read the persisted session (if any) from disk and seed the flow.
     *
     * Safe to call multiple times — the second call is a no-op once
     * [preferences] is wired.
     */
    fun bootstrap(context: Context) {
        if (preferences != null) return
        val store = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        preferences = store

        val id = store.getString(KEY_ID, null) ?: return
        _currentUser.value = User(
            id = id,
            displayName = store.getString(KEY_DISPLAY_NAME, id) ?: id,
            email = store.getString(KEY_EMAIL, id) ?: id,
            loyaltyPoints = store.getInt(KEY_LOYALTY_POINTS, SEED_POINTS),
            memberSince = store.getInt(KEY_MEMBER_SINCE, DEFAULT_MEMBER_SINCE),
        )
    }

    /**
     * Builds a fake user out of the credentials the caller obtained from
     * [androidx.credentials.CredentialManager], marks the app as signed in
     * and writes the record to disk.
     */
    fun signIn(
        id: String,
        displayName: String? = null,
    ) {
        val user = User(
            id = id,
            displayName = displayName ?: id.substringBefore('@').replaceFirstChar(Char::uppercase),
            email = if ('@' in id) id else "$id@example.com",
            loyaltyPoints = _currentUser.value?.loyaltyPoints ?: SEED_POINTS,
            memberSince = _currentUser.value?.memberSince ?: DEFAULT_MEMBER_SINCE,
        )
        _currentUser.value = user
        preferences?.edit {
            putString(KEY_ID, user.id)
            putString(KEY_DISPLAY_NAME, user.displayName)
            putString(KEY_EMAIL, user.email)
            putInt(KEY_LOYALTY_POINTS, user.loyaltyPoints)
            putInt(KEY_MEMBER_SINCE, user.memberSince)
        }
    }

    /** Clears the cached user and removes the on-disk record. */
    fun signOut() {
        _currentUser.value = null
        preferences?.edit { clear() }
    }

    /**
     * Adds [delta] points to the signed-in user and persists the new balance.
     *
     * No-op when nobody is signed in. Used by the Glance widget's "Earn +50"
     * action — exposing it on the repository keeps the side-effect routed
     * through the same persistence layer the UI reads.
     */
    fun addPoints(delta: Int) {
        val current = _currentUser.value ?: return
        val updated = current.copy(loyaltyPoints = (current.loyaltyPoints + delta).coerceAtLeast(0))
        _currentUser.value = updated
        preferences?.edit {
            putInt(KEY_LOYALTY_POINTS, updated.loyaltyPoints)
        }
    }
}
