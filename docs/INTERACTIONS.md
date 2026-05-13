# Platform interactions

A guide to the showcase-only behaviours that don't appear directly in the
four-tab Figma file but are wired up across the app.

## Glance widgets

Two widgets are exposed from the launcher's widget picker.

### Umain rewards

[`widget/RewardsWidget.kt`](../app/src/main/java/com/umain/io2026/widget/RewardsWidget.kt)
renders the signed-in user's loyalty balance with a tier-progress
`LinearProgressIndicator` underneath (filling from the previous tier's
threshold to the next). Two tap targets:

- **Gold card** (background) — opens [`MainActivity`](../app/src/main/java/com/umain/io2026/MainActivity.kt)
  via `actionStartActivity(Intent(context, MainActivity::class.java))`.
- **"Earn +50" pill** — runs `IncrementPointsAction`, which calls
  `UserRepository.addPoints(50)` and re-renders every installed widget
  via `RewardsWidget().updateAll(context)`. The host's automatic
  cross-fade between snapshots is the closest we get to a continuous
  animation on the RemoteViews surface.

`@Preview` blocks at the bottom of `RewardsWidget.kt` cover the
partial / gold-tier / guest states; Android Studio renders them
through the `glance-appwidget-preview` artifact.

### Umain order tracking

[`widget/OrderTrackingWidget.kt`](../app/src/main/java/com/umain/io2026/widget/OrderTrackingWidget.kt)
mirrors the Live Update notification on the home screen. It reads
[`OrderTrackingRepository.currentStage`](../app/src/main/java/com/umain/io2026/data/OrderTrackingRepository.kt)
and renders a headline, detail line and a `LinearProgressIndicator`
filled to the stage's `progressPercent` (Received 10 → Cooking 45 →
Bagging 75 → Out for delivery 90 → Delivered 100). The widget tap
opens [`MainActivity`](../app/src/main/java/com/umain/io2026/MainActivity.kt);
the empty state invites the user to start tracking from inside the app.

The repository is the single source of truth shared by three surfaces:

1. The in-app order-tracker tile in [`HomeScreen`](../app/src/main/java/com/umain/io2026/ui/home/HomeScreen.kt).
2. The Live Update notification posted by `UmainNotifications.postOrderTrackingLiveUpdate`.
3. The home-screen widget rendered by `OrderTrackingWidget`.

Whenever the user taps the in-app tile, `HomeScreen` writes the new
stage to `OrderTrackingRepository`, posts the matching notification
and calls `OrderTrackingWidget().updateAll(context)` so every
installed widget instance re-renders with the new snapshot. Both
widgets also observe their `StateFlow`s via `collectAsState` inside
`provideContent`, so further emissions trigger a recomposition while
the widget session is alive without any extra plumbing.

### Lottie animation on the order surfaces

The user-supplied [`res/raw/track.lottie`](../app/src/main/res/raw/track.lottie)
ships as a `.lottie` (dotLottie zip) and is loaded through Airbnb's
`lottie-compose:6.7.1`. The Lottie appears on two surfaces, both
driven by `OrderStage.progressFraction()` so they always agree:

- **In-app tile** — `HomeScreen.OrderTrackerTile` plays the animation
  live. When no stage is active the composition loops as a "tap to
  start" cue; once a stage is set, the animation pauses at the matching
  fraction of its timeline (`stage.progressPercent / 100`).
- **Widget** — RemoteViews cannot host the `LottieAnimationView`
  custom view, so [`LottieFrameRenderer`](../app/src/main/java/com/umain/io2026/widget/LottieFrameRenderer.kt)
  draws a single frame of the same composition at the stage's progress
  to a `Bitmap`, which `OrderTrackingWidget` then surfaces through
  `androidx.glance.ImageProvider`. The still frame updates with every
  stage advance even though it cannot animate continuously.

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

The mapping is gated on `FoldingFeature.isSeparating == true`. Several
regular phones and emulators report a `FoldingFeature` even when the
hinge isn't actually splitting the window — accepting that signal made
the menu catalog flip into a dual-pane layout on landscape phones. Only
honour a fold that the system has declared as logically separating the
window into two halves; otherwise treat the device as `Flat`.

The menu catalog itself no longer branches on posture: it always
renders the single-column scrolling layout (title bar + chips + two-up
cards) so the yellow header scrolls off in landscape on every device.
The `FoldingPosture` helper is still wired up for future consumers.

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

## Compose Remote — rewards tier badge

The Rewards tab header is rendered with **Compose Remote**
(`androidx.compose.remote:remote-creation-compose` +
`androidx.compose.remote:remote-player-view` 1.0.0-alpha010). The pipeline
has three steps:

1. **Author.**
   [`RewardsBadgeRemoteDoc`](../app/src/main/java/com/umain/io2026/platform/remote/RewardsBadgeRemoteDoc.kt)
   is a `@RemoteComposable` that describes the badge with the creation
   DSL — `RemoteBox`, `RemoteColumn`, `RemoteText`, `RemoteModifier`,
   `RemoteColor`, `.rs` / `.rdp` extensions. Nodes inside this function
   must come from `androidx.compose.remote.creation.compose.*`; mixing
   in regular `androidx.compose.foundation.*` nodes is a compile-time
   applier mismatch.

2. **Capture.**
   [`RewardsBadge`](../app/src/main/java/com/umain/io2026/platform/remote/RewardsBadge.kt)
   calls `rememberRemoteDocument { RewardsBadgeRemoteDoc(...) }` from
   `remote-creation-compose`. That helper spins up a `Recomposer` against
   an internal virtual display, walks the `@RemoteComposable` tree once
   per parameter change, encodes the tree to a portable byte buffer and
   parses it back into a `CoreDocument`. The returned
   `MutableState<CoreDocument?>` is `null` until the capture lands; the
   host draws a fixed-size empty `Box` in the meantime so the surrounding
   `LazyColumn` doesn't reflow when the badge arrives.

3. **Play.** Once the document is non-null we wrap it in
   `androidx.compose.remote.player.core.RemoteDocument(coreDocument)` and
   hand it to a `RemoteComposePlayer` View via `AndroidView`. The same
   bytes could be sent to any other player implementation — a Wear face,
   an Android Auto cluster, a `RemoteViews`-backed widget host. We render
   on-device so the round-trip is visible end to end.

`remote-player-compose`'s `RemoteDocumentPlayer` is the official Compose
wrapper for the View-side player, but in 1.0.0-alpha010 the whole
artifact is `@RestrictTo(LIBRARY_GROUP)`. The View-side
`RemoteComposePlayer.setDocument(RemoteDocument)` call is fully public,
so the badge stays under the project's lint baseline. When the Compose
wrapper graduates the host shrinks to a single `RemoteDocumentPlayer(...)`
call.

The Compose Remote compiler plugin currently emits two
`Calling a UI Composable …` warnings for the `Box` / `AndroidView` calls
inside `RewardsBadge` — a known false positive from the applier
inference. Suppressed in the KDoc but not in the file; left as warnings
so the upstream fix is easy to spot.

## Landscape title bar

Each top-level destination receives a `header: @Composable () -> Unit`
slot from `DestinationHost` and renders the bar as the first child of
its own scrolling container — `Column.verticalScroll` for Home,
Rewards, Mobile Code and the menu catalog/FTU branch. The title bar
therefore scrolls together with the page content; pulling up in
landscape rolls the yellow header off the top.

The bar itself collapses to a compact metrics variant when
`LocalConfiguration.current.screenHeightDp < 500`:

| Metric                  | Tall window | Short window |
|-------------------------|------------:|-------------:|
| Title text top padding  | 68dp        | 16dp         |
| Title text bottom padding | 58dp      | 16dp         |
| Profile bubble size     | 52dp        | 40dp         |
| Profile bubble icon     | 36dp (≈70%) | 28dp (≈70%)  |
| Total bar height (≈)    | 170dp       | 56dp         |

Source: [`ui/common/TitleBar.kt::titleBarMetrics`](../app/src/main/java/com/umain/io2026/ui/common/TitleBar.kt).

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
