---
name: android-build
description: Build the debug APK for the UmainIO2026 showcase. Trigger when the user says "build the app", "run the build", "compile the project", "assemble debug", or "make sure it still compiles".
---

# Build the debug APK

1. From the repo root, run:

   ```bash
   ./gradlew :app:assembleDebug
   ```

2. While Gradle is running, watch the log for these common patterns:

   - **KSP failures** under
     `app/src/main/java/com/umain/io2026/platform/appfunctions/`
     usually mean a reply type isn't tagged `@AppFunctionSerializable`
     or a parameter type isn't App-Function-serialisable.
   - **`Calling a UI Composable composable function where a RemoteCompose
     Composable composable was expected`** in
     `platform/remote/RewardsBadge.kt` is a known Compose Remote
     alpha-plugin false positive. Ignore it unless the build itself
     fails.
   - **`Deprecated 'org.jetbrains.kotlin.android' plugin usage`** is
     informational. Don't try to migrate unless the user asks.

3. On success the APK lands at
   `app/build/outputs/apk/debug/app-debug.apk`. On failure, summarise
   the first compile error and propose the smallest fix that addresses
   the root cause — don't bypass with `--ignore-error` flags.

4. Do **not** install the APK here. That's a separate workflow exposed
   by the `android-install` skill.
