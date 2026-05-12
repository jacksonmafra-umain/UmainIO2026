package com.umain.io2026.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umain.io2026.data.UserRepository

/**
 * Rewards quick-glance widget.
 *
 * Surfaces the signed-in user's current loyalty balance on the user's home
 * screen. The widget reads [UserRepository] at composition time — refreshing
 * happens through the standard [androidx.glance.appwidget.AppWidgetManager]
 * channels triggered by [RewardsWidgetReceiver].
 *
 * Glance is the Compose runtime for app widgets — it renders into
 * [android.widget.RemoteViews] under the hood (the same surface that
 * `androidx.core:core-remoteviews` operates on).
 */
class RewardsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val user = UserRepository.currentUser.value

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFFFFBC0D)))
                    .cornerRadius(24.dp)
                    .padding(16.dp),
                horizontalAlignment = Alignment.Start,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = "Umain rewards",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF292929)),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(8.dp))
                Text(
                    text = if (user != null) "${user.loyaltyPoints} pts" else "Sign in to see points",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF292929)),
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                    ),
                    modifier = GlanceModifier.fillMaxWidth(),
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = user?.displayName?.let { "Hi $it" } ?: "Tap to open Umain",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF292929)),
                        fontSize = 12.sp,
                    ),
                )
            }
        }
    }
}
