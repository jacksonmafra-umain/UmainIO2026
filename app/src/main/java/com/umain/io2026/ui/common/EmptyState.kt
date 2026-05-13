package com.umain.io2026.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.umain.io2026.R
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * The "In-App Empty/Error" component from the Figma design.
 *
 * Two stacked buttons are rendered when both [primaryAction] and
 * [secondaryAction] are non-null; passing only one collapses the layout to a
 * single button.
 *
 * @param illustrationRes Drawable resource for the hero illustration (a
 *   Big-Mac art piece by default).
 * @param title Bold display headline.
 * @param body Supporting paragraph rendered with body-large typography.
 * @param primaryAction Optional primary CTA, rendered as a [PrimaryButton].
 * @param secondaryAction Optional outlined CTA, rendered below the primary.
 */
@Composable
fun UmainEmptyState(
    illustrationRes: Int,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    primaryAction: ButtonSpec? = null,
    secondaryAction: ButtonSpec? = null,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = UmainDimens.M)
                .padding(top = UmainDimens.DeviceTopGutter, bottom = UmainDimens.TitleBarPaddingBottom),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UmainDimens.L),
    ) {
        Image(
            painter = painterResource(illustrationRes),
            contentDescription = null,
            modifier = Modifier.size(UmainDimens.EmptyStateIllustrationSize),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UmainDimens.S),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = UmainColors.TextHighEmphasis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = UmainColors.TextHighEmphasis,
                textAlign = TextAlign.Center,
            )
        }

        if (primaryAction != null || secondaryAction != null) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(UmainDimens.M),
            ) {
                primaryAction?.let { PrimaryButton(label = it.label, onClick = it.onClick) }
                secondaryAction?.let { SecondaryButton(label = it.label, onClick = it.onClick) }
            }
        }
    }
}

/**
 * Lightweight tuple used for the action slots in [UmainEmptyState] — keeps the
 * call sites readable without forcing both buttons to be passed.
 */
data class ButtonSpec(
    val label: String,
    val onClick: () -> Unit,
)

@Preview(name = "Empty state — both CTAs", showBackground = true, widthDp = 393, heightDp = 720)
@Composable
private fun UmainEmptyStatePreview() {
    UmainIO2026Theme {
        UmainEmptyState(
            illustrationRes = R.drawable.illustration_wcdonalds_logo,
            title = "Start your order",
            body = "Select a restaurant or delivery address to get started. " +
                "Turn on location to find the nearest one.",
            primaryAction = ButtonSpec(label = "Start order", onClick = {}),
            secondaryAction = ButtonSpec(label = "Enable location services", onClick = {}),
        )
    }
}

@Preview(name = "Empty state — primary only", showBackground = true, widthDp = 393, heightDp = 640)
@Composable
private fun UmainEmptyStateSingleActionPreview() {
    UmainIO2026Theme {
        UmainEmptyState(
            illustrationRes = R.drawable.illustration_wcdonalds_logo,
            title = "Welcome to Umain",
            body = "Sign in with a saved credential to pick up where you left off.",
            primaryAction = ButtonSpec(label = "Sign in", onClick = {}),
        )
    }
}

