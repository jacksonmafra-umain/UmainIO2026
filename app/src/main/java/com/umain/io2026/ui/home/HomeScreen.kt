package com.umain.io2026.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skydoves.compose.stability.runtime.TraceRecomposition
import com.umain.io2026.data.FakeForYouRepository
import com.umain.io2026.data.OrderTrackingRepository
import com.umain.io2026.data.UserRepository
import com.umain.io2026.data.model.ForYouCard
import com.umain.io2026.platform.UmainNotifications
import com.umain.io2026.platform.UmainNotifications.OrderStage
import com.umain.io2026.platform.rememberNotificationPermissionRequest
import com.umain.io2026.widget.OrderTrackingWidget
import androidx.glance.appwidget.updateAll
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.umain.io2026.ui.common.PrimaryButton
import com.umain.io2026.ui.common.SecondaryButton
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Home tab — the "For You" personalized feed.
 *
 * Stateful entry point: pulls the user from [UserRepository] and renders
 * [HomeScreenContent] with the promo cards backed by [FakeForYouRepository].
 *
 * Marked with [TraceRecomposition] so the Skydoves stability analyzer can warn
 * when a state change inadvertently makes the whole feed recompose.
 *
 * Owns the Live-Update demo state: each tap of the tracker tile advances
 * the current stage in [OrderTrackingRepository] and posts the matching
 * notification. The chain (Received → Cooking → Bagging → OutForDelivery
 * → Delivered) is collapsed onto a single notification id; the tap
 * after Delivered clears the entry. Persisting the stage on
 * [OrderTrackingRepository] lets the order-tracking widget read the same
 * value and stay in sync with the in-app tile.
 *
 * The tap is routed through [rememberNotificationPermissionRequest]
 * because [UmainNotifications.postOrderTrackingLiveUpdate] silently
 * no-ops without `POST_NOTIFICATIONS` on API 33+.
 */
@Composable
@TraceRecomposition(tag = "HomeScreen")
fun HomeScreen(
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    val user by UserRepository.currentUser.collectAsStateWithLifecycle()
    val stage by OrderTrackingRepository.currentStage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val widgetScope = rememberCoroutineScope()

    val onAdvanceOrderStage = rememberNotificationPermissionRequest(
        onGranted = {
            val next = when (val s = stage) {
                null -> OrderStage.Received
                OrderStage.Delivered -> null
                else -> OrderStage.values()[s.ordinal + 1]
            }
            if (next != null) {
                OrderTrackingRepository.advance(next)
                UmainNotifications.postOrderTrackingLiveUpdate(context, next)
            } else {
                OrderTrackingRepository.clear()
                UmainNotifications.clearLiveUpdate(context)
            }
            widgetScope.launch { OrderTrackingWidget().updateAll(context) }
        },
    )

    HomeScreenContent(
        displayName = user?.displayName,
        cards = FakeForYouRepository.cards,
        currentStage = stage,
        onAdvanceOrderStage = onAdvanceOrderStage,
        header = header,
        modifier = modifier,
    )
}

/**
 * Stateless body of the home tab — the unit any `@Preview` targets.
 *
 * Title bar (via [header]) + rounded white panel + feed all live inside
 * a single `Column.verticalScroll` so the yellow header scrolls off in
 * landscape with the rest of the content. The For You feed is short
 * enough that a non-lazy Column is fine; a LazyColumn would forbid the
 * nested verticalScroll.
 */
@Composable
fun HomeScreenContent(
    displayName: String?,
    cards: List<ForYouCard>,
    modifier: Modifier = Modifier,
    currentStage: OrderStage? = null,
    onAdvanceOrderStage: () -> Unit = {},
    header: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceBottomLayer)
            .verticalScroll(rememberScrollState()),
    ) {
        header()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = UmainDimens.RadiusXl, topEnd = UmainDimens.RadiusXl))
                .background(UmainColors.SurfaceMainLayer)
                .padding(horizontal = UmainDimens.M, vertical = UmainDimens.L),
            verticalArrangement = Arrangement.spacedBy(UmainDimens.M),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(UmainDimens.Xs)) {
                Text(
                    text = "Hello, ${displayName ?: "friend"}",
                    style = MaterialTheme.typography.headlineLarge,
                    color = UmainColors.TextHighEmphasis,
                )
                Text(
                    text = "Here's what's hot in your area today.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = UmainColors.TextMediumEmphasis,
                )
            }
            OrderTrackerTile(stage = currentStage, onAdvance = onAdvanceOrderStage)
            cards.forEach { card -> ForYouTile(card) }
        }
    }
}

/**
 * Live-update demo card. Each tap calls [onAdvance] which posts (or
 * clears) the order-tracking notification — the user can pull down the
 * shade and watch the progress arc grow.
 *
 * The header decoration is a `track.lottie` animation loaded from
 * `res/raw` via Airbnb's `lottie-compose`. Behaviour:
 *
 *  - When there is no active order, the animation loops forever as a
 *    tactile invitation to start tracking.
 *  - Once a [stage] is set, the animation pauses at the matching
 *    fraction of its timeline (`stage.progressPercent / 100`). The
 *    Lottie still frame advances with each stage, mirroring the
 *    widget's still-frame rendering for the same `progressPercent`.
 */
@Composable
private fun OrderTrackerTile(stage: OrderStage?, onAdvance: () -> Unit) {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(com.umain.io2026.R.raw.track),
    )
    val animatedProgress by animateLottieCompositionAsState(
        composition = composition,
        iterations = if (stage == null) LottieConstants.IterateForever else 1,
        isPlaying = stage == null,
    )
    val displayProgress = if (stage == null) animatedProgress else stage.progressPercent / 100f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(UmainColors.SurfaceInteractiveLayer)
            .padding(UmainDimens.L),
        verticalArrangement = Arrangement.spacedBy(UmainDimens.S),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            LottieAnimation(
                composition = composition,
                progress = { displayProgress },
                modifier = Modifier.fillMaxWidth().height(140.dp),
            )
        }
        Text(
            text = "Track your last order",
            style = MaterialTheme.typography.headlineLarge,
            color = UmainColors.TextHighEmphasis,
        )
        Text(
            text = stage?.label ?: "Tap to start a live update — each tap advances the journey.",
            style = MaterialTheme.typography.bodyLarge,
            color = UmainColors.TextMediumEmphasis,
        )
        SecondaryButton(
            label = when (stage) {
                null -> "Start tracking"
                OrderStage.Delivered -> "Clear tracker"
                else -> "Advance to next stage"
            },
            onClick = onAdvance,
        )
    }
}

@Composable
private fun ForYouTile(card: ForYouCard) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(card.accent)
            .padding(UmainDimens.L),
        verticalArrangement = Arrangement.spacedBy(UmainDimens.S),
    ) {
        Text(
            text = card.title,
            style = MaterialTheme.typography.headlineLarge,
            color = UmainColors.TextConstantDark,
        )
        Text(
            text = card.subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = UmainColors.TextConstantDark,
        )
        PrimaryButton(label = card.cta, onClick = {})
    }
}

@Preview(name = "Home — signed in", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun HomeScreenContentPreview() {
    UmainIO2026Theme {
        HomeScreenContent(
            displayName = "Jackson",
            cards = FakeForYouRepository.cards,
        )
    }
}

@Preview(name = "Home — guest", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun HomeScreenContentGuestPreview() {
    UmainIO2026Theme {
        HomeScreenContent(
            displayName = null,
            cards = FakeForYouRepository.cards.take(2),
        )
    }
}
