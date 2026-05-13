package com.umain.io2026.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Spacing, gutter, decoration and radius tokens.
 *
 * Spacing follows the Figma `xxs / xs / s / m / l / xl` t-shirt sizes;
 * the remaining values are grouped by role — device gutters, title-bar
 * metrics, tab-bar metrics, corner radii, strokes and the empty-state
 * illustration size.
 */
object UmainDimens {
    val Xxs = 4.dp
    val Xs = 8.dp
    val S = 12.dp
    val M = 16.dp
    val L = 24.dp
    val Xl = 32.dp
    val Xxl = 48.dp

    val DeviceTopGutter = 16.dp
    val DeviceSideGutter = 16.dp

    val TitleBarPaddingTop = 68.dp
    val TitleBarPaddingBottom = 58.dp
    val TitleBarActionsPaddingTop = 60.dp
    val TitleBarActionSize = 52.dp
    val TitleBarActionIconSize = 36.dp

    val TabBarItemIconSize = 28.dp

    val RadiusXl = 40.dp
    val RadiusXxl = 80.dp
    val RadiusM = 12.dp

    val StrokeDefault = 2.dp

    val EmptyStateIllustrationSize = 200.dp
}
