# UmainIO2026 — presenter's walkthrough

A live-demo guide. Read it cold and you can drive the room with the
laptop in one hand and the phone (or Automotive emulator) in the
other. Roughly 25 minutes if you let questions interrupt, 15 if you
push through.

Two columns mentally throughout:
- **Show** — the literal taps / clicks on the device + IDE.
- **Say** — the talking points the surface motivates.

You don't have to read the Say bits verbatim; they're prompts to keep
the narrative moving and to know which file to open if someone asks
"where does that live in the code?".

## 0. Opener (1–2 min)

**Show:** the repo open in the IDE on the README; the device on the
launcher with the UmainIO2026 icon and both widgets pinned (rewards +
order tracking).

**Say:**

> I stayed up too late catching The Android Show: Developers' Cut
> 2026 — link's in the README — and ended up with a list of new
> things I wanted to actually build against. UmainIO2026 is that
> list, shipped as a small WcDonald's-style ordering app.
>
> Every surface the show called out — App Functions, Compose Remote,
> Glance, biometric-compose, Material 3 Adaptive, Car App, the new
> Android CLI and Agent Skills — is wired up here. The README has a
> direct "show announcement → source file" table; we'll walk five of
> them today.

Open `README.md` to the "What the show announced — and what this repo
demonstrates" table and let the team see the map. Don't read it
aloud — it's there as a reference for the rest of the session.

## 1. Auth flow — Credential Manager + biometric-compose (3 min)

**Show:**
1. Tap the **Umain** launcher icon.
2. Splash plays: red WcDonald's background, W icon overshoots and
   fades.
3. App lands on the **Login** empty state (W logo on red, Sign in /
   Create account).
4. Tap **Sign in**. The system credential picker appears (or, on
   first run, the "Cannot find an eligible account" path — see
   note below).
5. Walk back, tap **Create account**, type any email + 8-char
   password, tap **Create account**.
6. Now back on the home tab.

**Say:**

> The sign-in path uses **Credential Manager** (the
> `androidx.credentials` Jetpack lib) plus **biometric-compose** for
> the second factor. Two specific surfaces from the show:
>
> First, biometric-compose's `rememberAuthenticationLauncher` — the
> new launcher-shaped API that replaces the old imperative
> `BiometricPrompt.authenticate`. It needs a Composable scope, so
> the biometric step lives in `LoginScreen` rather than in the
> ViewModel. Source: `auth/BiometricGate.kt`.
>
> Second, the showcase opens with `MainActivity.installSplashScreen()`
> plus a three-`ObjectAnimator` overshoot exit — that's just the
> Android 12+ splash API, but it's a nice cold-start moment.

**If the credential save fails** (Automotive emulator, no Google
account — you'll see "Cannot find an eligible account"):

> Credential Manager couldn't find a provider to host the password —
> common on emulators without a Google account configured. The
> `CredentialAuthClient.register` path catches the
> `CreateCredentialException`, logs a warning and signs the user in
> for the session anyway. You can see the warning by running
> `adb logcat -v color --pid="$(adb shell pidof com.umain.io2026)"`.

Open `CredentialAuthClient.kt` so the team sees the soft-failure
branch; close it again.

## 2. For You + the live order tracker (5 min)

This is the heaviest section — App Functions, Live Update
notifications, Glance widgets, Lottie, MetricStyle progress all show
up here.

**Show:**
1. On the **For You** tab, scroll down to the **"Track your last
   order"** tile.
2. Tap **Start tracking**. The Lottie animation freezes at 10%; the
   system asks for `POST_NOTIFICATIONS`; grant it.
3. Pull down the notification shade — there's a "Cooking" / "Bagging"
   style progress notification.
4. Long-press home to peek at the **Umain order tracking** widget
   (or pull it back into view). It shows the same stage with the
   same progress arc.
5. Tap **Advance to next stage** a few times. After each tap, three
   things move together: the in-app tile, the notification, and the
   widget.

**Say:**

> Three surfaces, one source of truth. The
> `OrderTrackingRepository` is a `StateFlow<OrderStage?>` persisted
> to SharedPreferences. The in-app tile observes it, the notification
> mirrors it, the widget observes it.
>
> The notification uses the new Android 17 **`Notification.ProgressStyle`**
> ("MetricStyle") template — that's where the progress arc comes
> from. On pre-API-37 devices we fall back to `BigTextStyle` +
> `setProgress`. Source: `platform/UmainNotifications.kt`.
>
> The widget is a **Glance** AppWidget. There's a long-form
> write-up in `docs/blog/glance-widgets-in-practice.md` if anyone
> wants to read it later, but the headline is: Glance writes a
> Compose tree into RemoteViews, and RemoteViews refuses custom
> views — so the Lottie animation you see on the widget is actually
> a *still frame* rendered offline at the stage's
> `progressPercent` via `LottieFrameRenderer`. Each tap re-renders
> the bitmap; the host fades between snapshots.

Open `widget/OrderTrackingWidget.kt` and scroll past the
`provideGlance` block. The two-second tour:

> `provideContent { val stage by repo.currentStage.collectAsState() … }`
> — observing the flow *inside* `provideContent` is the canonical
> Glance pattern, and the gotcha that ate two hours of my life. The
> blog post explains why.

**Say (App Functions setup, no live demo — just framing):**

> Same `OrderTrackingRepository` is wired into **App Functions** —
> Android's typed entry point for the system AI assistant. Three
> methods on `BaseUmainAppFunctionService`: `getRewardsBalance`,
> `getOrderTrackingStatus`, `advanceOrderStage`. The KSP compiler
> generates the dispatcher service and a schema XML that ships
> inside the APK; Gemini reads that schema to know what the app can
> do.
>
> If we were on a Pixel running Android 16+ with the App Functions
> integration enabled, you could literally ask Gemini *"advance my
> order"* and the assistant would call `advanceOrderStage` for you
> — all three surfaces would update without anyone touching the
> app.

Open `platform/appfunctions/BaseUmainAppFunctionService.kt` to
show the `@AppFunction` methods, then `docs/APPFUNCTIONS.md` for
the full pipeline diagram. Close both.

## 3. Menu — Material 3 Adaptive + Predictive Back (2 min)

**Show:**
1. Tap the **Menu** tab. FTU empty state appears (W logo + "Start
   your order").
2. Tap **Start order**. Catalog appears with category chips +
   2-column menu grid.
3. From the screen edge, start a back-swipe but **don't release**.
   The catalog scales down, slides right, and fades — the
   predictive-back peel.
4. Release. Catalog comes back to the FTU state.

**Say:**

> The peel is `PredictiveBackHandler` from `androidx.activity`. The
> flow gives us a `BackEventCompat.progress` value 0..1 which we
> plug straight into a `graphicsLayer` block. Compose handles the
> rest.

(Optional — only if there's time and the audience cares about
foldables) rotate the device to landscape:

> Two things happen in landscape. The title bar collapses to a slim
> ~56dp variant when `LocalConfiguration.screenHeightDp < 500dp` —
> source in `ui/common/TitleBar.kt::titleBarMetrics`. And every
> screen renders the title bar *inside* its own `verticalScroll`,
> so pulling up rolls the yellow header off the top and frees the
> viewport. The README has a "Landscape behaviour" section if you
> want the longer story.

## 4. Rewards — Compose Remote tier badge (3 min)

**Show:**
1. Tap **Rewards**. The header has a **golden rounded tile with the
   user's tier and points** — that's the Compose Remote badge.
2. Scroll the rewards list. Show that the page scrolls in landscape
   too (the title bar comes with it).
3. Tap **Notify me when I level up**. A second notification appears
   in the shade — this one uses the same MetricStyle template
   showing tier progress.

**Say:**

> The tier badge is rendered with **Compose Remote** — that's the
> headline new framework from the show. You author a Compose-like
> tree with `RemoteBox` / `RemoteColumn` / `RemoteText` /
> `RemoteModifier`, capture it to a byte buffer, and play it back
> through a `RemoteComposePlayer` View hosted in an `AndroidView`.
>
> The point is: that exact byte buffer would render unchanged on a
> Wear watch face, an Android Auto cluster, or any other surface
> that ships a Compose Remote player. We don't reimplement the
> badge for each surface; we just ship the bytes.

Open `platform/remote/RewardsBadgeRemoteDoc.kt` — about 30 lines of
DSL. Then `platform/remote/RewardsBadge.kt`:

> About 30 more lines for the host. The full write-up is in
> `docs/blog/compose-remote-quickstart.md`, which leans on Jaewoong
> Eum's ProAndroidDev article — that piece is the best framing of
> *why* this is a different paradigm for server-driven UI. He
> describes it as intercepting drawing operations at the Canvas
> level — about 93 low-level ops on the wire — rather than
> serialising a high-level component tree.

## 5. Mobile Code — Quick Settings, share, Car App (2 min)

**Show:**
1. Tap **Mobile Code**. A QR code appears with the user's id below.
2. Tap **Share my code**. The system sharesheet appears; dismiss.
3. Pull down the Quick Settings tray (twice). Add the **Mobile
   Code** tile via *Edit tiles*. Tap it — the app re-opens directly
   to this tab.

**Say:**

> Two small surfaces stitched together. The Quick Settings tile is
> a `TileService` — that's `platform/MobileCodeTileService.kt`. The
> share button calls `ShareCenter.shareMobileCode` which fires a
> standard `ACTION_SEND` intent.

(Optional — only if you're running on an Automotive emulator)
switch to the Auto session:

> The Mobile Code surface also ships to **Android Auto** via the
> Car App template host. There's a `MobileCodeCarService` extending
> `CarAppService` that renders a `MessageTemplate` reading from the
> same `UserRepository` the in-app screen uses. The manifest's
> `uses-feature` flags for `automotive` and `templates_host` are
> both `required="false"` so phone-only installs work the same.

## 6. Developer surface — Android CLI + Agent Skills (3 min)

This is the part that's *not* on the device — switch to the
terminal.

**Show:**
1. Run `./setup.sh --check`. Watch the ✓ marks scroll past.
2. Run `ls .skills/`. Show the five `<skill>/SKILL.md` folders.
3. Cat `.skills/android-build/SKILL.md`. Show the frontmatter +
   procedure.

**Say:**

> The Android Show also pitched a new agent CLI — the `android`
> binary from developer.android.com/tools/agents — plus an
> open-standard skill format every modern coding agent reads.
> `setup.sh` wires both: `./setup.sh --check` is the read-only
> toolchain audit; `--android-cli` runs `android init` and prints
> the local skill catalog; `--avd` creates the Android 16
> google_apis emulator; `--install-apk` sideloads onto the
> connected device.
>
> The `.skills/` folder is the project's skill catalog in the open
> standard from agentskills.io. Same files work in Android CLI,
> Gemini CLI, Claude Code, Copilot, Cursor — write once, work
> everywhere. We ship five out-of-the-box: build, install,
> toolchain-check, App Functions schema dump, widget refresh.

Open `docs/AGENT_SKILLS.md` if anyone wants to see the per-skill
walkthroughs and the "Skills × App Functions × Android CLI" diagram.

## 7. Wrap-up (2 min)

**Show:** the README open to the Docs section.

**Say:**

> The README has the full feature index, plus links to the docs:
>
> - `docs/SETUP.md` — toolchain matrix + adb recipe sheet.
> - `docs/AGENT_SKILLS.md` — how to drive the project through skills.
> - `docs/APPFUNCTIONS.md` — App Functions pipeline + testing.
> - `docs/FLOW.md` — end-to-end user flow.
> - `docs/RESOURCES.md` — feature → source-file index.
> - `docs/ARCHITECTURE.md` — package map.
> - `docs/INTERACTIONS.md` — every showcase behaviour in one place.
> - `docs/blog/` — long-form write-ups on Glance and Compose
>   Remote.
>
> Repo: <https://github.com/jacksonmafra-umain/UmainIO2026>
>
> The two surfaces I'm most sold on for our own product are
> **Compose Remote** (cross-surface UI without reimplementation)
> and **App Functions** (typed entry points for the system AI
> assistant). Happy to walk through either in more depth.

Pause for questions.

## Talking-point cheat sheet

If the demo goes long, drop in this order:

1. **Always keep**: auth flow (1), order tracker (2), Compose Remote
   badge (4), developer surface (6).
2. **Drop first**: Menu predictive back (3) — fun but not load-bearing.
3. **Drop second**: Mobile Code Quick Settings / Car App (5) —
   interesting but tangential.

If the room is heavy on Android Auto / Wear folks, swap section 3
out for the Car App + Wear Compose Remote story in section 4.

## Recovery cheat sheet

When something goes wrong on stage:

- **App won't launch / FATAL on cold start**: the
  `SecurityStateLogger` used to crash on Automotive secondary users
  — fixed, but if you see a `SecurityException` in logcat that's
  what to look for. Reinstall.
- **Credential Manager error "Cannot find an eligible account"**:
  expected on emulators without a Google account. The register
  flow logs a warning and signs in anyway. Walk on.
- **Widget shows old data**: trigger the `android-widget-refresh`
  skill, or just
  `adb shell am broadcast -a android.appwidget.action.APPWIDGET_UPDATE`.
- **Predictive back doesn't peel**: gesture navigation has to be
  enabled in system settings (it is by default on Android 13+).
- **Notification doesn't appear**: `POST_NOTIFICATIONS` was denied
  on the first prompt. Re-grant via
  `adb shell pm grant com.umain.io2026 android.permission.POST_NOTIFICATIONS`.

Good luck.
