package com.umain.io2026.data.model

/**
 * The authenticated user.
 *
 * @property id Stable identifier — used as the username for [androidx.credentials] entries.
 * @property displayName User-facing name shown in the profile drawer.
 * @property email Primary email of the account.
 * @property loyaltyPoints Current rewards balance.
 * @property memberSince Year the account was created (ISO year).
 */
data class User(
    val id: String,
    val displayName: String,
    val email: String,
    val loyaltyPoints: Int,
    val memberSince: Int,
)
