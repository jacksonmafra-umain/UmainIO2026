package com.umain.io2026.ui.menu

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import com.skydoves.compose.stability.runtime.TraceRecomposition
import com.umain.io2026.R
import com.umain.io2026.data.FakeMenuRepository
import com.umain.io2026.ui.common.ButtonSpec
import com.umain.io2026.ui.common.UmainEmptyState
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Menu tab.
 *
 * On first launch the user has not enabled location yet, so we render the
 * Figma `FTU + Location = Off` empty state. Toggling [locationEnabled] swaps
 * the empty state for the menu grid.
 *
 * The stateful entry point hoists the [locationEnabled] flag into
 * [rememberSaveable] so a configuration change keeps the user inside the
 * catalog if they were there. The stateless [MenuScreenContent] composable is
 * the unit any preview targets.
 */
@Composable
@TraceRecomposition(tag = "MenuScreen")
fun MenuScreen(
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    var locationEnabled by rememberSaveable { mutableStateOf(false) }
    MenuScreenContent(
        locationEnabled = locationEnabled,
        onEnableLocation = { locationEnabled = true },
        onExitCatalog = { locationEnabled = false },
        header = header,
        modifier = modifier,
    )
}

/**
 * Stateless body of the menu tab.
 *
 * Renders the FTU empty state (when [locationEnabled] is false) or the
 * catalog of menu items inside a single `Column.verticalScroll`. The
 * [header] slot is rendered as the first child of the scrolling Column
 * so the yellow title bar scrolls off in landscape together with the
 * content.
 *
 * A [PredictiveBackHandler] is active while [locationEnabled] is true:
 * the gesture progress drives a `graphicsLayer` peel on the white
 * panel; committing the gesture calls [onExitCatalog].
 */
@Composable
fun MenuScreenContent(
    locationEnabled: Boolean,
    onEnableLocation: () -> Unit,
    onExitCatalog: () -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    val peelProgress = remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = locationEnabled) { progressFlow ->
        try {
            progressFlow.collect { event ->
                peelProgress.floatValue = event.progress
            }
            onExitCatalog()
        } catch (_: kotlinx.coroutines.CancellationException) {
        } finally {
            peelProgress.floatValue = 0f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceBottomLayer),
    ) {
        if (!locationEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                header()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = UmainDimens.RadiusXl, topEnd = UmainDimens.RadiusXl))
                        .background(UmainColors.SurfaceMainLayer)
                        .padding(horizontal = UmainDimens.M),
                ) {
                    Spacer(modifier = Modifier.height(UmainDimens.DeviceTopGutter))
                    UmainEmptyState(
                        illustrationRes = R.drawable.illustration_wcdonalds_logo,
                        title = "Start your order",
                        body = "Select a restaurant or delivery address to get started. " +
                            "Turn on location to find the nearest one.",
                        primaryAction = ButtonSpec(label = "Start order", onClick = onEnableLocation),
                        secondaryAction = ButtonSpec(label = "Enable location services", onClick = onEnableLocation),
                    )
                }
            }
        } else {
            MenuCatalog(
                header = header,
                peelProgress = peelProgress.floatValue,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Single-axis catalog layout: title bar + chips + a two-per-row Column
 * of menu items inside one `verticalScroll`. The catalog has ~10-30
 * items per category so a non-lazy Column is acceptable — and it
 * side-steps the LazyVerticalGrid-inside-verticalScroll prohibition,
 * which was the only structure that reliably carried the title bar
 * with the scroll on every device.
 *
 * The predictive-back peel transform is applied via `graphicsLayer` on
 * the inner rounded panel only, not on the outer scrollable Column —
 * stacking `graphicsLayer` on the same Column as `verticalScroll`
 * blocked the title bar from scrolling on some devices.
 *
 * @param header Composable rendered as the first scrolling child;
 *   typically the screen's title bar.
 * @param peelProgress Predictive-back gesture progress 0..1, owned by
 *   [MenuScreenContent]'s `PredictiveBackHandler`.
 */
@Composable
private fun MenuCatalog(
    header: @Composable () -> Unit,
    peelProgress: Float,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(FakeMenuRepository.categories.first()) }
    val items = FakeMenuRepository.forCategory(selectedCategory.id)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        header()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = peelProgress.coerceIn(0f, 1f)
                    scaleX = 1f - p * 0.08f
                    scaleY = 1f - p * 0.08f
                    translationX = p * 64f
                    alpha = 1f - p * 0.2f
                }
                .clip(RoundedCornerShape(topStart = UmainDimens.RadiusXl, topEnd = UmainDimens.RadiusXl))
                .background(UmainColors.SurfaceMainLayer)
                .padding(horizontal = UmainDimens.M, vertical = UmainDimens.M),
            verticalArrangement = Arrangement.spacedBy(UmainDimens.M),
        ) {
            CategoryChips(
                categories = FakeMenuRepository.categories,
                selected = selectedCategory,
                onSelect = { selectedCategory = it },
            )
            items.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(UmainDimens.M),
                ) {
                    row.forEach { item ->
                        Box(modifier = Modifier.weight(1f)) {
                            MenuItemCard(item)
                        }
                    }
                    if (row.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Preview(name = "Menu — FTU empty state", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun MenuScreenFtuPreview() {
    UmainIO2026Theme {
        MenuScreenContent(
            locationEnabled = false,
            onEnableLocation = {},
            onExitCatalog = {},
        )
    }
}

@Preview(name = "Menu — catalog", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun MenuScreenCatalogPreview() {
    UmainIO2026Theme {
        MenuScreenContent(
            locationEnabled = true,
            onEnableLocation = {},
            onExitCatalog = {},
        )
    }
}
