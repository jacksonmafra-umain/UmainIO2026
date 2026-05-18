package com.umain.io2026.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ChainStyle
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.skydoves.compose.stability.runtime.TraceRecomposition
import com.umain.io2026.data.model.User
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme

/**
 * Contents of the side drawer that slides in when the user taps the profile
 * icon in the title bar.
 *
 * The host renders this inside a [androidx.compose.material3.ModalNavigationDrawer]
 * — which itself wraps the same gesture model as
 * [androidx.drawerlayout.widget.DrawerLayout] from the view system. We use the
 * Compose drawer instead of the legacy one so the entire screen tree stays in
 * Compose, while still showcasing the same edge-swipe + flick gesture.
 *
 * `verticalScroll` is applied to the rows because in landscape the drawer
 * height shrinks below the natural height of the entries. The Column
 * also pulls in `navigationBarsPadding()` so the last row never hides
 * behind the gesture bar when the drawer is fully extended.
 *
 * @param user The currently authenticated user, or `null` when signed out.
 * @param onSignOut Invoked when the user taps "Sign out" — the host clears the
 *        cached user and the navigation graph routes back to login.
 * @param onClose Invoked when an item that closes the drawer (e.g. a settings
 *        entry) is selected.
 * @param onProfileClick Invoked when the user taps the profile header at the
 *        top of the drawer. The host closes the drawer and opens the
 *        server-driven `DynamicProfileScreen` overlay.
 */
@Composable
@TraceRecomposition(tag = "ProfileDrawer")
fun ProfileDrawerContent(
    user: User?,
    onSignOut: () -> Unit,
    onClose: () -> Unit,
    onProfileClick: () -> Unit,
) {
    ModalDrawerSheet(
        drawerContainerColor = UmainColors.SurfaceMainLayer,
        drawerContentColor = UmainColors.TextHighEmphasis,
        modifier = Modifier.fillMaxHeight(),
    ) {
        Column(
            modifier =
                Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(UmainDimens.L),
            verticalArrangement = Arrangement.spacedBy(UmainDimens.M),
        ) {
            ProfileHeader(user = user, onClick = onProfileClick)

            ProfileDrawerRow(
                icon = Icons.Filled.Favorite,
                label = "Favorites",
                onClick = onClose,
            )
            ProfileDrawerRow(
                icon = Icons.Filled.LocationOn,
                label = "Saved addresses",
                onClick = onClose,
            )
            ProfileDrawerRow(
                icon = Icons.Filled.Notifications,
                label = "Notifications",
                onClick = onClose,
            )
            ProfileDrawerRow(
                icon = Icons.Filled.Settings,
                label = "Settings",
                onClick = onClose,
            )
            ProfileDrawerRow(
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                label = "Sign out",
                onClick = onSignOut,
            )
        }
    }
}

/**
 * Drawer header — refactored to ConstraintLayout for the canonical
 * "avatar on the left + multi-line column of text on the right, both
 * vertically centred against the tallest column" recipe.
 *
 *  - The text lines are arranged as a packed vertical chain anchored
 *    between the parent's top and bottom, so the whole text block stays
 *    vertically centred regardless of how many lines render (a guest
 *    user only renders two).
 *  - The avatar's top/bottom anchors link to the text chain's first
 *    and last refs, so the avatar centres against whatever the chain
 *    measures out to.
 *  - The text refs use `Dimension.fillToConstraints` for width so a
 *    very long email truncates within the row instead of overflowing.
 */
@Composable
private fun ProfileHeader(
    user: User?,
    onClick: () -> Unit,
) {
    ConstraintLayout(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(UmainColors.SurfaceInteractiveLayer)
                .clickable(onClick = onClick)
                .padding(UmainDimens.M),
    ) {
        val (avatar, name, email, meta) = createRefs()

        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(UmainColors.Gold400)
                    .constrainAs(avatar) {
                        start.linkTo(parent.start)
                        top.linkTo(name.top)
                        bottom.linkTo((if (user != null) meta else email).bottom)
                    },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = (user?.displayName?.firstOrNull() ?: '?').toString().uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = UmainColors.TextConstantDark,
            )
        }

        Text(
            text = user?.displayName ?: "Guest",
            style = MaterialTheme.typography.titleMedium,
            color = UmainColors.TextHighEmphasis,
            maxLines = 1,
            modifier =
                Modifier.constrainAs(name) {
                    start.linkTo(avatar.end, margin = UmainDimens.M)
                    end.linkTo(parent.end)
                    top.linkTo(parent.top)
                    width = Dimension.fillToConstraints
                },
        )
        Text(
            text = user?.email ?: "Not signed in",
            style = MaterialTheme.typography.bodyMedium,
            color = UmainColors.TextMediumEmphasis,
            maxLines = 1,
            modifier =
                Modifier.constrainAs(email) {
                    start.linkTo(name.start)
                    end.linkTo(parent.end)
                    top.linkTo(name.bottom, margin = 2.dp)
                    width = Dimension.fillToConstraints
                },
        )
        Text(
            text = user?.let { "Member since ${it.memberSince} · ${it.loyaltyPoints} pts" } ?: "",
            style = MaterialTheme.typography.bodyMedium,
            color = UmainColors.TextMediumEmphasis,
            maxLines = 1,
            modifier =
                Modifier.constrainAs(meta) {
                    start.linkTo(name.start)
                    end.linkTo(parent.end)
                    top.linkTo(email.bottom, margin = 2.dp)
                    bottom.linkTo(parent.bottom)
                    width = Dimension.fillToConstraints
                    visibility =
                        if (user == null) {
                            androidx.constraintlayout.compose.Visibility.Gone
                        } else {
                            androidx.constraintlayout.compose.Visibility.Visible
                        }
                },
        )

        createVerticalChain(name, email, meta, chainStyle = ChainStyle.Packed)
    }
}

@Composable
private fun ProfileDrawerRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = UmainDimens.M, vertical = UmainDimens.S),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(UmainDimens.M),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = UmainColors.TextHighEmphasis)
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = UmainColors.TextHighEmphasis,
        )
    }
}

@Preview(name = "Profile drawer — signed in", showBackground = true, widthDp = 320, heightDp = 720)
@Composable
private fun ProfileDrawerSignedInPreview() {
    UmainIO2026Theme {
        ProfileDrawerContent(
            user =
                User(
                    id = "jackson@umain.com",
                    displayName = "Jackson",
                    email = "jackson@umain.com",
                    loyaltyPoints = 3450,
                    memberSince = 2024,
                ),
            onSignOut = {},
            onClose = {},
            onProfileClick = {},
        )
    }
}

@Preview(name = "Profile drawer — guest", showBackground = true, widthDp = 320, heightDp = 720)
@Composable
private fun ProfileDrawerGuestPreview() {
    UmainIO2026Theme {
        ProfileDrawerContent(user = null, onSignOut = {}, onClose = {}, onProfileClick = {})
    }
}
