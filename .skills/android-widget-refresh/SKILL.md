---
name: android-widget-refresh
description: Force the home-screen widgets (rewards + order tracking) to redraw on the connected device. Trigger when the user says "widget is stuck", "widget doesn't update", "refresh the widgets", or after changing widget-related code without reinstalling.
---

# Refresh both Glance widgets

The two widgets in this project follow the canonical Glance pattern of
observing their repository's `StateFlow` inside `provideContent`. They
re-render automatically while the widget session is alive — but when
the session is idle (after the launcher has been backgrounded) a
manual nudge is needed.

1. Trigger the system AppWidget update broadcast:

   ```bash
   adb shell am broadcast -a android.appwidget.action.APPWIDGET_UPDATE
   ```

2. If the rewards widget still shows stale points (or the order
   tracker is stuck on a previous stage), force-redraw via the app:

   ```bash
   # Launch + immediately background so the in-app code path runs
   adb shell am start -n com.umain.io2026/.MainActivity
   adb shell input keyevent KEYCODE_HOME
   ```

   That re-bootstraps `UserRepository` /
   `OrderTrackingRepository`, which then emits onto the StateFlow.

3. If neither path helps, the widget host itself may have lost the
   provider binding. The recovery is to remove and re-add the widget
   from the home screen launcher. There's no `adb` substitute for
   that step — explain the manual workflow to the user.

4. Do **not** call `pm clear com.umain.io2026` to "force a fresh
   state" — it nukes the user's signed-in session and rewards
   balance. Only suggest it after explicit confirmation.
