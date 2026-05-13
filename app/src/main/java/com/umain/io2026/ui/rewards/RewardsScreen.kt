package com.umain.io2026.ui.rewards

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.umain.io2026.data.FakeRewardsRepository
import com.umain.io2026.data.UserRepository
import com.umain.io2026.data.model.Reward
import com.umain.io2026.data.model.RewardTier
import com.umain.io2026.platform.UmainNotifications
import com.umain.io2026.platform.rememberNotificationPermissionRequest
import com.umain.io2026.platform.remote.RewardsBadge
import com.umain.io2026.ui.common.PrimaryButton
import com.umain.io2026.ui.common.SecondaryButton
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Rewards tab — stateful entry point.
 *
 * Reads the user's loyalty balance from [UserRepository] and delegates to
 * [RewardsScreenContent]. Annotated with [TraceRecomposition] because the
 * spring-driven progress bar inside is a common recomposition hotspot.
 *
 * The "Notify me when I level up" CTA is wrapped in
 * [rememberNotificationPermissionRequest] because
 * [UmainNotifications.postRewardsProgress] silently no-ops without the
 * `POST_NOTIFICATIONS` permission on API 33+ — without the gate the
 * button looked broken on first launch.
 */
@Composable
@TraceRecomposition(tag = "RewardsScreen")
fun RewardsScreen(
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    val user by UserRepository.currentUser.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val points = user?.loyaltyPoints ?: 0

    val onNotifyProgress = rememberNotificationPermissionRequest(
        onGranted = {
            val nextTier = RewardTier.values().firstOrNull { it.threshold > points }
            val tier = nextTier?.name ?: "Top tier"
            val max = nextTier?.threshold ?: points
            UmainNotifications.postRewardsProgress(
                context = context,
                progress = points,
                max = max,
                tierLabel = tier,
            )
        },
    )

    RewardsScreenContent(
        points = points,
        onNotifyProgress = onNotifyProgress,
        header = header,
        modifier = modifier,
    )
}

/**
 * Stateless body of the rewards tab.
 *
 * Title bar (via [header]) + rounded white panel + reward rows all live
 * inside a single `Column.verticalScroll` so the yellow header scrolls
 * off in landscape together with the page content. The reward
 * catalogue is small enough that a non-lazy Column is fine; a
 * LazyColumn would forbid the nested verticalScroll.
 */
@Composable
fun RewardsScreenContent(
    points: Int,
    modifier: Modifier = Modifier,
    onNotifyProgress: () -> Unit = {},
    header: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceBottomLayer)
            .verticalScroll(rememberScrollState()),
    ) {
        header()
        RewardsList(
            points = points,
            onNotifyProgress = onNotifyProgress,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = UmainDimens.RadiusXl, topEnd = UmainDimens.RadiusXl))
                .background(UmainColors.SurfaceMainLayer),
        )
    }
}

@Composable
private fun RewardsHeader(points: Int, modifier: Modifier = Modifier) {
    val nextTier = RewardTier.values().firstOrNull { it.threshold > points }
    val progressTarget =
        if (nextTier == null) {
            1f
        } else {
            val previous = RewardTier.values().lastOrNull { it.threshold <= points }?.threshold ?: 0
            ((points - previous).toFloat() / (nextTier.threshold - previous)).coerceIn(0f, 1f)
        }
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "rewards-progress",
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(UmainDimens.S)) {
        Text(
            text = "$points pts",
            style = MaterialTheme.typography.headlineLarge,
            color = UmainColors.TextHighEmphasis,
        )
        Text(
            text = nextTier?.let { "${it.threshold - points} pts to ${it.name} tier" }
                ?: "You're at the top tier — keep enjoying it!",
            style = MaterialTheme.typography.bodyLarge,
            color = UmainColors.TextMediumEmphasis,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(UmainDimens.RadiusXxl))
                .background(UmainColors.SurfaceInteractiveLayer),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(12.dp)
                    .clip(RoundedCornerShape(UmainDimens.RadiusXxl))
                    .background(UmainColors.Gold400),
            )
        }
    }
}

@Composable
private fun RewardsList(
    points: Int,
    onNotifyProgress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (redeemable, locked) = FakeRewardsRepository.rewards.partition { it.pointsCost <= points }

    Column(
        modifier = modifier.padding(horizontal = UmainDimens.M, vertical = UmainDimens.M),
        verticalArrangement = Arrangement.spacedBy(UmainDimens.M),
    ) {
        val (tier, accent) = tierAndAccent(points)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            RewardsBadge(tier = tier, points = points, accent = accent)
        }

        Spacer(modifier = Modifier.height(UmainDimens.S))
        RewardsHeader(points = points)
        SecondaryButton(
            label = "Notify me when I level up",
            onClick = onNotifyProgress,
        )

        if (redeemable.isNotEmpty()) {
            Text(
                text = "Ready to redeem",
                style = MaterialTheme.typography.titleLarge,
                color = UmainColors.TextHighEmphasis,
            )
            redeemable.forEach { reward -> RewardRow(reward = reward, unlocked = true) }
        }
        if (locked.isNotEmpty()) {
            Text(
                text = "Earn more to unlock",
                style = MaterialTheme.typography.titleLarge,
                color = UmainColors.TextHighEmphasis,
            )
            locked.forEach { reward -> RewardRow(reward = reward, unlocked = false) }
        }
    }
}

/**
 * Maps the user's loyalty balance to a tier label + accent colour pair the
 * Compose Remote badge can render. Mirrors the colour mapping used by
 * [RewardRow] so the in-app and remote surfaces stay in sync.
 */
private fun tierAndAccent(points: Int): Pair<String, androidx.compose.ui.graphics.Color> {
    val tier = RewardTier.values().lastOrNull { it.threshold <= points } ?: RewardTier.Bronze
    val accent = when (tier) {
        RewardTier.Bronze -> UmainColors.OrangeDark400
        RewardTier.Silver -> UmainColors.Neutral05
        RewardTier.Gold -> UmainColors.Gold400
        RewardTier.Platinum -> UmainColors.BrownWarm700
    }
    return tier.name to accent
}

@Composable
private fun RewardRow(reward: Reward, unlocked: Boolean) {
    val tint = when (reward.tier) {
        RewardTier.Bronze -> UmainColors.OrangeDark400
        RewardTier.Silver -> UmainColors.Neutral05
        RewardTier.Gold -> UmainColors.Gold400
        RewardTier.Platinum -> UmainColors.BrownWarm700
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(UmainColors.SurfaceInteractiveLayer)
            .padding(UmainDimens.M),
        verticalArrangement = Arrangement.spacedBy(UmainDimens.S),
    ) {
        Text(
            text = reward.title,
            style = MaterialTheme.typography.titleMedium,
            color = UmainColors.TextHighEmphasis,
        )
        Text(
            text = "${reward.pointsCost} pts · ${reward.tier.name}",
            style = MaterialTheme.typography.bodyMedium,
            color = tint,
        )
        if (unlocked) {
            PrimaryButton(label = "Redeem", onClick = {})
        } else {
            SecondaryButton(label = "Locked", onClick = {}, enabled = false)
        }
    }
}

@Preview(name = "Rewards — partial unlock", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun RewardsScreenContentPreview() {
    UmainIO2026Theme {
        RewardsScreenContent(points = 3450)
    }
}

@Preview(name = "Rewards — top tier", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun RewardsScreenContentTopTierPreview() {
    UmainIO2026Theme {
        RewardsScreenContent(points = 10000)
    }
}
