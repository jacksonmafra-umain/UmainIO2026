package com.umain.io2026.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import com.airbnb.lottie.LottieCompositionFactory
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.umain.io2026.MainActivity
import com.umain.io2026.R
import com.umain.io2026.data.OrderTrackingRepository
import com.umain.io2026.platform.UmainNotifications.OrderStage

/**
 * Order-tracking quick-glance widget.
 *
 * Mirrors the Live Update notification driven by
 * `UmainNotifications.postOrderTrackingLiveUpdate`: the same
 * [OrderStage] that ships to the shade is also rendered on the home
 * screen, with a linear progress bar showing how far the order has
 * advanced. Tapping the widget opens [MainActivity].
 *
 * The widget composition observes
 * [OrderTrackingRepository.currentStage] via `collectAsState` so every
 * emission of the StateFlow triggers a recomposition — no manual
 * `updateAll` is required while the widget session is alive. The
 * `OrderTrackingWidget().updateAll(context)` call in [HomeScreen] still
 * fires so the host wakes the session up on devices where it was idle.
 */
class OrderTrackingWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        OrderTrackingRepository.bootstrap(context)
        // Parse the .lottie file once per widget session — the composition
        // is reused for every frame the renderer hands back.
        val composition = LottieCompositionFactory
            .fromRawResSync(context, R.raw.track)
            .value
        val frameSizePx = (FRAME_DP * context.resources.displayMetrics.density).toInt()
        provideContent {
            val stage by OrderTrackingRepository.currentStage.collectAsState()
            val lottieFrame = composition?.let {
                LottieFrameRenderer.render(it, stage.progressFraction(), frameSizePx)
            }
            OrderTrackingWidgetBody(stage = stage, lottieFrame = lottieFrame)
        }
    }
}

/** Logical edge length of the Lottie frame painted next to the title. */
private const val FRAME_DP = 56

private val SurfaceTop = Color(0xFFFFFFFF)
private val SurfaceCardAccent = Color(0xFFFFBC0D)
private val InkDark = Color(0xFF292929)
private val InkMuted = Color(0xFF606060)

/**
 * Body of the order-tracking widget. Top-level so a Glance `@Preview`
 * can drive it directly without instantiating a `GlanceAppWidget`.
 *
 * `stage == null` renders an empty state inviting the user to start
 * tracking an order from inside the app; any non-null stage renders
 * the headline, the matching pictogram, the progress bar and the
 * percent-complete caption.
 */
@Composable
internal fun OrderTrackingWidgetBody(stage: OrderStage?, lottieFrame: Bitmap? = null) {
    val openAppAction = actionStartActivity(
        Intent(LocalContext.current, MainActivity::class.java),
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(SurfaceTop))
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(openAppAction),
        horizontalAlignment = Alignment.Start,
        verticalAlignment = Alignment.Top,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (lottieFrame != null) {
                Image(
                    provider = ImageProvider(lottieFrame),
                    contentDescription = null,
                    modifier = GlanceModifier.size(FRAME_DP.dp),
                )
            } else {
                Image(
                    provider = ImageProvider(stage.iconRes()),
                    contentDescription = null,
                    modifier = GlanceModifier.size(28.dp),
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = "Order tracking",
                style = TextStyle(
                    color = ColorProvider(InkDark),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                ),
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        if (stage == null) {
            EmptyStateBody()
        } else {
            ActiveStageBody(stage = stage)
        }
    }
}

@Composable
private fun ActiveStageBody(stage: OrderStage) {
    Text(
        text = stage.headline(),
        style = TextStyle(
            color = ColorProvider(InkDark),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
        ),
        modifier = GlanceModifier.fillMaxWidth(),
    )
    Spacer(modifier = GlanceModifier.height(4.dp))
    Text(
        text = stage.detail(),
        style = TextStyle(
            color = ColorProvider(InkMuted),
            fontSize = 12.sp,
        ),
    )
    Spacer(modifier = GlanceModifier.height(10.dp))
    LinearProgressIndicator(
        progress = stage.progressPercent / 100f,
        modifier = GlanceModifier.fillMaxWidth().height(6.dp),
        color = ColorProvider(SurfaceCardAccent),
        backgroundColor = ColorProvider(InkMuted),
    )
    Spacer(modifier = GlanceModifier.height(4.dp))
    Text(
        text = "${stage.progressPercent}% complete",
        style = TextStyle(
            color = ColorProvider(InkDark),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        ),
    )
}

@Composable
private fun EmptyStateBody() {
    Text(
        text = "No active order",
        style = TextStyle(
            color = ColorProvider(InkDark),
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        ),
    )
    Spacer(modifier = GlanceModifier.height(4.dp))
    Text(
        text = "Tap to open Umain and start tracking your last order.",
        style = TextStyle(
            color = ColorProvider(InkMuted),
            fontSize = 12.sp,
        ),
    )
}

/** Maps [OrderStage] to the bundled drawable rendered next to the headline. */
private fun OrderStage?.iconRes(): Int = when (this) {
    null -> R.drawable.ic_fries
    OrderStage.Received -> R.drawable.ic_halfcoin
    OrderStage.Cooking -> R.drawable.ic_fries
    OrderStage.Bagging -> R.drawable.ic_fries
    OrderStage.OutForDelivery -> R.drawable.ic_arches
    OrderStage.Delivered -> R.drawable.ic_arches
}

/**
 * Maps [OrderStage] to the Lottie timeline fraction shown in both the
 * widget still frame and the in-app tile's paused composition. Stays
 * `0f` when there is no active order so the empty-state frame is the
 * animation's starting pose.
 */
internal fun OrderStage?.progressFraction(): Float =
    if (this == null) 0f else progressPercent / 100f

private fun OrderStage.headline(): String = when (this) {
    OrderStage.Received -> "Received"
    OrderStage.Cooking -> "Cooking"
    OrderStage.Bagging -> "Bagging up"
    OrderStage.OutForDelivery -> "Out for delivery"
    OrderStage.Delivered -> "Delivered"
}

private fun OrderStage.detail(): String = label

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 160)
@Composable
private fun OrderTrackingWidgetEmptyPreview() {
    OrderTrackingWidgetBody(stage = null)
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 160)
@Composable
private fun OrderTrackingWidgetCookingPreview() {
    OrderTrackingWidgetBody(stage = OrderStage.Cooking)
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 160)
@Composable
private fun OrderTrackingWidgetDeliveredPreview() {
    OrderTrackingWidgetBody(stage = OrderStage.Delivered)
}
