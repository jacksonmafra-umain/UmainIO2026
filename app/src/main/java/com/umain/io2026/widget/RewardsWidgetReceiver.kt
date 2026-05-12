package com.umain.io2026.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * Registers [RewardsWidget] with the system so it can be added to the home
 * screen. The receiver is declared in `AndroidManifest.xml` alongside its
 * `app-widget-provider` info XML.
 */
class RewardsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RewardsWidget()
}
