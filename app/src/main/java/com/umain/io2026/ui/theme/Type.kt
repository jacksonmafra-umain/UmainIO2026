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
 */
val Typography: Typography =
    Typography().run {
        val display = FontFamily.SansSerif
        val text = FontFamily.SansSerif

        copy(
            // Title / 32 / Bold — page heroes such as "Start your order".
            headlineLarge =
                TextStyle(
                    fontFamily = display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    lineHeight = 42.sp,
                ),
            // Title / 24 / Bold — title-bar headings ("Menu", "Rewards", …).
            titleLarge =
                TextStyle(
                    fontFamily = display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                ),
            // Body / 20 / Regular — long-form copy.
            bodyLarge =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.Normal,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                ),
            // Callout / SemiBold — list-item primary text.
            titleMedium =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.32).sp,
                ),
            // Interface / 18 / Bold — button labels.
            labelLarge =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                ),
            // Tab-bar items (12 / Regular).
            labelSmall =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                ),
            // Default body fallback.
            bodyMedium =
                TextStyle(
                    fontFamily = text,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                ),
        )
    }
