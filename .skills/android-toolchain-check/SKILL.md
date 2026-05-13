---
name: android-toolchain-check
description: Verify the Android toolchain on this host without installing anything. Trigger when the user asks "is my Android setup ready?", "check the toolchain", "what's missing for Android dev?", or before any first build on a fresh machine.
---

# Android toolchain check

Run the project's setup script in check-only mode. Do **not** install
SDK components or build the APK — this skill is read-only.

1. Confirm you are at the repo root (where `setup.sh` lives).
2. Run:

   ```bash
   ./setup.sh --check
   ```

3. The script reports ✓ / ! / ✗ for:
   - `java` on `PATH`
   - The Android SDK root (`$ANDROID_HOME`, `$ANDROID_SDK_ROOT`, or the
     OS default at `~/Library/Android/sdk` / `~/Android/Sdk`)
   - `sdkmanager` + `adb` binaries
   - Each required SDK component
     (`platform-tools`, `cmdline-tools;latest`,
     `platforms;android-37.0`)

4. Report the outcome back to the user as a short bullet list. If
   anything is missing, suggest re-running `./setup.sh` without
   `--check` to let it install — but **wait for confirmation** before
   running the install path, because `sdkmanager` accepts Android SDK
   licences on the user's behalf.

5. If `android` (the Android CLI from
   <https://developer.android.com/tools/agents/android-cli>) is also
   on `PATH`, additionally run:

   ```bash
   android info
   ```

   and surface the active SDK + skill catalog.
