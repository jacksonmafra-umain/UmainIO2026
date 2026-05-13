package com.umain.io2026.platform

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Slim wrapper around `androidx.window.layout.WindowInfoTracker` so any
 * composable can ask: "is the device folded right now, and if so along which
 * axis?".
 *
 * The flow is sourced from the current activity's `windowLayoutInfo`. We
 * surface the most interesting bit — the orientation of the folding hinge —
 * as a [FoldingPosture] sum type, keeping consumers off the verbose
 * `WindowLayoutInfo` / `DisplayFeature` API.
 */
sealed interface FoldingPosture {
    /** No active fold — flat phone or expanded foldable. */
    data object Flat : FoldingPosture

    /**
     * Hinge runs vertically. The device is held like an open book with two
     * pages side-by-side — the canonical posture for a left-rail / right-content
     * split layout.
     */
    data object Book : FoldingPosture

    /**
     * Hinge runs horizontally. Half of the screen is upright like a laptop
     * lid and the other half is flat on a surface — content above the hinge
     * stays primary, content below becomes secondary / control surface.
     */
    data object Tabletop : FoldingPosture
}

/** Reads the current activity's folding feature and maps it to [FoldingPosture]. */
@Composable
fun rememberFoldingPosture(): FoldingPosture {
    val activity = LocalActivity.current as? ComponentActivity ?: return FoldingPosture.Flat
    val flow = remember(activity) { foldingPostureFlow(activity) }
    return flow.collectAsState(initial = FoldingPosture.Flat).value
}

private fun foldingPostureFlow(activity: Activity): Flow<FoldingPosture> =
    WindowInfoTracker.getOrCreate(activity)
        .windowLayoutInfo(activity)
        .map { info ->
            val fold = info.displayFeatures.firstOrNull { it is FoldingFeature } as? FoldingFeature
                ?: return@map FoldingPosture.Flat
            // Some non-foldable phones (and emulators) report a
            // `FoldingFeature` even though the hinge isn't actively
            // splitting the window — picking up that signal turns the
            // catalog into a dual-pane layout on a regular phone in
            // landscape, which then keeps the title bar pinned. Only
            // honour a fold that is `isSeparating == true`, i.e. the
            // device is held in book / tabletop mode and the system has
            // logically partitioned the window into two halves.
            if (!fold.isSeparating) return@map FoldingPosture.Flat
            when (fold.orientation) {
                FoldingFeature.Orientation.VERTICAL -> FoldingPosture.Book
                FoldingFeature.Orientation.HORIZONTAL -> FoldingPosture.Tabletop
                else -> FoldingPosture.Flat
            }
        }
