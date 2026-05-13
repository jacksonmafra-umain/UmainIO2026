package com.umain.io2026.data

import com.umain.io2026.data.model.Reward
import com.umain.io2026.data.model.RewardTier

/**
 * Static catalogue of redeemable rewards.
 *
 * Rewards are ordered cheapest-first so the UI can render them in a simple
 * vertical list and reveal newly affordable items as the user's point balance
 * grows.
 */
object FakeRewardsRepository {
    /** Catalogue of rewards, sorted by [Reward.pointsCost] ascending. */
    val rewards: List<Reward> =
        listOf(
            Reward("coffee", "Free Premium Roast Coffee", pointsCost = 1500, RewardTier.Bronze),
            Reward("hash-browns", "Free Hash Browns", pointsCost = 1500, RewardTier.Bronze),
            Reward("fries", "Free World Famous Fries", pointsCost = 3000, RewardTier.Silver),
            Reward("nuggets-6", "Free 6pc WcNuggets", pointsCost = 3000, RewardTier.Silver),
            Reward("big-wac", "Free Big Wac", pointsCost = 4500, RewardTier.Gold),
            Reward("breakfast-bundle", "Breakfast bundle", pointsCost = 4500, RewardTier.Gold),
            Reward("happy-meal", "Free Happy Meal", pointsCost = 6000, RewardTier.Platinum),
            Reward("any-meal", "Any signature meal", pointsCost = 6000, RewardTier.Platinum),
        )

    /** Convenience that returns only rewards the user can currently redeem. */
    fun redeemableWith(points: Int): List<Reward> = rewards.filter { it.pointsCost <= points }
}
