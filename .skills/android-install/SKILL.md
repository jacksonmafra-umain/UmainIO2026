---
name: android-install
description: Sideload the debug APK onto a connected Android device or running emulator. Trigger when the user says "install the app", "deploy it to my phone", "push the build to the emulator", or "run the app on the device".
---

# Install the debug APK

1. From the repo root, confirm at least one device is connected:

   ```bash
   adb devices
   ```

   The output must show at least one line ending in `device` (not
   `unauthorized` or `offline`). If nothing shows up:
   - Walk the user through enabling USB debugging under Developer
     Options on a physical device, or
   - Start the bundled AVD with `~/Library/Android/sdk/emulator/emulator -avd UmainIO2026_API37`
     (the AVD name `./setup.sh --avd` creates).

2. Install via Gradle (re-builds first if anything changed):

   ```bash
   ./gradlew :app:installDebug
   ```

3. Once Gradle reports success, launch the activity:

   ```bash
   adb shell am start -n com.umain.io2026/.MainActivity
   ```

4. If the user wants a logcat stream right after launch, suggest the
   `android-logcat`-style command:

   ```bash
   adb logcat -v color --pid="$(adb shell pidof com.umain.io2026)"
   ```

5. Never run `pm clear com.umain.io2026` or any destructive command
   without explicit confirmation — it wipes the saved Credential
   Manager record, the rewards balance and the active order stage.
