package com.umain.io2026.widget

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.umain.io2026.MainActivity
import com.umain.io2026.data.UserRepository
import com.umain.io2026.data.model.RewardTier
import com.umain.io2026.data.model.User

/**
 * Rewards quick-glance widget.
 *
 * Surfaces the signed-in user's current loyalty balance on the user's home
 * screen and exposes two tap targets:
 *
 *  - The points header opens [MainActivity] via `actionStartActivity`.
 *  - The "Earn +50" pill runs [IncrementPointsAction], which mutates
 *    [UserRepository] and triggers a widget re-render through
 *    `RewardsWidget().updateAll(context)`.
 *
 * Glance renders into [android.widget.RemoteViews] under the hood so true
 * continuous animations are not available — the visual feedback is the host's
 * automatic cross-fade between snapshots. Tier-driven container color shifts
 * give a small but visible "level-up" cue at 4500 points (Gold).
 */
class RewardsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        UserRepository.bootstrap(context)
        provideContent {
            val user by UserRepository.currentUser.collectAsState()
            RewardsWidgetBody(user = user)
        }
    }
}

private val BrandRed = Color(0xFFDA291C)
private val BrandRedEarned = Color(0xFFB81F12)
private val BrandGold = Color(0xFFFFC72C)
private val InkDark = Color(0xFF292929)
private val InkLight = Color(0xFFFFFFFF)

/**
 * Body of the rewards widget. Top-level so a Glance `@Preview` can render it
 * inside Android Studio without instantiating a `GlanceAppWidget`.
 *
 * Container surface is WcDonald's red; the loyalty headline, "Hi
 * {name}" line and tier-progress caption all paint white on top.
 * Gold (`BrandGold`) is reserved for the accent layer — the
 * tier-progress fill and the "Earn +50" pill — so the rewards widget
 * mirrors the marketing palette where red dominates and yellow
 * highlights.
 */
@SuppressLint("RestrictedApi")
@Composable
internal fun RewardsWidgetBody(user: User?) {
    val unlockedGoldTier = (user?.loyaltyPoints ?: 0) >= 4500
    val container = if (unlockedGoldTier) BrandRedEarned else BrandRed
    val openAppAction = actionStartActivity(
        Intent(LocalContext.current, MainActivity::class.java),
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(container))
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(openAppAction),
        horizontalAlignment = Alignment.Start,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "Umain rewards",
            style = TextStyle(
                color = ColorProvider(InkLight),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            ),
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        Text(
            text = if (user != null) "${user.loyaltyPoints} pts" else "Sign in to see points",
            style = TextStyle(
                color = ColorProvider(InkLight),
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            ),
            modifier = GlanceModifier.fillMaxWidth(),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = user?.displayName?.let { "Hi $it" } ?: "Tap to open Umain",
            style = TextStyle(
                color = ColorProvider(InkLight),
                fontSize = 12.sp,
            ),
        )
        if (user != null) {
            Spacer(modifier = GlanceModifier.height(10.dp))
            TierProgress(points = user.loyaltyPoints)
            Spacer(modifier = GlanceModifier.height(10.dp))
            EarnMorePill()
        } else {
            Spacer(modifier = GlanceModifier.height(12.dp))
        }
    }
}

/**
 * Linear progress bar showing how far the user has climbed inside their
 * current tier. Glance translates this into a `ProgressBar` RemoteView,
 * so the host animates the fill on every snapshot refresh.
 *
 * The fraction is `(points - previous tier threshold) / (next tier
 * threshold - previous tier threshold)`. At top tier the bar is full
 * and the label reads "Top tier".
 */
@Composable
private fun TierProgress(points: Int) {
    val tiers = RewardTier.values()
    val nextTier = tiers.firstOrNull { it.threshold > points }
    val previous = tiers.lastOrNull { it.threshold <= points }?.threshold ?: 0
    val progress = if (nextTier == null) {
        1f
    } else {
        ((points - previous).toFloat() / (nextTier.threshold - previous)).coerceIn(0f, 1f)
    }
    val caption = nextTier?.let { "${it.threshold - points} pts to ${it.name}" } ?: "Top tier"

    Column(modifier = GlanceModifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = progress,
            modifier = GlanceModifier.fillMaxWidth().height(6.dp),
            color = ColorProvider(BrandGold),
            backgroundColor = ColorProvider(InkLight.copy(alpha = 0.4f)),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = caption,
            style = TextStyle(
                color = ColorProvider(InkLight),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
    }
}

@Composable
private fun EarnMorePill() {
    Row(
        modifier = GlanceModifier
            .background(ColorProvider(BrandGold))
            .cornerRadius(20.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clickable(actionRunCallback<IncrementPointsAction>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Text(
                text = "Earn +50",
                style = TextStyle(
                    color = ColorProvider(InkDark),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                ),
            )
        }
    }
}

/**
 * Glance `ActionCallback` invoked when the "Earn +50" pill is tapped.
 *
 * Mutates [UserRepository] (which writes through to SharedPreferences) and
 * asks the AppWidget host to redraw every installed instance of the widget.
 * The host fades from the previous snapshot to the new one — that's the
 * "animation" we get for free on the RemoteViews surface.
 */
class IncrementPointsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: androidx.glance.action.ActionParameters,
    ) {
        UserRepository.addPoints(delta = 50)
        RewardsWidget().updateAll(context)
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 140)
@Composable
private fun RewardsWidgetBodyPreview() {
    RewardsWidgetBody(
        user = User(
            id = "jackson@umain.com",
            displayName = "Jackson",
            email = "jackson@umain.com",
            loyaltyPoints = 3450,
            memberSince = 2024,
        ),
    )
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 140)
@Composable
private fun RewardsWidgetBodyGoldTierPreview() {
    RewardsWidgetBody(
        user = User(
            id = "jackson@umain.com",
            displayName = "Jackson",
            email = "jackson@umain.com",
            loyaltyPoints = 4500,
            memberSince = 2024,
        ),
    )
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 140)
@Composable
private fun RewardsWidgetBodyGuestPreview() {
    RewardsWidgetBody(user = null)
}
