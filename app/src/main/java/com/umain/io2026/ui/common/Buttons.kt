package com.umain.io2026.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Primary CTA button matching the gold pill in Figma (Fill / Button / Primary).
 *
 * The component is intentionally non-configurable beyond `label` and `enabled`
 * — the design system treats every primary CTA as visually identical so we keep
 * call sites short.
 */
/**
 * Min height the design system reserves for every CTA button — keeps the
 * touch target above the 48 dp Material accessibility floor without forcing
 * a single value on every Material3 release.
 */
private val ButtonMinHeight = 56.dp

/**
 * Generous inner padding so the label has breathing room top + bottom even
 * if a future BOM update tightens [ButtonDefaults.ContentPadding].
 */
private val ButtonContentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)

@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = rememberUmainHaptics()
    Button(
        onClick = {
            haptics.tap()
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ButtonMinHeight),
        shape = RoundedCornerShape(UmainDimens.RadiusXxl),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = UmainColors.FillButtonPrimary,
                contentColor = UmainColors.TextConstantDark,
                disabledContainerColor = UmainColors.FillButtonPrimary.copy(alpha = 0.4f),
                disabledContentColor = UmainColors.TextConstantDark.copy(alpha = 0.4f),
            ),
        contentPadding = ButtonContentPadding,
    ) {
        ButtonLabel(label)
    }
}

/**
 * Secondary outlined button matching Fill / Button / Secondary in Figma.
 */
@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ButtonMinHeight),
        shape = RoundedCornerShape(UmainDimens.RadiusXxl),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = UmainColors.FillButtonSecondary,
                contentColor = UmainColors.TextHighEmphasis,
            ),
        border = BorderStroke(UmainDimens.StrokeDefault, UmainColors.BorderButtonSecondary),
        contentPadding = ButtonContentPadding,
    ) {
        ButtonLabel(label)
    }
}

@Composable
private fun ButtonLabel(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Preview(name = "Primary button — enabled", showBackground = true, widthDp = 360, heightDp = 80)
@Composable
private fun PrimaryButtonPreview() {
    UmainIO2026Theme {
        PrimaryButton(label = "Sign in", onClick = {}, modifier = Modifier.padding(16.dp))
    }
}

@Preview(name = "Primary button — disabled", showBackground = true, widthDp = 360, heightDp = 80)
@Composable
private fun PrimaryButtonDisabledPreview() {
    UmainIO2026Theme {
        PrimaryButton(label = "Continue", onClick = {}, enabled = false, modifier = Modifier.padding(16.dp))
    }
}

@Preview(name = "Secondary button", showBackground = true, widthDp = 360, heightDp = 80)
@Composable
private fun SecondaryButtonPreview() {
    UmainIO2026Theme {
        SecondaryButton(label = "Enable location services", onClick = {}, modifier = Modifier.padding(16.dp))
    }
}

