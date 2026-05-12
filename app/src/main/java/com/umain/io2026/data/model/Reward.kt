package com.umain.io2026.data.model

/**
 * A redeemable item in the Rewards tab.
 *
 * @property id Stable identifier used as the navigation key.
 * @property title Reward name (e.g. "Free fries").
 * @property pointsCost How many points the user has to spend to redeem.
 * @property tier Visual tier (also drives the unlock threshold).
 */
data class Reward(
    val id: String,
    val title: String,
    val pointsCost: Int,
    val tier: RewardTier,
)

/**
 * Reward tiers ordered by unlock threshold.
 */
enum class RewardTier(
    val threshold: Int,
) {
    Bronze(threshold = 1500),
    Silver(threshold = 3000),
    Gold(threshold = 4500),
    Platinum(threshold = 6000),
}
