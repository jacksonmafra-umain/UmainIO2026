# App Functions — Android MCP for the system AI assistant

Android's [App Functions](https://developer.android.com/ai/appfunctions) framework lets an app expose typed, schema-driven entry points that the system AI assistant (Gemini) can discover and invoke on the user's behalf. This guide helps you bridge the gap between writing the code and verifying it within the "Agentic" ecosystem of Android 16 (Baklava).

## Part 1: Developer Installation & Setup

### 1. Environment Requirements
- **Android Studio:** Ladybug (2024.2.1) or newer.
- **SDK:** Android 16 (API 36 / "Baklava") Preview.
- **Device:** Pixel 6+ or Android 16 Emulator with Google APIs.

### 2. Adding Dependencies
In your `app/build.gradle.kts`, ensure you have the App Functions libraries and the KSP processor (already configured in this project via version catalog):

```kotlin
plugins {
    alias(libs.plugins.ksp)
}

dependencies {
    // Core App Functions logic
    implementation(libs.androidx.appfunctions)
    implementation(libs.androidx.appfunctions.service)
    
    // KSP Compiler for generating the schema and service shims
    ksp(libs.androidx.appfunctions.compiler)
    
    // Testing library for bypassing the Assistant during dev
    androidTestImplementation(libs.androidx.appfunctions.testing)
}
```

## Part 2: Coding a New Function

To help developers understand the "Typed Surface," follow this 3-step workflow for the `com.umain.io2026` package:

### Step 1: Define the Data Contract
Every function must return a typed object.
```kotlin
@AppFunctionSerializable
data class RewardsBalance(
    val signedIn: Boolean,
    val displayName: String?,
    val loyaltyPoints: Int
)
```

### Step 2: Implement the Function
Add the logic to `BaseUmainAppFunctionService`. **Crucial:** Use KDoc to explain what the function does so the AI knows when to call it.

```kotlin
/**
 * Returns the signed-in user's current loyalty-point balance and
 * their display name.
 */
@AppFunction(isDescribedByKDoc = true)
suspend fun getRewardsBalance(): RewardsBalance {
    val user = userRepository.getCurrentUser()
    return RewardsBalance(
        signedIn = true,
        displayName = user.name,
        loyaltyPoints = user.points
    )
}
```

### Step 3: Rebuild
Rebuild the project to trigger KSP. It will:
1. Generate `UmainAppFunctionServiceIds.GET_REWARDS_BALANCE_ID`.
2. Update the `umain_app_functions.xml` schema in your build assets.
3. Extend the dispatcher in the generated `UmainAppFunctionService`.

## Part 3: Testing Without the Assistant (Fast Loop)

Waiting for Gemini to "understand" your query is too slow for debugging
logic. Skip the assistant entirely and exercise the typed `@AppFunction`
methods straight from an instrumentation test.

### Why this isn't a unit test

The runtime base class — `androidx.appfunctions.AppFunctionService` —
extends `android.app.appfunctions.AppFunctionService`, a platform class
that only exists on **API 36 (BAKLAVA)** and above. That rules out a
plain JVM unit test: the service can't be instantiated without the
Android 17 framework. The test below therefore lives in
`app/src/androidTest/` and is gated with `@SdkSuppress(minSdkVersion = BAKLAVA)`.

### Why we don't use `AppFunctionTestRule`

The `appfunctions-testing` library (`1.0.0-alpha09`) exposes one public
fake — `androidx.appfunctions.testing.AppFunctionTestRule`. Two
constraints keep it out of this project:

1. It's Robolectric-bound (`org.robolectric.shadows.ShadowSystemProperties`).
2. The `appfunctions-compiler`'s `AppFunctionInventoryProcessor`
   **intentionally skips** `@AppFunctionEntryPoint`-annotated services
   when building the aggregated inventory the rule reads — entry-point
   services dispatch via the system Service binding flow, not via the
   aggregator. The rule sees an empty registry and reports our functions
   as "not found".

The real test below side-steps both by extending
`BaseUmainAppFunctionService` directly, attaching a context via the
`Service.attachBaseContext(Context)` reflection hook, and calling the
typed `@AppFunction` methods Gemini ultimately reaches once the system
has dispatched.

### The "Test Harness" Pattern

See [`app/src/androidTest/java/com/umain/io2026/platform/appfunctions/UmainAppFunctionsTest.kt`](../app/src/androidTest/java/com/umain/io2026/platform/appfunctions/UmainAppFunctionsTest.kt)
for the full file. The shape:

```kotlin
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = Build.VERSION_CODES.BAKLAVA)
class UmainAppFunctionsTest {

    private val targetContext =
        InstrumentationRegistry.getInstrumentation().targetContext

    private class TestableUmainAppFunctions : BaseUmainAppFunctionService() {
        override suspend fun executeFunction(
            request: ExecuteAppFunctionRequest,
        ): ExecuteAppFunctionResponse =
            error("call @AppFunction methods directly in tests")

        fun attachContext(context: Context) {
            val method = ContextWrapper::class.java
                .getDeclaredMethod("attachBaseContext", Context::class.java)
            method.isAccessible = true
            method.invoke(this, context)
        }
    }

    @Test
    fun getRewardsBalance_signedIn_mirrorsUserRepository() = runBlocking {
        UserRepository.signIn(id = "test.user@umain.io", displayName = "Test User")
        val functions = TestableUmainAppFunctions().apply { attachContext(targetContext) }

        val balance = functions.getRewardsBalance()

        assertEquals(true, balance.signedIn)
        assertEquals("Test User", balance.displayName)
    }
}
```

The same file also ships two KSP regression smoke tests — one reflects
on the generated `UmainAppFunctionService` class to confirm the
dispatcher landed, the other opens
`assets/umain_app_functions.xml` and checks every function id is
present.

Run it on a connected Android 17 device or emulator:

```bash
./gradlew :app:connectedDebugAndroidTest --tests \
  "com.umain.io2026.platform.appfunctions.UmainAppFunctionsTest"
```

## Part 4: Validating the "Agentic" Schema

If the test passes but the Assistant fails to trigger, the schema might be missing or incorrectly generated.

### 1. Verify Build Artifacts
After a build, check if KSP generated the XML schema:
`app/build/generated/ksp/debug/assets/umain_app_functions.xml`

### 2. Sanity Check via ADB
Ensure the system has registered your service and required permissions:

```bash
# Verify service and BIND_APP_FUNCTION_SERVICE permission
adb shell dumpsys package com.umain.io2026 | grep -A 5 "AppFunctionService"

# Confirm the schema exists inside the installed APK
adb shell pm path com.umain.io2026
# (Pull and unzip the APK to verify assets/umain_app_functions.xml exists)
```

## Part 5: Testing with Gemini (The "Vibe Check")

Once logic and schema are verified:
1. **Deploy:** Install the app on an Android 16 device.
2. **Clear Cache:** `adb shell pm clear com.google.android.googlequicksearchbox` (Forces Gemini to re-index functions).
3. **Prompt:** Use the language in your KDoc: *"Hey Google, what is my rewards balance in WcDonald's?"*

**Troubleshooting Tip:** If the Assistant says "I can't do that," check Logcat for `AppFunctionManager` logs. If you see a `SecurityException`, verify your `AndroidManifest.xml` includes the `BIND_APP_FUNCTION_SERVICE` permission on your service declaration.

## Links worth bookmarking

- [Developer docs](https://developer.android.com/ai/appfunctions) — Platform story.
- [`appfunctions` source tree](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/) — Runtime and fakes.
- [`@AppFunction`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/appfunctions-service/src/main/java/androidx/appfunctions/service/AppFunction.kt) — The annotation.
- [`BaseSimpleAppFunctionService` (AOSP reference)](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/integration-tests/multi-modules-testapp/app/src/main/kotlin/androidx/appfunctions/integration/testapp/BaseSimpleAppFunctionService.kt) — Canonical reference.
