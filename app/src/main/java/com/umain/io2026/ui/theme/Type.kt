package com.umain.io2026.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typography ramp for the app.
 *
 * The Figma file uses *Speedee* (proprietary) for display text and *SF Pro*
 * for body / interface text. Both are substituted with the platform default
 * sans-serif here so the showcase compiles on any device without shipping
 * licensed font files. The sizes and line heights stay identical to the
 * Figma tokens.
 *
 * Token mapping (Figma → Material 3 `Typography` slot):
 * - `headlineLarge` — Title / 32 / Bold — page heroes such as "Start your order".
 * - `titleLarge` — Title / 24 / Bold — title-bar headings ("Menu", "Rewards", …).
 * - `bodyLarge` — Body / 20 / Regular — long-form copy.
 * - `titleMedium` — Callout / SemiBold — list-item primary text.
 * - `labelLarge` — Interface / 18 / Bold — button labels.
 * - `labelSmall` — Tab-bar items (12 / Regular).
 * - `bodyMedium` — default body fallback.
 */
val Typography: Typography =
    Typography().run {
        val display = FontFamily.SansSerif
        val text = FontFamily.SansSerif

        copy(
            headlineLarge =
                TextStyle(
                    fontFamily = display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    lineHeight = 42.sp,
                ),
            titleLarge =
                TextStyle(
                    fontFamily = display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                ),
            bodyLarge =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.Normal,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                ),
            titleMedium =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.32).sp,
                ),
            labelLarge =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                ),
            labelSmall =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                ),
            bodyMedium =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                ),
        )
    }
