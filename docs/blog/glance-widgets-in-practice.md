# Glance widgets in practice: the bits the docs gloss over

I was catching up on The Android Show (Developers' Cut 2026) and it turns out my little widget hobby is about to get a lot more crowded. Google just announced that Android Auto is opening up to widgets in a big way, adapting to everything from a Polestar's wide screen to a Mini's round one. If there are 250 million compatible cars out there, that's a lot of dashboards to fill.

The purpose of this demo repo is to figure out these "remote" surfaces before they're fully mainstream. We're currently covering two topics:
1. Jetpack Glance for home-screen (and now car-screen) widgets (this post).
2. Shipping Compose trees with RemoteCompose (the other post in this folder).

I just spent a week shipping two home-screen widgets for a side project — one that surfaces a loyalty-points balance, another that mirrors a live order-tracking notification. They share an interesting property: the in-app screen, the notification shade and the widget all need to agree on the same piece of state, otherwise the user is left wondering which surface to believe.

## The 30-second pitch

[Glance](https://developer.android.com/develop/ui/compose/glance) is "Compose, but for the surfaces that can't actually run Compose." On the home screen—and now on the Android Auto dashboard—Glance writes your composable tree into a [`RemoteViews`](https://developer.android.com/reference/android/widget/RemoteViews) hierarchy.

That last word matters more than you'd think — RemoteViews is a serialised, restricted view tree shipped to the launcher process. With the new Android Auto experience, these widgets also get the Material 3 Expressive treatment, meaning they adapt to any screen size or shape. You don't get to draw arbitrary pixels; you get to *describe* an arrangement of system view types and let the car or the phone render them.

Conceptually the API has two pieces:

- A
  [`GlanceAppWidget`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:glance/glance-appwidget/src/main/java/androidx/glance/appwidget/GlanceAppWidget.kt)
  — your widget's content (a `provideGlance` method that calls
  `provideContent { /* compose-y things */ }`).
- A
  [`GlanceAppWidgetReceiver`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:glance/glance-appwidget/src/main/java/androidx/glance/appwidget/GlanceAppWidgetReceiver.kt)
  — declared in the manifest, points back to the widget.

Plus the usual AppWidget paraphernalia: an `appwidget-provider` XML, a
description string, an initial layout. None of that is Glance-specific.

## Setting one up

Skipping straight to the punchline:

```kotlin
class RewardsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            // Your composable tree goes here.
        }
    }
}

class RewardsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RewardsWidget()
}
```

Add the receiver to the manifest with an `appwidget-provider` resource
and you're done. Five lines of Kotlin, two XML files, and you've got a
working widget that says "Hello world." First win.

## The gotcha that ate two hours of my life

I wired the rewards widget to a `UserRepository` singleton holding a
`StateFlow<User?>`. My first instinct, reasonable in any normal Compose
context, was:

```kotlin
override suspend fun provideGlance(context: Context, id: GlanceId) {
    val user = UserRepository.currentUser.value  // ← snapshot once
    provideContent {
        RewardsWidgetBody(user = user)
    }
}
```

This worked fine, *until I tried to update the widget from inside the
app.* I'd advance an order stage, call
`OrderTrackingWidget().updateAll(context)`, and the widget would either
stay on the previous frame or land a frame behind. Each `updateAll` was
supposed to trigger a fresh `provideGlance`. It did. The fresh
`provideGlance` read the latest `.value`. That should have been enough.

Eventually I noticed the canonical Glance pattern reads the flow
*inside* `provideContent`, not above it:

```kotlin
override suspend fun provideGlance(context: Context, id: GlanceId) {
    provideContent {
        val user by UserRepository.currentUser.collectAsState()  // ← observe
        RewardsWidgetBody(user = user)
    }
}
```

The first version snapshots a single value; the second one
*subscribes*. While the widget's Glance session is alive — which is
"while the launcher cares about it" — every emission of the flow drives
a recomposition. You stop needing `updateAll` for state-driven changes
(you still want to call it as a wake-up nudge for when the session is
idle, but it's no longer the primary refresh mechanism).

If you remember nothing else about this article: **observe flows inside
`provideContent`**. The compiler won't complain about the other shape,
and most of the time it'll work. The 5% of the time it doesn't is when
you're already debugging at 1am.

## ActionCallback: making widgets do things

Glance ships with
[`ActionCallback`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:glance/glance-appwidget/src/main/java/androidx/glance/appwidget/action/ActionCallback.kt)
for interactive actions. It's a `suspend` callback that runs in the
widget host's process. The pattern:

```kotlin
class IncrementPointsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        UserRepository.addPoints(delta = 50)
        RewardsWidget().updateAll(context)
    }
}
```

You wire it to a clickable area via `actionRunCallback<IncrementPointsAction>()`.
To open an activity instead, use `actionStartActivity(...)`. Both are
in
[`androidx.glance.appwidget.action`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:glance/glance-appwidget/src/main/java/androidx/glance/appwidget/action/).

The `IncrementPointsAction` above is what powers the "Earn +50" pill on
my rewards widget. Tap → repo mutates → widget redraws → users feel
rewarded for tapping a thing on their home screen. Capitalism.

## The RemoteViews ceiling, and how to scrape against it

Here's the thing the docs phrase carefully and that you'll hit the
moment your designer asks for something cool.

Glance composes into RemoteViews. RemoteViews is the IPC-friendly view
tree that the launcher renders. **Custom views are not allowed there.**
If you want a fancy Lottie animation, a video, a `MotionLayout` —
RemoteViews shrugs. The launcher only knows how to inflate the system
view types declared in
[`RemoteViews`](https://developer.android.com/reference/android/widget/RemoteViews)
and friends.

Practical consequences:

- `LottieAnimationView` (Airbnb's) and `DotLottieAnimation` (LottieFiles')
  can't live on a widget.
- `WebView`, `MapView`, anything that JIT-renders pixels at frame rate —
  also no.
- You *can* show animated GIFs / WebPs / HEIFs through
  `AnimatedImageDrawable` (it ships as a system drawable type, not a
  custom view).
- You *can* show pre-rendered `Bitmap`s via `ImageProvider`.

When the designer wanted a Lottie animation on the order-tracking
widget, I shrugged, opened the `.lottie` file and rendered it offline:

```kotlin
val composition = LottieCompositionFactory
    .fromRawResSync(context, R.raw.track)
    .value
val drawable = LottieDrawable().apply {
    this.composition = composition
    this.progress = stage.progressPercent / 100f
    setBounds(0, 0, sizePx, sizePx)
}
val bitmap = createBitmap(sizePx, sizePx)
drawable.draw(Canvas(bitmap))
```

That `bitmap` then goes through `Image(provider = ImageProvider(bitmap), ...)`
and shows up as a still frame on the widget. Every stage advance
produces a new bitmap, so the animation walks through its timeline one
step at a time. Not the same as 60fps playback, but it looks
intentional.

The full helper is in
[`widget/LottieFrameRenderer.kt`](../../app/src/main/java/com/umain/io2026/widget/LottieFrameRenderer.kt),
called from
[`widget/OrderTrackingWidget.kt`](../../app/src/main/java/com/umain/io2026/widget/OrderTrackingWidget.kt).

## Progress indicators, and other small joys

Glance ships small but useful Material 3 primitives.
[`LinearProgressIndicator`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:glance/glance-appwidget/src/main/java/androidx/glance/appwidget/LinearProgressIndicator.kt)
and
[`CircularProgressIndicator`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:glance/glance-appwidget/src/main/java/androidx/glance/appwidget/CircularProgressIndicator.kt)
are both there, both backed by the platform `ProgressBar` RemoteView.
The rewards widget uses one for tier progress; the order-tracking
widget uses one to mirror the live-update notification's progress arc.
Both look indistinguishable from "this is a real Compose surface" until
you peer at the layout inspector.

## Previews actually work

The `glance-appwidget-preview` artifact (debug-only — your release APK
does *not* grow) gives you `@Preview` on widget composables. Mark the
body composable top-level (so previews can reach it without
instantiating the receiver), pass synthetic data, and Android Studio
renders it inline.

```kotlin
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 160)
@Composable
private fun OrderTrackingWidgetCookingPreview() {
    OrderTrackingWidgetBody(stage = OrderStage.Cooking)
}
```

This is the single fastest iteration loop I've found for widget UI.

## Where to go from here

If you're shipping widgets today, Glance is the right call. The rough edges are real but they're well-documented, and the alternative — writing the RemoteViews tree by hand — is the kind of thing you only do once before swearing it off forever.

With the 2026 updates, we're looking at a future where your widget might be Sitting next to a Gemini prompt asking to order your usual tacos on DoorDash. They even teased a "Create My Widget" feature where Gemini generates adaptive Glance layouts on the fly. No pressure on us developers, right?

- [The Android Show: Developers' Cut 2026](https://android-developers.googleblog.com/2026/05/the-android-show-developers-cut-2026.html) — where Google told us our cars are now "intelligence systems."
- [Latest Android Updates](https://developer.android.com/latest-updates) — the official portal for all things new.
- [Glance dev guide](https://developer.android.com/develop/ui/compose/glance) — the canonical starting point.
- [Glance source tree](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:glance/) — the integration-tests/demos folder is gold.
- [`ImageAppWidget.kt`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:glance/glance-appwidget/integration-tests/demos/src/main/java/androidx/glance/appwidget/demos/ImageAppWidget.kt) — every `ImageProvider` variant in one place.
- [`ProgressIndicatorAppWidget.kt`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:glance/glance-appwidget/integration-tests/demos/src/main/java/androidx/glance/appwidget/demos/ProgressIndicatorAppWidget.kt) — every Glance progress indicator variant.
- [Releases page](https://developer.android.com/jetpack/androidx/releases/glance) — version history, including the `1.2.0-rc01` line this project pulls.

Catch you on the next widget.
