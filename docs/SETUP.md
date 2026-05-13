# Setup — Android CLI toolchain + day-to-day shell skills

This page covers everything you need to bring up the project on a fresh
host: the required Android SDK components, the `./setup.sh` helper that
installs them for you, and a curated `adb` recipe sheet for poking
every feature the showcase ships.

## TL;DR

```bash
./setup.sh                # check toolchain, install missing SDK bits, build APK
./setup.sh --avd          # …and create an API 37 google_apis x86_64 AVD
./setup.sh --install-apk  # …and install the APK on a connected device
./setup.sh --android-cli  # …and wire the `android` agent CLI + skill catalog
./setup.sh --check        # toolchain check only, no installs / no build
./setup.sh --help
```

The script resolves the SDK from `$ANDROID_HOME` → `$ANDROID_SDK_ROOT`
→ `~/Library/Android/sdk` (macOS) → `~/Android/Sdk` (Linux), so the
same invocation works on any of them.

## Toolchain matrix

| Tool                                  | Version            | Notes |
|---------------------------------------|--------------------|-------|
| JDK                                   | 21 or 25           | `kotlin { compilerOptions { jvmTarget = 21 } }` in `app/build.gradle.kts` |
| Android Gradle Plugin                 | `9.3.0-alpha04`    | `gradle/libs.versions.toml` |
| Gradle wrapper                        | `9.5.0`            | bundled in `gradle/wrapper/` — no host install needed |
| Kotlin                                | `2.3.21`           | applied as the `org.jetbrains.kotlin.android` plugin |
| KSP                                   | `2.3.7`            | drives the `appfunctions-compiler` annotation processor |
| Android SDK platform                  | `platforms;android-37.0` | `appCompileSdk = 37`, `appCompileSdkMinor = 0` |
| Android SDK platform-tools (adb)      | latest             | bundled with the SDK |
| Android SDK cmdline-tools             | `cmdline-tools;latest` | provides `sdkmanager`, `avdmanager` |
| Emulator + system image (optional)    | `emulator`, `system-images;android-37;google_apis;x86_64` | only needed for `./setup.sh --avd` |

AGP picks the matching `build-tools;XX.Y.Z` automatically from what
sdkmanager has installed, so there's no need to mandate a specific
build-tools version.

## What `./setup.sh` actually does

1. **Toolchain check** — verifies `java` is on `PATH`, finds the SDK
   root, looks up `sdkmanager` + `adb`.
2. **Component check** — runs `sdkmanager --list_installed` once and
   flags any missing required package (the three rows in the matrix
   above that aren't optional).
3. **Install** — `sdkmanager --licenses` then `sdkmanager <packages>`
   for whatever the check found missing. Skipped when `--check` is
   passed.
4. **(Optional) AVD** — with `--avd`, also installs `emulator` +
   `system-images;android-37;google_apis;x86_64` and creates a
   `UmainIO2026_API37` AVD via `avdmanager`. Use this when you want a
   local emulator for App Functions testing.
5. **Build** — `./gradlew :app:assembleDebug`. Skipped when `--check`
   is passed.
6. **(Optional) Install** — with `--install-apk`, `./gradlew
   :app:installDebug` against the connected device + a hint to launch
   the activity. Skipped when no device is plugged in.

## Android CLI + agent skills

Google's [Android CLI](https://developer.android.com/tools/agents/android-cli)
(the `android` binary, v0.7 onwards) is the agent-driven front-door
for Android development — it ships `android init`, `android info`,
and `android skills add / list` for managing
[Android Skills](https://developer.android.com/tools/agents/android-skills)
that follow the [Agent Skills open standard](https://agentskills.io).

### Install

Download the binary from
<https://developer.android.com/tools/agents> (device-gated; pick the
build for your OS) and put it on `PATH`. Verify:

```bash
which android
android info
```

The CLI's config lives at `~/.androidrc` (macOS / Linux) or
`%USERPROFILE%\.androidrc` (Windows).

### Wire it into this project

```bash
./setup.sh --android-cli
```

The script:
- Checks whether `android` is on `PATH`.
- Runs `android init` (idempotent — safe to re-run) so `~/.androidrc`
  is initialised.
- Prints `android info` plus the local `.skills/` catalog that ships
  with this repo.
- If `android` isn't installed yet, prints the download URL and the
  matching docs without trying to curl a binary onto your host.

### Skills layout

`.skills/` at the repo root holds project-scoped skills in the
[Agent Skills open-standard layout](https://agentskills.io/specification):
each subfolder contains a `SKILL.md` file with YAML frontmatter
(`name`, `description`) plus the procedure the agent follows when the
skill triggers. The same files are read by every skills-compatible
agent — Android CLI, Gemini CLI, Claude Code, Copilot, Codex, Cursor.

Skills shipped today (see [`.skills/README.md`](../.skills/README.md)):

- `android-toolchain-check` — wraps `./setup.sh --check`.
- `android-build` — runs `./gradlew :app:assembleDebug` with the
  project's known false-positive guidance.
- `android-install` — sideloads + launches on a device or emulator.
- `android-appfunctions-schema` — pulls
  `assets/umain_app_functions.xml` out of the installed APK and
  pretty-prints.
- `android-widget-refresh` — kicks the AppWidget host into re-binding
  the rewards + order-tracking widgets.

Author a new one by creating a folder under `.skills/` with a
`SKILL.md` containing just two front-matter fields and your
instructions; the file is picked up automatically the next time the
agent runs.

See [`AGENT_SKILLS.md`](AGENT_SKILLS.md) for the usage companion —
walkthroughs of each shipped skill with sample prompts, a
ready-to-paste authoring recipe, and the flow that ties Skills to
the App Functions surface the system assistant calls at runtime.

## Day-to-day `adb` recipes

These are the shell incantations you'll reach for while iterating on
each feature. The package id is `com.umain.io2026` everywhere.

### Launching + introspecting the app

```bash
# Launch the activity from the shell:
adb shell am start -n com.umain.io2026/.MainActivity

# Inspect every component the system thinks this app declares:
adb shell dumpsys package com.umain.io2026 | less

# Wipe SharedPreferences + caches without uninstalling:
adb shell pm clear com.umain.io2026
```

### Notifications

```bash
# Inspect everything UmainNotifications has posted:
adb shell dumpsys notification --noredact | grep -A 10 com.umain.io2026

# Force-grant POST_NOTIFICATIONS so the runtime gate succeeds without
# the system dialog (handy when scripting):
adb shell pm grant com.umain.io2026 android.permission.POST_NOTIFICATIONS
```

### Glance widgets

```bash
# List every widget host installed on the device:
adb shell dumpsys appwidget | grep -E "Widget |HostId"

# Force the host to rebind the providers — useful after replacing the
# adaptive icon or the appwidget-provider XML:
adb shell am broadcast -a android.appwidget.action.APPWIDGET_UPDATE
```

### Quick Settings tile

```bash
# Add MobileCodeTileService to the user's "Active tiles" automatically
# (avoids the manual Edit-tiles drag-and-drop step on Android 13+):
adb shell cmd statusbar add-tile com.umain.io2026/.platform.MobileCodeTileService
```

### Splash screen

```bash
# Slow the splash exit animation 10× so you can actually watch the
# overshoot scale + fade ObjectAnimators land:
adb shell settings put global animator_duration_scale 10
adb shell am start -n com.umain.io2026/.MainActivity
# (reset with `animator_duration_scale 1` when you're done)
```

### Predictive back gesture

```bash
# Visualise the predictive-back peel on the Menu catalog without
# physically swiping — replay the back gesture via adb input:
adb shell input keyevent KEYCODE_BACK
```

### Credential Manager + biometrics

```bash
# Force the biometric prompt path even if no biometric is enrolled:
adb shell settings put secure biometric_keyguard_enabled 1

# Reset the saved credential so the next sign-in lands on
# `AuthResult.NoCredentialAvailable`:
adb shell pm clear com.google.android.gms
```

### App Functions

```bash
# Confirm the manifest declares the generated service:
adb shell dumpsys package com.umain.io2026 | grep AppFunctionService

# Pull the generated schema out of the installed APK and pretty-print:
adb shell pm path com.umain.io2026
adb pull <one of those APK paths> /tmp/umain.apk
unzip -p /tmp/umain.apk assets/umain_app_functions.xml | xmllint --format -
```

(There is **no** `adb shell cmd appfunctions` — the system AI
assistant is the canonical caller. See
[`docs/APPFUNCTIONS.md`](APPFUNCTIONS.md) for the instrumentation-test
path.)

### Compose Stability + previews

```bash
# Refresh the stability baseline that
# `failOnStabilityChange.set(true)` validates against:
./gradlew :app:debugStabilityDump

# Check the current code against the saved snapshot:
./gradlew :app:debugStabilityCheck
```

### Foldable simulation

```bash
# Force a Book-posture FoldingFeature on the emulator (vertical hinge,
# isSeparating = true) and watch how the showcase responds. Drop the
# command back to FLAT when done.
adb shell cmd device_state state HALF_OPENED
adb shell cmd device_state state OPEN
```

### Performance + diagnostics

```bash
# Logcat filter for everything the showcase logs:
adb logcat -v color --pid="$(adb shell pidof com.umain.io2026)"

# Read the device performance class probe the app emits on launch:
adb logcat -d | grep PerformanceProbe

# Read the Security Patch Level that SecurityStateLogger printed:
adb logcat -d | grep SecurityStateLogger
```

## Troubleshooting

- **`./setup.sh` says `sdkmanager not found`** — install Android
  Studio → SDK Manager → SDK Tools → check "Android SDK Command-line
  Tools (latest)" → Apply. The script looks at
  `$SDK/cmdline-tools/latest/bin/sdkmanager` specifically; the
  deprecated `tools/bin/sdkmanager` path is not searched.
- **Licences error** — run `yes | $SDK/cmdline-tools/latest/bin/sdkmanager --licenses`
  manually. `./setup.sh` does this for you but the `yes` redirect can
  be flaky on some shells.
- **`adb` finds no device** — `adb devices` will list a single line
  reading "List of devices attached" when nothing is plugged in. USB
  debugging needs to be toggled on under Developer Options + the host
  fingerprint accepted on first connect.
- **AGP complains about API 37.0 vs 37.1** — `appCompileSdkMinor` in
  `libs.versions.toml` is the knob; this project pins `0` because the
  `platforms;android-37.1` image isn't published yet.
