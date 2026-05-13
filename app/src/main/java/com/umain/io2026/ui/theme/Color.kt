package com.umain.io2026.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Design-system color tokens taken directly from the Figma file
 * `Browse | Ordering` (node `10154-71324`).
 *
 * The token names mirror the Figma variable hierarchy so a designer
 * inspecting the file can match each value 1:1. The values are grouped
 * by role — brand solids, grayscale, text, surface, borders, fills and
 * shadow.
 */
object UmainColors {
    val Gold400 = Color(0xFFFFC72C)
    val OrangeDark400 = Color(0xFFEC9D47)
    val Green400 = Color(0xFF9CC93A)
    val BrownWarm700 = Color(0xFF73371F)
    val Tan200 = Color(0xFFEDC8A3)
    val Red500 = Color(0xFFDA291C)

    val Neutral00 = Color(0xFFFFFFFF)
    val Neutral05 = Color(0xFFADADAD)
    val Neutral06 = Color(0xFF909090)
    val Neutral08 = Color(0xFF606060)

    val TextConstantDark = Color(0xFF292929)
    val TextHighEmphasis = Color(0xFF292929)
    val TextMediumEmphasis = Color(0xFF606060)

    val SurfaceMainLayer = Color(0xFFFFFFFF)
    val SurfaceBottomLayer = Color(0xFFF1F1F1)
    val SurfaceTopLayer = Color(0xFFFFFFFF)
    val SurfaceInteractiveLayer = Color(0xFFF5F5F5)
    /** White at 90% alpha — used for the floating tab bar background. */
    val TabBarDefault = Color(0xE5FFFFFF)

    val BorderButtonSecondary = Color(0xFFD6D6D6)
    val BorderDarkModeOnly = Color(0x00FFFFFF)

    val FillButtonPrimary = Color(0xFFFFC72C)
    val FillButtonSecondary = Color(0xFFF1F1F1)
    val FillConstantDark = Color(0xFF292929)

    val ShadowDefault = Color(0x26292929)
}
