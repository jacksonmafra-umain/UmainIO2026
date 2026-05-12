# Platform interactions

A guide to the showcase-only behaviours that don't appear directly in the
four-tab Figma file but are wired up across the app.

## Glance widget

Add the **Umain rewards** widget from the launcher's widget picker. The
widget renders the signed-in user's loyalty balance and exposes two tap
targets:

- **Gold card** (background) — opens [`MainActivity`](../app/src/main/java/com/umain/io2026/MainActivity.kt)
  via `actionStartActivity(Intent(context, MainActivity::class.java))`.
- **"Earn +50" pill** — runs `IncrementPointsAction`, which calls
  `UserRepository.addPoints(50)` and re-renders every installed widget
  via `RewardsWidget().updateAll(context)`. The host's automatic
  cross-fade between snapshots is the closest we get to a continuous
  animation on the RemoteViews surface.

`@Preview` blocks at the bottom of
[`widget/RewardsWidget.kt`](../app/src/main/java/com/umain/io2026/widget/RewardsWidget.kt)
cover the partial / gold-tier / guest states; Android Studio renders
them through the `glance-appwidget-preview` artifact.

## Haptics

Every `PrimaryButton` press emits a `TextHandleMove` tick through
[`UmainHaptics.tap()`](../app/src/main/java/com/umain/io2026/ui/common/Haptics.kt).
Secondary buttons stay silent on purpose. Call sites that want a heavier
"confirm" / "reject" cue (e.g. a future delete-account flow) can reach for
the matching method on the same helper.

## Predictive Back

When the user is inside the menu catalog
([`MenuScreen.locationEnabled = true`](../app/src/main/java/com/umain/io2026/ui/menu/MenuScreen.kt))
and starts a back gesture from the screen edge, `PredictiveBackHandler`
emits a `Flow<BackEventCompat>` whose `progress` is plugged into a
`graphicsLayer` block. The page scales down, translates right and fades,
matching the system back animation seen on the launcher. Commit → FTU
state; cancel → snap back.

## Quick Settings tile

The user can add **Mobile Code** to their Quick Settings tray. Tapping it
flashes `STATE_ACTIVE` briefly, then routes via `startActivityAndCollapse`
into [`MainActivity`](../app/src/main/java/com/umain/io2026/MainActivity.kt)
with the Mobile Code deep-link extra so the activity can switch to the QR
tab. Source: [`platform/MobileCodeTileService.kt`](../app/src/main/java/com/umain/io2026/platform/MobileCodeTileService.kt).

## Notifications

[`UmainNotifications`](../app/src/main/java/com/umain/io2026/platform/UmainNotifications.kt)
exposes two posts:

- **`postTimeSensitive`** — a `CATEGORY_REMINDER`, `PRIORITY_HIGH` push
  that deep-links to the app. Use for promo windows like "Free fries
  Friday is live".
- **`postRewardsProgress`** — a `Notification.ProgressStyle` (a.k.a. the
  Android 17 MetricStyle template) that renders a progress arc tracking
  the user's tier. Falls back to `BigTextStyle` + `setProgress` on pre-API 37.

`POST_NOTIFICATIONS` is declared in the manifest. The helper silently
no-ops when the user hasn't granted it — a settings screen would trigger
the runtime request in a real app.

## Share

The **Share my code** button on the Mobile Code screen calls
[`ShareCenter.shareMobileCode`](../app/src/main/java/com/umain/io2026/platform/ShareCenter.kt),
which fires the system Sharesheet with the user's code id plus a stable
`https://umain.example/code/<id>` URL. On Android 14+ this surfaces the
direct-share preview row automatically.

## Splash → main animation

Added in [`MainActivity.onCreate`](../app/src/main/java/com/umain/io2026/MainActivity.kt):
the splash icon overshoots from `1×` to `1.25×` and back to `0`, then
fades — three parallel `ObjectAnimator`s coordinated through
`SplashScreen.setOnExitAnimationListener`. No `res/animator/` changes
needed.

## Folding posture

[`FoldingPosture`](../app/src/main/java/com/umain/io2026/platform/FoldingPosture.kt)
wraps `WindowInfoTracker.windowLayoutInfo` and exposes the most useful
bit — the orientation of the active fold — as a `Flat` / `Book` /
`Tabletop` sum type. Reachable from any composable via
`rememberFoldingPosture()`. A future menu detail / tabletop layout can
branch on this without touching the verbose `WindowLayoutInfo` /
`DisplayFeature` API.
