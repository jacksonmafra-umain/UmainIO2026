package com.umain.io2026.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Light color scheme.
 *
 * The Figma source is light-only; a matching dark palette could be derived later
 * but is intentionally out of scope for this showcase.
 */
private val LightColors =
    lightColorScheme(
        primary = UmainColors.Gold400,
        onPrimary = UmainColors.TextConstantDark,
        primaryContainer = UmainColors.Gold400,
        onPrimaryContainer = UmainColors.TextConstantDark,
        secondary = UmainColors.OrangeDark400,
        onSecondary = UmainColors.Neutral00,
        tertiary = UmainColors.Green400,
        onTertiary = UmainColors.Neutral00,
        error = UmainColors.Red500,
        onError = UmainColors.Neutral00,
        background = UmainColors.SurfaceBottomLayer,
        onBackground = UmainColors.TextHighEmphasis,
        surface = UmainColors.SurfaceMainLayer,
        onSurface = UmainColors.TextHighEmphasis,
        surfaceVariant = UmainColors.SurfaceInteractiveLayer,
        onSurfaceVariant = UmainColors.TextMediumEmphasis,
        outline = UmainColors.BorderButtonSecondary,
        outlineVariant = UmainColors.BorderButtonSecondary,
    )

/**
 * Root theme.
 *
 * Dynamic color is intentionally disabled — the brand uses a fixed WcDonald's-style
 * gold-on-red accent that must not shift with the user's wallpaper.
 */
@Composable
fun UmainIO2026Theme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography,
        content = content,
    )
}
