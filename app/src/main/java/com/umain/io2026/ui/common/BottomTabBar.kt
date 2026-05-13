package com.umain.io2026.ui.common

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.umain.io2026.R
import com.umain.io2026.navigation.TopLevelDestination
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Floating pill-shaped tab bar at the bottom of the main scaffold.
 *
 * Visually matches the `🔶 Tab Bar` group in Figma: white-with-90%-opacity
 * background, soft drop-shadow, rounded `40dp` corners, four equally-weighted
 * items. The selected item is highlighted with the `Fill / Surface / Interactive
 * Layer` (#F5F5F5) capsule.
 *
 * The selected-pill width animates with [androidx.compose.animation.core.spring]
 * to give a tactile, on-brand bounce when the user swaps tabs — this is the
 * Compose-native counterpart to `androidx.dynamicanimation`'s `SpringAnimation`.
 *
 * `windowInsetsPadding(navigationBars)` keeps the floating pill above the
 * gesture / 3-button system bar, and `Modifier.height(IntrinsicSize.Max)`
 * locks every item to the tallest column's height so a 2-line label
 * (e.g. "Mobile Code") doesn't push its own item taller than the others.
 */
@Composable
fun UmainBottomTabBar(
    destinations: List<TopLevelDestination>,
    selected: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    horizontal = UmainDimens.DeviceSideGutter,
                    vertical = UmainDimens.DeviceTopGutter,
                ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(UmainDimens.RadiusXl),
                        ambientColor = UmainColors.ShadowDefault,
                        spotColor = UmainColors.ShadowDefault,
                    ).clip(RoundedCornerShape(UmainDimens.RadiusXl))
                    .background(UmainColors.TabBarDefault)
                    .padding(2.dp)
                    .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                BottomTabItem(
                    destination = destination,
                    isSelected = destination == selected,
                    onClick = { onSelect(destination) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
    }
}

/**
 * Single tab cell in [UmainBottomTabBar]. The selected state animates
 * the background's corner radius from 0 to [UmainDimens.RadiusXl] via a
 * bouncy spring, mimicking the iOS-style elastic snap in the Figma
 * design. The radius is clamped to `>= 0.dp` because a bouncy spring
 * can overshoot below the target on the way down, which would otherwise
 * hand `RoundedCornerShape` a negative radius and crash.
 */
@Composable
private fun BottomTabItem(
    destination: TopLevelDestination,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) UmainDimens.RadiusXl else 0.dp,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        label = "tab-corner",
    )
    val safeCornerRadius = cornerRadius.coerceAtLeast(0.dp)

    val containerColor: Color =
        if (isSelected) UmainColors.SurfaceInteractiveLayer else Color.Transparent

    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(safeCornerRadius))
                .background(containerColor)
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(destination.iconRes),
            contentDescription = destination.label,
            tint = Color.Unspecified,
            modifier = Modifier.size(UmainDimens.TabBarItemIconSize),
        )
        Text(
            text = destination.label,
            style = MaterialTheme.typography.labelSmall,
            color = UmainColors.TextHighEmphasis,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier
                .padding(top = UmainDimens.Xxs)
                .fillMaxWidth(),
        )
    }
}

@Preview(name = "Bottom tab bar — Menu selected", showBackground = true, widthDp = 393, heightDp = 120)
@Composable
private fun UmainBottomTabBarPreview() {
    UmainIO2026Theme {
        UmainBottomTabBar(
            destinations = TopLevelDestination.values().toList(),
            selected = TopLevelDestination.Menu,
            onSelect = {},
        )
    }
}

@Preview(name = "Bottom tab bar — For You selected", showBackground = true, widthDp = 393, heightDp = 120)
@Composable
private fun UmainBottomTabBarForYouPreview() {
    UmainIO2026Theme {
        UmainBottomTabBar(
            destinations = TopLevelDestination.values().toList(),
            selected = TopLevelDestination.ForYou,
            onSelect = {},
        )
    }
}

