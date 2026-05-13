# UmainIO2026 — Android 17 showcase

A small ordering-app prototype that demonstrates the new APIs shipping in
**Android 17 (API 37)** alongside the **AGP 9.3.0-alpha04** toolchain and a
curated set of Jetpack libraries.

The UI is based on a Figma file (`Browse | Ordering`) describing a
**WcDonald's** ordering experience (the parody brand from Turning Red
& friends — the McDonald's M flipped into a W): profile drawer → title
bar → four tabs (For You · Menu · Rewards · Mobile Code) → empty /
catalog views.

## Quick start

```bash
./setup.sh --install-apk
```

`setup.sh` is a small wrapper that verifies the Android toolchain on
the host, installs any missing SDK components via `sdkmanager`, builds
the debug APK and (with `--install-apk`) sideloads it onto the
connected device or running emulator. Pass `--avd` to also create the
`UmainIO2026_API37` Android Virtual Device, or `--check` to just
inspect the toolchain without installing anything. The full
walkthrough — toolchain matrix, what the script does, and a curated
`adb` recipe sheet for every showcase feature — lives in
[`docs/SETUP.md`](docs/SETUP.md).

If your toolchain is already set up, the plain Gradle invocation still
works:

```bash
./gradlew :app:installDebug
```

Open the app — the launch lands on a Credential-Manager-backed sign-in
screen. The first run has no saved credential, so tap **Create account**
once to register a fake email + password pair through the system
provider, then return to the login screen and tap **Sign in**.

## Docs

- [`docs/SETUP.md`](docs/SETUP.md) — bring-up guide: toolchain matrix,
  `./setup.sh` reference, the Android CLI + Agent Skills install
  story, and a per-feature `adb` recipe sheet.
- [`docs/AGENT_SKILLS.md`](docs/AGENT_SKILLS.md) — usage companion to
  SETUP.md: how to actually drive the project through skills (each
  shipped skill walked through with a real prompt), how to author
  your own, and how Skills × App Functions × the Android CLI fit
  together.
- [`.skills/`](.skills/) — project-scoped Agent Skills (open-standard
  format) the Android CLI / Gemini CLI / Claude Code / Copilot all
  recognise.
- [`docs/FLOW.md`](docs/FLOW.md) — end-to-end user flow and how state moves
  between screens.
- [`docs/RESOURCES.md`](docs/RESOURCES.md) — exhaustive list of every Android
  17 feature and Jetpack library exercised by the project, with the
  matching source file.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — module map of the
  package tree and the responsibilities of each layer.
- [`docs/INTERACTIONS.md`](docs/INTERACTIONS.md) — Glance widget,
  Predictive Back, Quick Settings, notifications (runtime-permission
  gate, MetricStyle, Live Updates), share, haptics, splash transition,
  folding posture, CoordinatorLayout, ConstraintLayout, Compose Remote
  rewards badge, Car App — how each works and where to reach them.
- [`docs/APPFUNCTIONS.md`](docs/APPFUNCTIONS.md) — App Functions
  (Android's typed surface for the system AI assistant / Gemini): how
  `@AppFunction` methods on a service subclass are picked up by the
  KSP compiler, what the generated `UmainAppFunctionService` does,
  and the `adb shell cmd appfunctions` cheat sheet for invoking the
  three functions the showcase ships.
- [`docs/blog/`](docs/blog) — long-form Medium-style write-ups from
  the road:
  [shipping Glance widgets in practice](docs/blog/glance-widgets-in-practice.md)
  and
  [a Compose Remote quickstart](docs/blog/compose-remote-quickstart.md).

## Build matrix

| Tool                  | Version           |
|-----------------------|-------------------|
| Android Gradle Plugin | `9.3.0-alpha04`   |
| Gradle                | `9.5.0`           |
| Kotlin                | `2.3.21`          |
| Compose BOM           | `2026.05.00`      |
| compileSdk            | API 37 (minor 0)  |
| targetSdk             | 37                |
| minSdk                | 33                |
| JVM target            | 21                |

## Showcase libraries

| Library                                          | Version          |
|--------------------------------------------------|------------------|
| `androidx.credentials:credentials`               | `1.6.0`          |
| `androidx.credentials:credentials-play-services-auth` | `1.6.0`     |
| `androidx.biometric:biometric` + `:biometric-compose` | `1.4.0-alpha07` |
| `androidx.drawerlayout:drawerlayout`             | `1.2.0`          |
| `androidx.dynamicanimation:dynamicanimation-ktx` | `1.1.0`          |
| `androidx.coordinatorlayout:coordinatorlayout`   | `1.3.0`          |
| `androidx.concurrent:concurrent-futures-ktx`     | `1.3.0`          |
| `androidx.collection:collection-ktx`             | `1.6.0`          |
| `androidx.core:core-ktx`                         | `1.18.0`         |
| `androidx.core:core-splashscreen`                | `1.2.0`          |
| `androidx.core:core-google-shortcuts`            | `1.2.0-alpha01`  |
| `androidx.core:core-performance`                 | `1.0.0`          |
| `androidx.core:core-role`                        | `1.1.0`          |
| `androidx.core:core-remoteviews`                 | `1.1.0`          |
| `androidx.glance:glance-appwidget` + `glance-material3` | `1.2.0-rc01` |
| `androidx.security:security-state`               | `1.1.0-beta01`   |
| `androidx.window:window` + `window-core`         | `1.5.0-rc01`     |
| `androidx.car.app:app`                           | `1.7.0`          |
| `androidx.constraintlayout:constraintlayout-compose` | `1.1.1`      |
| `androidx.compose.remote:remote-creation-compose` + `remote-player-view` + `remote-core` + `remote-player-core` | `1.0.0-alpha010` |
| `androidx.compose.material3.adaptive:adaptive` + `adaptive-layout` | `1.3.0-beta01` |
| `androidx.compose.material3:material3-adaptive-navigation-suite` | (BOM-managed) |
| `androidx.navigation:navigation-compose`         | `2.9.8`          |
| `androidx.lifecycle:lifecycle-runtime-compose`   | `2.10.0`         |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | `2.10.0`         |
| `androidx.activity:activity-compose`             | `1.13.0`         |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.11.0`       |
| `com.github.skydoves:compose-stability-runtime`  | `0.7.4`          |
| `com.airbnb.android:lottie` + `:lottie-compose`  | `6.7.1`          |
| `androidx.appfunctions:appfunctions` + `:appfunctions-service` + `:appfunctions-compiler` | `1.0.0-alpha09` |
| `com.google.devtools.ksp` (Gradle plugin)        | `2.3.7`          |

## Compose stability analyzer

The Skydoves [`compose-stability-analyzer`](https://github.com/skydoves/compose-stability-analyzer)
Gradle plugin is wired up against every screen. Every stateful composable
(`HomeScreen`, `MenuScreen`, `RewardsScreen`, `MobileCodeScreen`,
`LoginScreen`, `RegisterScreen`, `MainScaffold`, `ProfileDrawerContent`) is
annotated with `@TraceRecomposition`, and `failOnStabilityChange.set(true)`
in `app/build.gradle.kts` makes a regression in a parameter's stability
class fail the build.

Useful tasks:

```bash
./gradlew :app:debugStabilityDump   # write the baseline snapshot
./gradlew :app:debugStabilityCheck  # validate against it
```

## Landscape behaviour

Every signed-in screen renders the title bar **inside** its own
`verticalScroll` (or `LazyColumn`) so the yellow header is part of the
scrolling content — pulling up in landscape rolls it off the top and frees
the viewport for the actual content. The title bar itself collapses to a
compact ~56dp variant when `LocalConfiguration.current.screenHeightDp` is
below 500dp.
