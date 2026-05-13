package com.umain.io2026.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.umain.io2026.R
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Title bar used at the top of every main screen.
 *
 * Mirrors the structure of the Figma `🟥 Title Bar` + floating `🔶 Title Bar
 * Actions` group:
 *  - Solid gold background that reaches edge-to-edge.
 *  - Centered bold title.
 *  - Floating round profile button on the leading side that triggers
 *    [onProfileClick] — the host wires it up to open the drawer.
 *  - Optional trailing slot (e.g. cart icon, search) provided via [trailing].
 *
 * The "title-bar-actions" slot floats above the bar via absolute positioning in
 * the reference design. In Compose we achieve the same look with a vertical
 * stack inside a [Box].
 */
@Composable
fun UmainTitleBar(
    title: String,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = UmainColors.Gold400,
    trailing: @Composable () -> Unit = {},
) {
    val statusBarPadding: PaddingValues =
        WindowInsets.statusBars.asPaddingValues()
    val metrics = titleBarMetrics()

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(background)
                .padding(top = statusBarPadding.calculateTopPadding()),
    ) {
        // Title block, centered within the bar.
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = UmainColors.TextConstantDark,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        top = metrics.paddingTop,
                        bottom = metrics.paddingBottom,
                        start = 75.dp,
                        end = 75.dp,
                    ),
        )

        // Floating left action — the profile bubble.
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        top = metrics.actionsPaddingTop,
                        start = UmainDimens.DeviceSideGutter,
                        end = UmainDimens.DeviceSideGutter,
                    ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            ProfileActionButton(onClick = onProfileClick, size = metrics.actionSize)
            trailing()
        }
    }
}

/**
 * Layout numbers for the title bar. The portrait/large-window variant
 * matches the Figma design (68dp top / 58dp bottom / 52dp profile bubble).
 * Once the window height drops below 500dp — i.e. a landscape phone or a
 * narrow split-screen window — those numbers eat ~half the viewport, so
 * the compact variant collapses them to a slim ~56dp bar.
 */
private data class TitleBarMetrics(
    val paddingTop: Dp,
    val paddingBottom: Dp,
    val actionsPaddingTop: Dp,
    val actionSize: Dp,
)

@Composable
private fun titleBarMetrics(): TitleBarMetrics {
    val isCompactHeight = LocalConfiguration.current.screenHeightDp < 500
    return if (isCompactHeight) {
        TitleBarMetrics(
            paddingTop = UmainDimens.M,
            paddingBottom = UmainDimens.M,
            actionsPaddingTop = UmainDimens.Xs,
            actionSize = 40.dp,
        )
    } else {
        TitleBarMetrics(
            paddingTop = UmainDimens.TitleBarPaddingTop,
            paddingBottom = UmainDimens.TitleBarPaddingBottom,
            actionsPaddingTop = UmainDimens.TitleBarActionsPaddingTop,
            actionSize = UmainDimens.TitleBarActionSize,
        )
    }
}

/**
 * Round white bubble holding the user glyph — the entry-point into the
 * profile drawer.
 *
 * @param size Outer diameter of the bubble, in dp. The compact title-bar
 *   variant uses a smaller size so the action stays proportional to the
 *   collapsed bar.
 */
@Composable
private fun ProfileActionButton(onClick: () -> Unit, size: Dp = UmainDimens.TitleBarActionSize) {
    Surface(
        shape = CircleShape,
        color = UmainColors.SurfaceTopLayer,
        shadowElevation = 4.dp,
        modifier =
            Modifier
                .size(size)
                .shadow(elevation = 4.dp, shape = CircleShape)
                .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_user),
                contentDescription = "Open profile",
                tint = UmainColors.TextHighEmphasis,
                modifier = Modifier.size(size * 0.7f),
            )
        }
    }
}

@Preview(name = "Title bar — Menu", showBackground = true, widthDp = 393, heightDp = 200)
@Composable
private fun UmainTitleBarPreview() {
    UmainIO2026Theme {
        UmainTitleBar(title = "Menu", onProfileClick = {})
    }
}

