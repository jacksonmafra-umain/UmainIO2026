package com.umain.io2026.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.umain.io2026.R
import com.umain.io2026.data.FakeMenuRepository
import com.umain.io2026.ui.common.ButtonSpec
import com.umain.io2026.ui.common.UmainEmptyState
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens

/**
 * Menu tab.
 *
 * On first launch the user has not enabled location yet, so we render the
 * Figma `FTU + Location = Off` empty state (Big Mac illustration + two CTAs).
 * Toggling [locationEnabled] swaps the empty state for the menu grid — useful
 * for demoing animated state changes.
 */
@Composable
fun MenuScreen(
    modifier: Modifier = Modifier,
) {
    var locationEnabled by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceBottomLayer),
    ) {
        // The main page area sits on top of the title bar with rounded top corners.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = UmainDimens.RadiusXl, topEnd = UmainDimens.RadiusXl))
                .background(UmainColors.SurfaceMainLayer)
                .padding(horizontal = UmainDimens.M),
        ) {
            Spacer(modifier = Modifier.height(UmainDimens.DeviceTopGutter))

            if (!locationEnabled) {
                UmainEmptyState(
                    illustrationRes = R.drawable.illustration_big_mac,
                    title = "Start your order",
                    body = "Select a restaurant or delivery address to get started. " +
                            "Turn on location to find the nearest one.",
                    primaryAction = ButtonSpec(label = "Start order") {
                        locationEnabled = true
                    },
                    secondaryAction = ButtonSpec(label = "Enable location services") {
                        locationEnabled = true
                    },
                )
            } else {
                MenuCatalog(modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f))
            }
        }
    }
}

@Composable
private fun ColumnScope.MenuCatalog(modifier: Modifier = Modifier) {
    var selectedCategory by remember { mutableStateOf(FakeMenuRepository.categories.first()) }

    Column(modifier = modifier) {
        CategoryChips(
            categories = FakeMenuRepository.categories,
            selected = selectedCategory,
            onSelect = { selectedCategory = it },
        )
        Spacer(modifier = Modifier.height(UmainDimens.M))
        MenuItemGrid(
            items = FakeMenuRepository.forCategory(selectedCategory.id),
            modifier = Modifier.weight(1f),
        )
    }
}
