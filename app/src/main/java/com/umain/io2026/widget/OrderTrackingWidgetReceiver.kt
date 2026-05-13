package com.umain.io2026.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * Registers [OrderTrackingWidget] with the system. The receiver is
 * declared in `AndroidManifest.xml` alongside its `app-widget-provider`
 * info XML and is the AppWidget host's entry point for waking the
 * widget up.
 */
class OrderTrackingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OrderTrackingWidget()
}
