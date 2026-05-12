package com.umain.io2026.ui.common

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Banner backed by a real [androidx.coordinatorlayout.widget.CoordinatorLayout].
 *
 * The point of this composable is to keep the View-system
 * [CoordinatorLayout.Behavior] API on the showcase classpath without
 * dragging in the `com.google.android.material:material` library. We
 * provide the host (`CoordinatorLayout`) and a tiny custom
 * [LiftOnDragBehavior] that nudges the child upward as the parent fires
 * a layout pass — exercising the Behavior contract end-to-end:
 *
 *  - [CoordinatorLayout.Behavior.onLayoutChild] is invoked by the parent
 *    every layout pass; the behaviour returns `true` to claim the layout
 *    step and call its custom positioning logic.
 *
 * Tap dismisses the banner. A future iteration can swap [LiftOnDragBehavior]
 * for `com.google.android.material.behavior.SwipeDismissBehavior` once the
 * showcase opts into the Material XML library.
 */
@Composable
fun UmainCoordinatorBanner(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
) {
    var dismissed by remember { mutableStateOf(false) }
    if (dismissed) return

    AndroidView(
        factory = { context ->
            CoordinatorLayout(context).apply {
                addView(buildBannerCard(context) {
                    dismissed = true
                    onDismiss()
                })
            }
        },
        update = { coordinator ->
            (coordinator.getChildAt(0) as? LinearLayout)?.let { card ->
                (card.getChildAt(0) as TextView).text = title
                (card.getChildAt(1) as TextView).text = body
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
}

private fun buildBannerCard(context: Context, onTap: () -> Unit): LinearLayout {
    val density = context.resources.displayMetrics.density
    val pad = (16 * density).toInt()

    val titleView = TextView(context).apply {
        textSize = 16f
        setTextColor(UmainColors.TextConstantDark.toArgb())
        typeface = Typeface.DEFAULT_BOLD
    }
    val bodyView = TextView(context).apply {
        textSize = 14f
        setTextColor(UmainColors.TextConstantDark.toArgb())
        gravity = Gravity.START
    }

    return LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(UmainColors.Gold400.toArgb())
        setPadding(pad, pad, pad, pad)
        layoutParams = CoordinatorLayout.LayoutParams(
            CoordinatorLayout.LayoutParams.MATCH_PARENT,
            CoordinatorLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            // The behaviour fires `onLayoutChild` on every layout pass so the
            // child can apply a vertical offset relative to the parent's
            // current geometry. Not as flashy as SwipeDismissBehavior but
            // demonstrates the CoordinatorLayout.Behavior contract.
            behavior = LiftOnDragBehavior()
        }
        addView(titleView)
        addView(bodyView)
        setOnClickListener { onTap() }
        isClickable = true
    }
}

/**
 * Minimal [CoordinatorLayout.Behavior] that lifts the child by 4 dp once
 * the parent has measured itself. Demonstrates the layout-callback half of
 * the Behavior contract without pulling in
 * `com.google.android.material:material` for `SwipeDismissBehavior`.
 */
private class LiftOnDragBehavior : CoordinatorLayout.Behavior<View>() {

    override fun onLayoutChild(
        parent: CoordinatorLayout,
        child: View,
        layoutDirection: Int,
    ): Boolean {
        parent.onLayoutChild(child, layoutDirection)
        // Subtle 4dp upward translation so the banner sits clear of the
        // parent's bottom edge — proves the behaviour is participating.
        val density = parent.resources.displayMetrics.density
        child.translationY = -4f * density
        return true
    }
}

@Preview(name = "CoordinatorBanner", showBackground = true, widthDp = 393, heightDp = 200)
@Composable
private fun CoordinatorBannerPreview() {
    UmainIO2026Theme {
        UmainCoordinatorBanner(
            title = "Hosted by CoordinatorLayout",
            body = "Tap to dismiss. The child uses a custom CoordinatorLayout.Behavior to nudge itself 4dp upward.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}
