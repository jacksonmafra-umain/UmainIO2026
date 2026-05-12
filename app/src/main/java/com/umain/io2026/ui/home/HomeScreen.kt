package com.umain.io2026.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.umain.io2026.data.FakeForYouRepository
import com.umain.io2026.data.UserRepository
import com.umain.io2026.data.model.ForYouCard
import com.umain.io2026.ui.common.PrimaryButton
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens

/**
 * Home tab — the "For You" personalized feed.
 *
 * The header greets the user by display name, followed by a vertical list of
 * promo cards backed by [FakeForYouRepository]. The whole screen scrolls
 * naturally — the floating tab bar sits on top via the host scaffold.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val user by UserRepository.currentUser.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceBottomLayer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = UmainDimens.RadiusXl, topEnd = UmainDimens.RadiusXl))
                .background(UmainColors.SurfaceMainLayer),
        ) {
            Spacer(modifier = Modifier.height(UmainDimens.L))
            Text(
                text = "Hello, ${user?.displayName ?: "friend"}",
                style = MaterialTheme.typography.headlineLarge,
                color = UmainColors.TextHighEmphasis,
                modifier = Modifier.padding(horizontal = UmainDimens.M),
            )
            Text(
                text = "Here's what's hot in your area today.",
                style = MaterialTheme.typography.bodyLarge,
                color = UmainColors.TextMediumEmphasis,
                modifier = Modifier.padding(horizontal = UmainDimens.M),
            )

            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = UmainDimens.M,
                    vertical = UmainDimens.L,
                ),
                verticalArrangement = Arrangement.spacedBy(UmainDimens.M),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                items(FakeForYouRepository.cards, key = { it.id }) { card ->
                    ForYouTile(card)
                }
            }
        }
    }
}

@Composable
private fun ForYouTile(card: ForYouCard) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(card.accent)
            .padding(UmainDimens.L),
        verticalArrangement = Arrangement.spacedBy(UmainDimens.S),
    ) {
        Text(
            text = card.title,
            style = MaterialTheme.typography.headlineLarge,
            color = UmainColors.TextConstantDark,
        )
        Text(
            text = card.subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = UmainColors.TextConstantDark,
        )
        PrimaryButton(label = card.cta, onClick = {})
    }
}
