package com.umain.io2026.data

import androidx.collection.MutableScatterMap
import androidx.collection.ScatterMap
import androidx.compose.ui.graphics.Color
import com.umain.io2026.data.model.MenuCategory
import com.umain.io2026.data.model.MenuItem
import com.umain.io2026.ui.theme.UmainColors

/**
 * Static menu catalogue.
 *
 * The repository is intentionally stateless and exposed as an `object` because the
 * data here is read-only seed data: the showcase needs to look "full" without
 * shipping a database. Replacing this with a [androidx.room.RoomDatabase] or a
 * networked source is a drop-in change for the screen view models.
 */
object FakeMenuRepository {
    /** Categories shown as the horizontal chip row above the menu grid. */
    val categories: List<MenuCategory> =
        listOf(
            MenuCategory(id = "burgers", label = "Burgers"),
            MenuCategory(id = "chicken", label = "Chicken & Fish"),
            MenuCategory(id = "fries", label = "Fries & Sides"),
            MenuCategory(id = "drinks", label = "Drinks"),
            MenuCategory(id = "sweets", label = "Desserts"),
            MenuCategory(id = "breakfast", label = "Breakfast"),
        )

    /** All available items across the menu. */
    val items: List<MenuItem> =
        listOf(
            MenuItem(
                id = "big-wac",
                name = "Big Wac",
                categoryId = "burgers",
                priceCents = 599,
                kcal = 540,
                accent = UmainColors.Gold400,
                tagline = "Two patties, special sauce.",
            ),
            MenuItem(
                id = "quarter-wounder",
                name = "Quarter Wounder",
                categoryId = "burgers",
                priceCents = 649,
                kcal = 520,
                accent = UmainColors.OrangeDark400,
                tagline = "Fresh beef cooked when you order.",
            ),
            MenuItem(
                id = "wcchicken",
                name = "WcChicken",
                categoryId = "chicken",
                priceCents = 399,
                kcal = 410,
                accent = Color(0xFFF8E1A6),
                tagline = "Crispy seasoned chicken patty.",
            ),
            MenuItem(
                id = "chicken-nuggets-10",
                name = "Chicken WcNuggets 10pc",
                categoryId = "chicken",
                priceCents = 549,
                kcal = 440,
                accent = UmainColors.Gold400,
                tagline = "All white meat, served hot.",
            ),
            MenuItem(
                id = "world-famous-fries",
                name = "World Famous Fries",
                categoryId = "fries",
                priceCents = 299,
                kcal = 320,
                accent = UmainColors.Red500.copy(alpha = 0.15f),
                tagline = "Crispy on the outside, fluffy inside.",
            ),
            MenuItem(
                id = "side-salad",
                name = "Garden Side Salad",
                categoryId = "fries",
                priceCents = 249,
                kcal = 110,
                accent = UmainColors.Green400.copy(alpha = 0.3f),
                tagline = "Mixed greens, balsamic dressing.",
            ),
            MenuItem(
                id = "coke",
                name = "Coca-Cola Classic",
                categoryId = "drinks",
                priceCents = 199,
                kcal = 230,
                accent = UmainColors.Red500.copy(alpha = 0.15f),
                tagline = "Ice-cold fountain pour.",
            ),
            MenuItem(
                id = "iced-latte",
                name = "Iced Caramel Latte",
                categoryId = "drinks",
                priceCents = 379,
                kcal = 240,
                accent = UmainColors.BrownWarm700.copy(alpha = 0.18f),
                tagline = "Espresso, milk, caramel.",
            ),
            MenuItem(
                id = "apple-pie",
                name = "Baked Apple Pie",
                categoryId = "sweets",
                priceCents = 159,
                kcal = 230,
                accent = UmainColors.Tan200,
                tagline = "Warm, cinnamon-spiced apples.",
            ),
            MenuItem(
                id = "wc-flurry",
                name = "Oreo WcFlurry",
                categoryId = "sweets",
                priceCents = 399,
                kcal = 510,
                accent = Color(0xFFE9E9E9),
                tagline = "Vanilla soft-serve, Oreo cookie bits.",
            ),
            MenuItem(
                id = "egg-wcmuffin",
                name = "Egg WcMuffin",
                categoryId = "breakfast",
                priceCents = 349,
                kcal = 310,
                accent = UmainColors.Gold400,
                tagline = "Freshly cracked egg, Canadian bacon.",
            ),
            MenuItem(
                id = "hash-browns",
                name = "Hash Browns",
                categoryId = "breakfast",
                priceCents = 199,
                kcal = 150,
                accent = UmainColors.OrangeDark400.copy(alpha = 0.45f),
                tagline = "Golden, crispy, made each morning.",
            ),
        )

    /**
     * Pre-grouped lookup table built once at object initialisation.
     *
     * Uses [androidx.collection.ScatterMap] from `androidx.collection:collection-ktx:1.6.0`
     * — a hash map that stores keys and values in parallel object arrays
     * instead of nesting Entry objects, so iteration is allocation-free and
     * the per-entry overhead drops vs. the stdlib `HashMap`. The map is
     * built into a `Mutable*` variant and then exposed read-only.
     */
    private val itemsByCategory: ScatterMap<String, List<MenuItem>> = run {
        val mutable = MutableScatterMap<String, List<MenuItem>>(initialCapacity = categories.size)
        categories.forEach { category ->
            mutable[category.id] = items.filter { it.categoryId == category.id }
        }
        mutable.asScatterMap()
    }

    /**
     * Indexed lookup of a single item by id — surface needed by the future
     * Mobile Code deep-link, the Glance widget refresh action and the Live
     * Update tracker. O(1) instead of [items].first { it.id == … }'s O(n).
     */
    private val itemById: ScatterMap<String, MenuItem> = run {
        val mutable = MutableScatterMap<String, MenuItem>(initialCapacity = items.size)
        items.forEach { mutable[it.id] = it }
        mutable.asScatterMap()
    }

    /** Returns items belonging to the given category, or the full list when null. */
    fun forCategory(categoryId: String?): List<MenuItem> =
        if (categoryId == null) items else itemsByCategory[categoryId].orEmpty()

    /** O(1) item lookup by id, or `null` if the id is not in the catalogue. */
    fun findById(itemId: String): MenuItem? = itemById[itemId]
}

/**
 * Convert a [MutableScatterMap] into a read-only view. The androidx.collection
 * library doesn't ship a built-in immutable wrapper at 1.6.0 (the API surface
 * stops at the `Mutable` / read-only split exposed by the `Scatter*` types
 * themselves) so this small adapter does the cast for us. Used inside
 * [FakeMenuRepository].
 */
private fun <K, V> MutableScatterMap<K, V>.asScatterMap(): ScatterMap<K, V> = this
