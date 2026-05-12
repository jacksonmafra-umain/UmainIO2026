package com.umain.io2026.data

import com.umain.io2026.data.model.ForYouCard
import com.umain.io2026.ui.theme.UmainColors

/**
 * Seed data for the "For You" home feed.
 *
 * The list mixes offers, reward shortcuts and editorial cards to keep the
 * landing screen visually varied even with no real backend connected.
 */
object FakeForYouRepository {
    val cards: List<ForYouCard> =
        listOf(
            ForYouCard(
                id = "free-fries-friday",
                title = "Free fries Friday",
                subtitle = "Get a free medium fries with any \$1+ purchase.",
                cta = "Redeem now",
                accent = UmainColors.Gold400,
                type = ForYouCard.Type.Offer,
            ),
            ForYouCard(
                id = "rewards-2x",
                title = "Double rewards weekend",
                subtitle = "Earn 2× points on every order Sat & Sun.",
                cta = "View rewards",
                accent = UmainColors.OrangeDark400,
                type = ForYouCard.Type.Reward,
            ),
            ForYouCard(
                id = "mccafe-launch",
                title = "Meet the new McCafé Caramel Macchiato",
                subtitle = "Slow-pulled espresso, vanilla, swirled caramel.",
                cta = "Order it",
                accent = UmainColors.BrownWarm700,
                type = ForYouCard.Type.News,
            ),
            ForYouCard(
                id = "breakfast-3for2",
                title = "Breakfast 3-for-2",
                subtitle = "Buy three breakfast items, pay for two — weekdays only.",
                cta = "See deals",
                accent = UmainColors.Green400,
                type = ForYouCard.Type.Offer,
            ),
        )
}
