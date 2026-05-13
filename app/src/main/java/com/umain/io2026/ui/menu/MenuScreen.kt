package com.umain.io2026.ui.menu

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.skydoves.compose.stability.runtime.TraceRecomposition
import com.umain.io2026.R
import com.umain.io2026.data.FakeMenuRepository
import com.umain.io2026.data.model.MenuCategory
import com.umain.io2026.platform.FoldingPosture
import com.umain.io2026.platform.rememberFoldingPosture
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

/** Stateless body of the menu tab. */
@Composable
fun MenuScreenContent(
    locationEnabled: Boolean,
    onEnableLocation: () -> Unit,
    onExitCatalog: () -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    // Predictive Back showcase. When the user is inside the catalog and
    // gestures back from the screen edge, peel the catalog away with the
    // gesture progress driving the scale + translation; if the gesture
    // commits we hand control back to the FTU empty state by calling
    // [onExitCatalog].
    val peelProgress = remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = locationEnabled) { progressFlow ->
        try {
            progressFlow.collect { event ->
                peelProgress.floatValue = event.progress
            }
            onExitCatalog()
        } catch (_: kotlinx.coroutines.CancellationException) {
            // Gesture cancelled mid-swipe — snap back.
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
            // FTU branch — title bar + rounded white panel + empty state all
            // scroll together so the user can pull the yellow header off in
            // landscape and still reach every CTA.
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
                        illustrationRes = R.drawable.illustration_big_mac,
                        title = "Start your order",
                        body = "Select a restaurant or delivery address to get started. " +
                            "Turn on location to find the nearest one.",
                        primaryAction = ButtonSpec(label = "Start order", onClick = onEnableLocation),
                        secondaryAction = ButtonSpec(label = "Enable location services", onClick = onEnableLocation),
                    )
                }
            }
        } else {
            // Catalog branch — the title bar scrolls along with the
            // chips and the menu cards in non-Book posture, just like
            // the FTU branch above. Book posture (foldable open with
            // vertical hinge) keeps the title bar pinned because both
            // panes have plenty of width and an extra vertical scroll
            // would feel out of place between the two pages.
            //
            // The predictive-back peel transform is applied directly on
            // the catalog Column inside [MenuCatalog]; wrapping the
            // scrollable Column in an outer Box would put a layer
            // between the inputs and the scroll state and breaks the
            // scroll on certain devices.
            MenuCatalog(
                header = header,
                peelProgress = peelProgress.floatValue,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun MenuCatalog(
    header: @Composable () -> Unit,
    peelProgress: Float,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(FakeMenuRepository.categories.first()) }
    val posture = rememberFoldingPosture()
    val items = FakeMenuRepository.forCategory(selectedCategory.id)

    if (posture is FoldingPosture.Book) {
        // Book posture (vertical hinge, two pages side-by-side): render
        // a left-rail of categories and the grid on the right. The hinge
        // sits visually between the two panes, matching the reading
        // experience of an open book. Title bar stays pinned above the
        // dual-pane layout — there's no single scroll axis that would
        // naturally carry it off.
        Column(modifier = modifier) {
            header()
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = UmainDimens.RadiusXl, topEnd = UmainDimens.RadiusXl))
                    .background(UmainColors.SurfaceMainLayer)
                    .padding(horizontal = UmainDimens.M),
            ) {
                Spacer(modifier = Modifier.width(0.dp))
                CategoryRail(
                    categories = FakeMenuRepository.categories,
                    selected = selectedCategory,
                    onSelect = { selectedCategory = it },
                    modifier = Modifier
                        .width(180.dp)
                        .fillMaxHeight(),
                )
                Spacer(modifier = Modifier.width(UmainDimens.M))
                MenuItemGrid(
                    items = items,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
    } else {
        // Non-Book posture (phones, tablets flat, foldables tabletop):
        // title bar + rounded-top lip + category chips + menu grid all
        // live inside a single Column + verticalScroll. The previous
        // LazyVerticalGrid-with-leading-items version did not reliably
        // carry the title bar with the scroll on every device, so the
        // catalog now mirrors the FTU branch's structure exactly: one
        // outer scrollable Column, then a rounded white panel below
        // the yellow header.
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            header()
            // Apply the predictive-back peel transform to the rounded
            // white panel (not the outer scrollable Column). Putting
            // `graphicsLayer` on the verticalScroll Column itself
            // blocked the title bar from scrolling on some devices.
            // The peel still looks right since the title bar is yellow
            // edge-to-edge — only the panel is what visually peels off.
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
                // Render the menu items two-per-row in a non-lazy Column.
                // The catalog has ~10-30 items per category — non-lazy is
                // acceptable for a showcase and side-steps the
                // LazyVerticalGrid-inside-verticalScroll prohibition.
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
                            // Pad the last row so a lone item doesn't
                            // stretch to fill the full width.
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vertical list of categories used as the left rail on Book-posture
 * foldables. Visually mirrors [CategoryChips] (same colours, same pill
 * radius) so swapping between postures doesn't feel jarring.
 */
@Composable
private fun CategoryRail(
    categories: List<MenuCategory>,
    selected: MenuCategory,
    onSelect: (MenuCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(UmainDimens.Xs),
    ) {
        items(items = categories, key = { it.id }) { category ->
            val background =
                if (category == selected) UmainColors.Gold400 else UmainColors.SurfaceInteractiveLayer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(UmainDimens.RadiusXxl))
                    .background(background)
                    .clickable { onSelect(category) }
                    .padding(horizontal = UmainDimens.M, vertical = UmainDimens.S),
            ) {
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = UmainColors.TextHighEmphasis,
                )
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
