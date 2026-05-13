# Compose Remote: how to ship a Compose tree over the wire

I was watching The Android Show (the Developers' Cut 2026) the other day and realized that the "intelligence system" future Google is talking about is basically a giant playground for the stuff I've been poking at. Gemini is moving into the car, understanding if a 65-inch TV will fit in your trunk, or ordering double tacos on DoorDash while you navigate to the Polestar 4's next charging stop.

The purpose of this demo repo is to figure out how to build for that world. We're looking at how to render UI on surfaces that aren't just a phone screen—like a Lucid's dashboard or a Mini's circular display. So far, this series covers two main topics:
1. Shipping Compose trees over the wire with Compose Remote (this post).
2. Building widgets that don't suck using Jetpack Glance (the other post in this folder).

Some context on why I started this: I needed to render the same little badge on three surfaces — an in-app screen, a Wear watch face (eventually), and an Android Auto cluster. Three implementations? Three QA cycles? Three different teams asking why their version doesn't match the design? Nope.

Enter Compose Remote. It is, roughly, "describe a Compose tree, serialise it to bytes, render those bytes anywhere a Compose Remote player exists." It's still in alpha (1.0.0-alpha010 as of writing), the API surface jumps around between releases, and the official Compose wrapper is `@RestrictTo(LIBRARY_GROUP)` for now. I shipped it anyway. Here's how it went.

## A different paradigm for server-driven UI

Before we dive into the code, it's worth zooming out for a second.
Jaewoong Eum wrote a great
[ProAndroidDev piece on this in November](https://proandroiddev.com/remotecompose-another-paradigm-for-server-driven-ui-in-jetpack-compose-92186619ba8f)
that frames Compose Remote really crisply, and I'm going to lean on
his framing for the rest of this section.

The classic server-driven UI playbook on Android has always been one
of three things:

- **JSON / DSL on the wire** (Epoxy, Shopify-style component trees).
  Easy to author, but the expressiveness ceiling is low — custom
  Canvas, real animations, gesture-driven effects all bottom out
  against the schema.
- **WebView**. Maximum expressiveness, maximum cost — process
  isolation, gesture conflicts, font / theme drift, memory pressure.
- **Pre-built component schemas** (App Functions–style typed UI,
  Slack-style Block Kit). Great for forms; awkward for anything that
  needs to draw.

Compose Remote sits somewhere else entirely. As Eum puts it, the
trick is that the serialiser *intercepts drawing operations at the
Canvas level* — it captures **what Compose would draw**, not **what
Compose was written to express**. The wire format is a binary
`RemoteComposeBuffer` made up of ~93 low-level operations: things
like `DRAW_RECT`, `DRAW_TWEEN_PATH`, `DRAW_BITMAP`, plus state
primitives (`FloatExpression`, `NamedVariable`, `TimeAttribute`) and
interaction ops (`CLICK_AREA`, particle systems). The player on the
other end doesn't need to know what a `RewardsBadge` is; it just
needs to know how to execute those ~93 ops.

The practical consequence: any UI you can build with the
Compose-Remote DSL — custom canvas drawing, springs, particle
systems, gesture handlers — ships as a byte array and renders with
native performance on the other side. No schema synchronisation,
no JSON-shaped subset of your design system, no WebView round-trip.

Three constraints worth keeping in mind, though, that the article
doesn't dwell on but you'll hit in practice:

1. **The DSL is a subset of Compose.** No `LazyColumn`, no
   `AndroidView`, no animation graph. You can express drawing and
   state but not arbitrary tree composition — see the alpha source
   tree for the canonical inventory.
2. **The compiler plugin is the API contract.** `@RemoteComposable`
   and `RemoteModifier` look like normal Compose; they aren't. The
   applier mismatch is enforced at compile time.
3. **The player surface is still alpha-restricted.** The Compose
   wrapper is `@RestrictTo(LIBRARY_GROUP)` in 1.0.0-alpha010, which
   is what forces the `AndroidView` workaround later in this post.

With that mental model loaded, on to the code.

## Two halves: creation and player

You import two artifact groups:

- **Creation** — `androidx.compose.remote:remote-creation-compose` (the
  Compose DSL), `:remote-creation`, `:remote-core`. This is where you
  *write* your remote document.
- **Player** —
  [`androidx.compose.remote:remote-player-view`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/remote-player-view/)
  (the official View-based renderer), `:remote-player-core`. This is
  where you *display* one.

There's a
[`remote-player-compose`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/remote-player-compose/)
artifact that gives you a `RemoteDocumentPlayer` composable, but the
whole module is `@RestrictTo(LIBRARY_GROUP)` in 1.0.0-alpha010 — the
Kotlin compiler doesn't complain, but Android Lint will. I work around
it by hosting the View-based player inside an `AndroidView`. When the
Compose wrapper graduates, that's a four-line shrink.

## Writing your first document

The DSL lives in `androidx.compose.remote.creation.compose.layout.*`.
It looks almost exactly like Compose's `Modifier` / `Box` / `Column` /
`Text`, except every node is prefixed `Remote`:

```kotlin
@Composable
@RemoteComposable
fun RewardsBadgeRemoteDoc(
    tier: String,
    points: Int,
    accent: Color,
) {
    RemoteBox(
        modifier = RemoteModifier
            .fillMaxSize()
            .background(Color(0xFF1F1A17)),
        contentAlignment = RemoteAlignment.Center,
    ) {
        RemoteBox(
            modifier = RemoteModifier.size(180.rdp).background(accent),
            contentAlignment = RemoteAlignment.Center,
        ) {
            RemoteColumn(
                modifier = RemoteModifier.padding(16.rdp),
                verticalArrangement = RemoteArrangement.Center,
                horizontalAlignment = RemoteAlignment.CenterHorizontally,
            ) {
                RemoteText(
                    text = tier.uppercase().rs,
                    color = RemoteColor(Color.Black),
                    fontWeight = FontWeight.Bold,
                )
                RemoteText(text = "$points pts".rs, color = RemoteColor(Color.Black))
            }
        }
    }
}
```

A few things stand out:

- The `@RemoteComposable` annotation. The Compose compiler plugin uses
  it to distinguish "this composable emits RemoteCompose nodes" from
  "this composable emits UI nodes." Mixing the two in one function is
  an applier mismatch error.
- Funny extension properties: `100.rdp` is a `RemoteDp`, `45f.rf` is a
  `RemoteFloat`, `"hi".rs` is a `RemoteString`. They're interop-friendly
  wrappers that let your values be encoded into the document.
- `RemoteModifier`, not `Modifier`. They look similar; they aren't the
  same. The compiler plugin will scream at you if you slip up.

The DSL is intentionally small — there's no `LazyColumn`, no
`AndroidView`, no animation graph. What you can express on a remote
surface is a subset of what you can express in regular Compose, because
the player on the other end (a watch, a kiosk, a cluster) has to be
able to understand it.

## Capturing the document

The simplest entry point is
[`rememberRemoteDocument`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/remote-creation-compose/src/main/java/androidx/compose/remote/creation/compose/capture/RemoteComposeCapture.kt)
— a Composable that runs your `@RemoteComposable` content in an
off-screen Recomposer, encodes the tree into a byte buffer, parses it
back into a `CoreDocument`, and hands you a `MutableState<CoreDocument?>`.
The state starts `null` while the capture is in flight (it runs on a
coroutine), then flips to a populated document.

```kotlin
val docState = rememberRemoteDocument(content = {
    RewardsBadgeRemoteDoc(tier = tier, points = points, accent = accent)
})
val coreDocument by docState
```

Behind the scenes, that helper is doing roughly:

1. Spin up a `Recomposer` against an internal virtual display.
2. Walk the `@RemoteComposable` tree once.
3. Encode the tree to a byte array
   (`creationState.document.encodeToByteArray()`).
4. Parse the byte array back into a `CoreDocument`.
5. Emit the result on the returned `MutableState`.

The bytes are the interesting part. *That* is what you'd ship to a
watch, an Auto cluster, a remote display — anything with a Compose
Remote player.

If you want to see the raw capture, walk through
[`CaptureRemoteDocument.kt`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/remote-creation-compose/src/main/java/androidx/compose/remote/creation/compose/capture/CaptureRemoteDocument.kt)
— it's the function `rememberRemoteDocument` calls under the hood.

## Playing it back

For the playback side, the cleanest path that survives lint:

```kotlin
@SuppressLint("RestrictedApi")
@OptIn(ExperimentalRemoteCreationComposeApi::class)
@Composable
fun RewardsBadge(/* … */) {
    val docState = rememberRemoteDocument(content = { RewardsBadgeRemoteDoc(...) })
    val coreDocument by docState

    if (coreDocument == null) {
        Box(modifier = Modifier.size(sizeDp.dp))
        return
    }

    val remoteDocument = RemoteDocument(coreDocument!!)
    AndroidView(
        modifier = Modifier.size(sizeDp.dp),
        factory = { RemoteComposePlayer(it) },
        update = { player -> player.setDocument(remoteDocument) },
    )
}
```

[`RemoteComposePlayer`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/remote-player-view/src/main/java/androidx/compose/remote/player/view/RemoteComposePlayer.java)
is the View-based renderer. It accepts a `RemoteDocument`, which is
`remote-player-core`'s wrapper around the byte buffer + `CoreDocument`.
The `update` lambda re-attaches the document any time the parameters
change, which is what lets the badge animate when your points climb a
tier.

When `remote-player-compose` graduates the body of this composable
collapses to:

```kotlin
RemoteDocumentPlayer(
    document = coreDocument!!,
    documentWidth = 200,
    documentHeight = 200,
    modifier = Modifier.size(sizeDp.dp),
)
```

…but that day isn't today.

## The applier-mismatch warning that lies to you

You'll probably see this:

```
Calling a UI Composable composable function where a RemoteCompose Composable composable was expected
```

…on a perfectly ordinary `Box(...)` or `AndroidView(...)` call. The
compiler plugin's applier inference gets confused when it sees a
`@RemoteComposable` reference inside a lambda — even one that's
*passed* to `rememberRemoteDocument` rather than directly invoked —
and starts treating the surrounding scope as remote-typed.

The pragmatic fix is to ignore it (or `@Suppress` it, if you're feeling
tidy). The bytecode is fine; the runtime behaviour is fine; only the
linter is confused. It's the kind of false positive that ships with
alpha software, and I expect it'll be smarter by GA.

## What I'd actually use this for

Honestly, my use case for this is the watch face / Auto cluster path described above: design once, render anywhere a player exists. But after the 2026 show, it's clear this is also about the "intelligence system" shift. 

Think about server-driven UI where the server (or Gemini) emits a Compose Remote byte buffer that any client can render, no client-side schema upgrades required. Whether the alpha will graduate to GA fast enough to bet a product on that is a different question, but the prospect of Gemini ordering my tacos and then rendering a "Taco Progress" badge on my circular Mini screen is too good to ignore.

For now, it's a fun showcase to wire up and a great way to feel like you've shipped a tiny Compose universe inside an `AndroidView`.

## Links worth bookmarking

- [The Android Show: Developers' Cut 2026](https://android-developers.googleblog.com/2026/05/the-android-show-developers-cut-2026.html) — the source of my recent existential dread.
- [Latest Android Updates](https://developer.android.com/latest-updates) — where the official stuff lives.
- [Jaewoong Eum — *RemoteCompose: another paradigm for server-driven UI in Jetpack Compose*](https://proandroiddev.com/remotecompose-another-paradigm-for-server-driven-ui-in-jetpack-compose-92186619ba8f) (ProAndroidDev, Nov 2025) — the framing the "A different paradigm" section above leans on, with deeper dives into the ~93 operations and the JSON / WebView comparisons.
- [Source tree](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/) — start here for any deep dive.
- [`CaptureRemoteDocument.kt`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/remote-creation-compose/src/main/java/androidx/compose/remote/creation/compose/capture/CaptureRemoteDocument.kt) — the canonical "capture a single document" entry point.
- [`RotateSample.kt`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/remote-creation-compose/samples/src/main/java/androidx/compose/remote/creation/compose/samples/RotateSample.kt) — the smallest possible RemoteCompose tree.
- [`RemoteDocumentPlayer.kt`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/remote-player-compose/src/main/java/androidx/compose/remote/player/compose/RemoteDocumentPlayer.kt) — the Compose wrapper (currently library-internal).
- [`RemoteComposePlayer.java`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/remote-player-view/src/main/java/androidx/compose/remote/player/view/RemoteComposePlayer.java) — the View-based player you can host inside an `AndroidView` today.
- [`AGENTS.md`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:compose/remote/AGENTS.md) — the AndroidX team's own short-form description.

If you want a working end-to-end example, peek at
[`platform/remote/`](../../app/src/main/java/com/umain/io2026/platform/remote/)
in this repo. Two files:
[`RewardsBadgeRemoteDoc.kt`](../../app/src/main/java/com/umain/io2026/platform/remote/RewardsBadgeRemoteDoc.kt)
(the document) and
[`RewardsBadge.kt`](../../app/src/main/java/com/umain/io2026/platform/remote/RewardsBadge.kt)
(the host). About 100 lines of code total. That's the whole thing.

Catch you in alpha011.
