---
name: android-appfunctions-schema
description: Pull and pretty-print the App Functions schema XML the platform reads from the installed APK. Trigger when the user asks "what App Functions does this app expose?", "show the AppFunction schema", "dump umain_app_functions.xml", or wants to verify that a newly-added @AppFunction landed in the build artefacts.
---

# Dump the App Functions schema

1. Resolve the APK paths the package manager has on file:

   ```bash
   adb shell pm path com.umain.io2026
   ```

   This prints one or more `package:/data/.../app/.../base.apk` lines.
   Grab any of them (the base APK is enough for the schema).

2. Pull the APK to a scratch location and extract the schema asset:

   ```bash
   adb pull "$(adb shell pm path com.umain.io2026 | head -1 | cut -d: -f2 | tr -d '\r')" /tmp/umain.apk
   unzip -p /tmp/umain.apk assets/umain_app_functions.xml | xmllint --format -
   ```

3. The XML lists every `@AppFunction`-annotated method that the
   `appfunctions-compiler` KSP processor enrolled into the dispatcher
   — `getRewardsBalance`, `getOrderTrackingStatus`,
   `advanceOrderStage` at minimum. Each function carries its KDoc as
   the description (because the annotations set
   `isDescribedByKDoc = true`).

4. If the schema looks stale, suggest rebuilding (`android-build`
   skill) — the schema is regenerated on every Gradle build.

5. If `assets/umain_app_functions.xml` is **absent** from the APK,
   that means KSP didn't run. Common cause: the `id("com.google.devtools.ksp")`
   plugin isn't applied, or the `ksp(libs.androidx.appfunctions.compiler)`
   dependency line is missing from `app/build.gradle.kts`.

Do not modify the APK in place — this skill is read-only.
