package com.umain.io2026.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Composable-friendly haptic vocabulary used by the showcase.
 *
 * The Compose [HapticFeedback] API exposes a small set of semantic events that
 * the platform maps to the right pattern on each device (rotary haptics on
 * Wear, the linear actuator on Pixel, the buzzer-style motor on older phones).
 *
 * Wrapping the [HapticFeedback] handle in a remembered [UmainHaptics] instance
 * lets call-sites reach for `haptics.tap()` / `haptics.confirm()` /
 * `haptics.reject()` instead of repeating the verbose `LocalHapticFeedback`
 * lookup at every button. The names match Android's
 * [`HapticFeedbackConstants`](https://developer.android.com/reference/android/view/HapticFeedbackConstants)
 * concepts so the intent stays obvious in a diff.
 */
class UmainHaptics(private val feedback: HapticFeedback) {

    /** A light "select" tick — use on every primary CTA press. */
    fun tap() {
        feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    /** A heavier "long press" pulse — use when crossing a confirmation gate. */
    fun confirm() {
        feedback.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /** A short pulse, intended as a "rejected" cue. */
    fun reject() {
        feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
}

/**
 * Remembers a [UmainHaptics] for the current composition, backed by the
 * ambient [LocalHapticFeedback]. Composable wrapper so call sites stay tidy.
 */
@Composable
fun rememberUmainHaptics(): UmainHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { UmainHaptics(feedback) }
}
