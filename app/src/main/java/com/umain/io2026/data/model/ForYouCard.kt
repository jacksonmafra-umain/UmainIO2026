package com.umain.io2026.data.model

import androidx.compose.ui.graphics.Color

/**
 * A promotional card surfaced on the home / "For You" feed.
 *
 * Each card represents a different content type which the UI maps to a
 * different background color and CTA copy:
 * - [Type.Offer] — limited-time discount.
 * - [Type.Reward] — quick link into the Rewards tab.
 * - [Type.News] — editorial / what's new in the app.
 */
data class ForYouCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val cta: String,
    val accent: Color,
    val type: Type,
) {
    /** High-level category of a [ForYouCard]. */
    enum class Type { Offer, Reward, News }
}
