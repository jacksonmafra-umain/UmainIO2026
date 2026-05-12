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

`POST_NOTIFICATIONS` is declared in the manifest. On API 33+ the runtime
permission is requested **on the first tap** of any notification-posting
button via
[`rememberNotificationPermissionRequest`](../app/src/main/java/com/umain/io2026/platform/NotificationPermission.kt):

- **Rewards → "Notify me when I level up"** (`RewardsScreen`)
- **Home → "Start tracking" / "Advance to next stage"** (`HomeScreen`)

The helper wraps an `ActivityResultContracts.RequestPermission` launcher in
a Compose-friendly `() -> Unit`. If the user grants the permission, the
in-line `onGranted` lambda runs and `UmainNotifications.post*` actually
emits. If they deny, the lambda is silently dropped — no retry loop. The
helper short-circuits to `onGranted()` immediately on pre-Tiramisu
devices where the permission is granted at install time.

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
`rememberFoldingPosture()`.

The menu catalog reads this state and switches layouts:

- **Flat / Tabletop / regular phone**: horizontal category chips +
  two-column grid below.
- **Book** (foldable open, vertical hinge): a left-rail
  `CategoryRail` and the grid on the right — the hinge sits visually
  between the two panes.

See [`ui/menu/MenuScreen.kt`](../app/src/main/java/com/umain/io2026/ui/menu/MenuScreen.kt).

## Notifications — MetricStyle and Live Updates

Two entry points wired to in-app buttons:

- **Rewards screen → "Notify me when I level up"** calls
  [`UmainNotifications.postRewardsProgress`](../app/src/main/java/com/umain/io2026/platform/UmainNotifications.kt).
  On Android 17 the system renders a `Notification.ProgressStyle`
  (a.k.a. the "MetricStyle" template) tracking the user's current
  points against the next tier threshold. Pre-17 falls back to
  `BigTextStyle` + `setProgress`.

- **Home screen → "Track your last order"** drives an ongoing **Live
  Update** through
  [`UmainNotifications.postOrderTrackingLiveUpdate`](../app/src/main/java/com/umain/io2026/platform/UmainNotifications.kt).
  Each tap advances one stage of `OrderStage` (Received → Cooking
  → Bagging → OutForDelivery → Delivered). Same notification id is
  reused per stage so the system collapses subsequent updates into
  a single live entry; `setOngoing(true)`, `CATEGORY_PROGRESS` and
  `setOnlyAlertOnce(true)` are the canonical Live Update flags.
  The final tap calls `clearLiveUpdate(context)`.

## CoordinatorLayout — `UmainCoordinatorBanner`

[`ui/common/CoordinatorBanner.kt`](../app/src/main/java/com/umain/io2026/ui/common/CoordinatorBanner.kt)
hosts a real `androidx.coordinatorlayout.widget.CoordinatorLayout`
inside an `AndroidView` so the View-system Behavior contract is
exercised end-to-end. A custom `LiftOnDragBehavior` overrides
`onLayoutChild` and returns `true` to claim the step; it translates
the child 4 dp upward as a tangible proof that the behaviour is
participating in layout. Tap dismisses the banner. Future iterations
can swap in `SwipeDismissBehavior` once the project opts into
`com.google.android.material:material`.

## Concurrent — `MobileCodeFuture`

[`platform/MobileCodeFuture.kt`](../app/src/main/java/com/umain/io2026/platform/MobileCodeFuture.kt)
turns the signed-in mobile code into a
`com.google.common.util.concurrent.ListenableFuture<String>` via
`CallbackToFutureAdapter.getFuture { ... }` from
`androidx.concurrent:concurrent-futures-ktx:1.3.0`. The future is
intentionally Guava-shaped so consumers outside the coroutine world —
WorkManager `ListenableWorker`, the Car App template host, a
`RemoteViewsService` factory — can call into it without bringing
coroutines along.

## Car App — `MobileCodeCarService`

[`platform/MobileCodeCarService.kt`](../app/src/main/java/com/umain/io2026/platform/MobileCodeCarService.kt)
is the Android Auto / Automotive OS surface. The lifecycle:

1. The host (phone-side Android Auto, in-car Automotive OS) binds to
   the service declared in `AndroidManifest.xml`.
2. `onCreateSession()` returns a `Session` whose first screen is
   `MobileCodeCarScreen`.
3. The screen renders a `MessageTemplate` (built via the new
   `Header.Builder` API) reading the signed-in user from
   `UserRepository`. The `Refresh` action calls `invalidate()` to
   re-render.

The two `uses-feature` flags in the manifest (`automotive` and
`templates_host`) are both `required=false` so phone-only installs
still work. The service is dormant on a phone without a paired car —
the code is on the classpath ready to ship.

## ConstraintLayout — `ProfileHeader`

The drawer header is the only place in the showcase where Compose's
`ConstraintLayout` earns its weight: an avatar on the left needs to
centre against a variable-line text column on the right. The
implementation uses a **packed vertical chain** on the three text
refs (`createVerticalChain(name, email, meta, ChainStyle.Packed)`),
links the avatar's `top` / `bottom` to the chain ends, and switches
the meta line's `visibility = Gone` for the guest case so the chain
skips it without leaving a gap. Source:
[`ui/profile/ProfileDrawer.kt`](../app/src/main/java/com/umain/io2026/ui/profile/ProfileDrawer.kt).
