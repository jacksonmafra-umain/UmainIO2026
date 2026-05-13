package com.umain.io2026.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.umain.io2026.data.FakeMenuRepository
import com.umain.io2026.data.model.MenuCategory
import com.umain.io2026.data.model.MenuItem
import com.umain.io2026.data.util.toPriceString
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Horizontal chip row used as the menu category picker.
 */
@Composable
fun CategoryChips(
    categories: List<MenuCategory>,
    selected: MenuCategory,
    onSelect: (MenuCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(UmainDimens.Xs),
        contentPadding =
            androidx.compose.foundation.layout
                .PaddingValues(vertical = UmainDimens.Xs),
    ) {
        items(items = categories, key = { it.id }) { category ->
            CategoryChip(
                category = category,
                isSelected = category == selected,
                onClick = { onSelect(category) },
            )
        }
    }
}

@Composable
private fun CategoryChip(
    category: MenuCategory,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val background = if (isSelected) UmainColors.Gold400 else UmainColors.SurfaceInteractiveLayer
    val textColor = UmainColors.TextHighEmphasis

    Box(
        modifier =
            Modifier
                .clip(RoundedCornerShape(UmainDimens.RadiusXxl))
                .background(background)
                .clickable(onClick = onClick)
                .padding(horizontal = UmainDimens.M, vertical = UmainDimens.S),
    ) {
        Text(
            text = category.label,
            color = textColor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Two-column grid of menu items. Used by the Book-posture catalog branch
 * (foldable open with a vertical hinge) where the dual-pane layout has
 * room for a dedicated lazy grid. Other postures render the grid as a
 * non-lazy `Column` of `Row` pairs inside the screen-level verticalScroll
 * so the title bar can scroll along with the menu cards.
 */
@Composable
fun MenuItemGrid(
    items: List<MenuItem>,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        verticalArrangement = Arrangement.spacedBy(UmainDimens.M),
        horizontalArrangement = Arrangement.spacedBy(UmainDimens.M),
        modifier = modifier.fillMaxWidth(),
    ) {
        items(items = items, key = { it.id }) { item -> MenuItemCard(item) }
    }
}

@Composable
internal fun MenuItemCard(item: MenuItem) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = 1.dp,
                    color = UmainColors.BorderButtonSecondary,
                    shape = RoundedCornerShape(20.dp),
                ).background(UmainColors.SurfaceMainLayer)
                .padding(UmainDimens.S),
        verticalArrangement = Arrangement.spacedBy(UmainDimens.S),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(item.accent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = item.name.first().toString(),
                style = MaterialTheme.typography.headlineLarge,
                color = UmainColors.TextHighEmphasis,
            )
        }
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium,
            color = UmainColors.TextHighEmphasis,
        )
        Text(
            text = item.tagline,
            style = MaterialTheme.typography.bodyMedium,
            color = UmainColors.TextMediumEmphasis,
        )
        Text(
            text = "${item.priceCents.toPriceString()} · ${item.kcal} kcal",
            style = MaterialTheme.typography.titleMedium,
            color = UmainColors.TextHighEmphasis,
        )
    }
}

@Preview(name = "Category chips", showBackground = true, widthDp = 393, heightDp = 80)
@Composable
private fun CategoryChipsPreview() {
    UmainIO2026Theme {
        CategoryChips(
            categories = FakeMenuRepository.categories,
            selected = FakeMenuRepository.categories.first(),
            onSelect = {},
        )
    }
}

@Preview(name = "Menu item grid", showBackground = true, widthDp = 393, heightDp = 640)
@Composable
private fun MenuItemGridPreview() {
    UmainIO2026Theme {
        MenuItemGrid(
            items = FakeMenuRepository.items.take(6),
        )
    }
}

