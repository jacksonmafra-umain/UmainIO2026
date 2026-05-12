package com.umain.io2026.data.util

import java.util.Locale

/**
 * Formats an integer-cent price (e.g. `599`) as a localized currency string
 * (e.g. `"$5.99"`).
 *
 * Using `Locale.US` keeps the showcase deterministic in screenshots while still
 * routing through the platform `String.format` API.
 */
fun Int.toPriceString(): String =
    String.format(Locale.US, "$%d.%02d", this / 100, this % 100)
