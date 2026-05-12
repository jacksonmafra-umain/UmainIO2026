package com.umain.io2026.data.model

import androidx.compose.ui.graphics.Color

/**
 * A single menu item displayed inside the Menu / For You screens.
 *
 * @property id Stable identifier used as the navigation key.
 * @property name Human-readable item name.
 * @property categoryId The category this item belongs to (see [MenuCategory]).
 * @property priceCents Price expressed as integer cents to avoid float drift.
 * @property kcal Calories per serving, displayed alongside the price.
 * @property accent Brand accent color used for the item background tile.
 * @property tagline One-line description shown under the name.
 */
data class MenuItem(
    val id: String,
    val name: String,
    val categoryId: String,
    val priceCents: Int,
    val kcal: Int,
    val accent: Color,
    val tagline: String,
)

/**
 * Top-level grouping shown as a horizontal chip row inside the Menu screen.
 */
data class MenuCategory(
    val id: String,
    val label: String,
)
