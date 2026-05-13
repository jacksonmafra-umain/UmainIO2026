package com.umain.io2026.navigation

import androidx.annotation.DrawableRes
import com.umain.io2026.R

/**
 * The four bottom-tab destinations.
 *
 * Each enum entry is paired with:
 *  - a [route] used as the [androidx.navigation.NavController] destination id;
 *  - a [label] shown under the icon in the tab bar;
 *  - an [iconRes] painted in 28×28dp with brand colors baked into the vector.
 *
 * `@param:DrawableRes` is spelled out on the constructor parameter so the
 * annotation stays scoped to the parameter ahead of Kotlin 2.4's default
 * change, where bare annotations on constructor parameters will move to
 * the property by default.
 */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    @param:DrawableRes val iconRes: Int,
) {
    ForYou(route = "for_you", label = "For You", iconRes = R.drawable.ic_arches),
    Menu(route = "menu", label = "Menu", iconRes = R.drawable.ic_fries),
    Rewards(route = "rewards", label = "Rewards", iconRes = R.drawable.ic_halfcoin),
    MobileCode(route = "mobile_code", label = "Mobile Code", iconRes = R.drawable.ic_qr),
}

/** Non-tab destinations referenced by name from the navigation graph. */
object Routes {
    /** Login destination inside the auth graph. */
    const val Login = "auth/login"

    /** Registration destination inside the auth graph. */
    const val Register = "auth/register"
}
