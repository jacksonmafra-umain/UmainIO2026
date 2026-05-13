# App Functions — Android MCP for the system AI assistant

Android's [App Functions](https://developer.android.com/ai/appfunctions)
framework lets an app expose typed, schema-driven entry points that the
system AI assistant (Gemini) can discover and invoke on the user's
behalf. Conceptually it's the same idea as the Model Context Protocol
tool surface — a registry of "things the assistant can do for me" —
but baked into the Android platform rather than spoken over JSON-RPC.

The showcase wires three functions into the framework:

| Function id                  | Reads                                                     | Side effects                                                                                  |
|------------------------------|-----------------------------------------------------------|-----------------------------------------------------------------------------------------------|
| `getRewardsBalance`          | `UserRepository.currentUser.value`                        | none                                                                                          |
| `getOrderTrackingStatus`     | `OrderTrackingRepository.currentStage.value`              | none                                                                                          |
| `advanceOrderStage`          | `OrderTrackingRepository.currentStage.value`              | writes the next `OrderStage`, posts the Live Update, refreshes `OrderTrackingWidget`          |

All three live on
[`BaseUmainAppFunctionService`](../app/src/main/java/com/umain/io2026/platform/appfunctions/BaseUmainAppFunctionService.kt),
an abstract class that extends
[`androidx.appfunctions.AppFunctionService`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/appfunctions/src/main/java/androidx/appfunctions/AppFunctionService.kt).

## Build-time pipeline

```
@AppFunction methods on
BaseUmainAppFunctionService
        │
        ▼
appfunctions-compiler (KSP)
        │
        ├──► app/build/generated/ksp/.../UmainAppFunctionService.kt
        │       (the concrete service that implements executeFunction
        │        and dispatches each request id to the base's methods)
        │
        ├──► app/build/generated/ksp/.../UmainAppFunctionServiceIds.kt
        │       (constants like GET_REWARDS_BALANCE_ID — handy for
        │        invoking your own functions from instrumentation tests
        │        via AppFunctionManager)
        │
        └──► app/build/generated/ksp/.../assets/umain_app_functions.xml
                (the schema the platform reads to enumerate the app's
                 functions; ships inside the APK)
```

The manifest declares the **generated** service (matching the
`serviceName` argument of `@AppFunctionEntryPoint`) and locks it down
with `android.permission.BIND_APP_FUNCTION_SERVICE` so only the system
framework can bind:

```xml
<service
    android:name=".platform.appfunctions.UmainAppFunctionService"
    android:exported="true"
    android:permission="android.permission.BIND_APP_FUNCTION_SERVICE">
    <intent-filter>
        <action android:name="android.app.appfunctions.AppFunctionService" />
    </intent-filter>
</service>
```

## Runtime requirements

| Surface                 | Minimum API                                          |
|-------------------------|------------------------------------------------------|
| AppFunctionService      | API 36 / Android 16 (`Build.VERSION_CODES.BAKLAVA`)  |
| AppFunctionManager      | API 36 / Android 16                                  |
| `@AppFunction` compiler | any (KSP-only, no runtime cost)                      |

The showcase's `minSdk = 33` means the code compiles for older devices
but the system simply never binds the service there. The KDoc on
`BaseUmainAppFunctionService` carries the matching `@RequiresApi`
annotation to keep callers honest.

## Adding a new function

1. Declare the typed reply (or input) as an `@AppFunctionSerializable`
   `data class`:

   ```kotlin
   @AppFunctionSerializable
   data class NearestRestaurant(
       val name: String,
       val distanceKm: Double,
   )
   ```

2. Add a `suspend fun` to `BaseUmainAppFunctionService` annotated with
   `@AppFunction(isDescribedByKDoc = true)`. The KDoc is what becomes
   the human-readable description the assistant uses to pick the
   function:

   ```kotlin
   /**
    * Returns the nearest open WcDonald's restaurant.
    *
    * @return Name + distance of the closest open location.
    */
   @AppFunction(isDescribedByKDoc = true)
   suspend fun getNearestRestaurant(): NearestRestaurant { … }
   ```

3. Rebuild. The KSP processor adds the function id to
   `UmainAppFunctionServiceIds`, regenerates `umain_app_functions.xml`,
   and extends the dispatcher in `UmainAppFunctionService`. The
   manifest does not need to change.

## Testing without a real assistant

There is **no `cmd appfunctions` shell command** on Android — invoking
functions from `adb shell` directly is not supported. The platform
binds the service only when:

- the device is API 36+ (`Build.VERSION_CODES.BAKLAVA`), and
- the caller holds `android.permission.EXECUTE_APP_FUNCTIONS` (the
  system AI assistant + a small allowlist of privileged agents).

That leaves three ways to exercise the showcase's functions while
iterating:

### 1. Instrumentation tests via `appfunctions-testing`

The
[`androidx.appfunctions:appfunctions-testing`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/appfunctions-testing/)
artifact ships a fake `AppFunctionManager` that runs inside the app
process — no privileged caller, no API-36 requirement. Pull it as a
`androidTestImplementation` dependency and drive the entry points from
a regular instrumentation test:

```kotlin
val manager = FakeAppFunctionManager(context)
val response = manager.executeAppFunction(
    ExecuteAppFunctionRequest(
        targetPackageName = "com.umain.io2026",
        functionIdentifier = UmainAppFunctionServiceIds.GET_REWARDS_BALANCE_ID,
        functionParameters = AppFunctionData.EMPTY,
    ),
)
```

The generated `UmainAppFunctionServiceIds` class supplies the function
ids (one constant per `@AppFunction` method).

### 2. An "agent app" using `AppFunctionManager`

The canonical end-to-end harness from AOSP is a second app holding
`EXECUTE_APP_FUNCTIONS` that calls into the showcase via
`AppFunctionManager.getInstance(context).executeAppFunction(...)`. See
[`AppFunctionCaller.kt`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/integration-tests/agentapp/src/main/kotlin/androidx/appfunctions/integration/test/agent/AppFunctionCaller.kt)
in the AOSP integration tests for the full pattern.

### 3. The system AI assistant on a real device

On a Pixel running Android 16+ with Gemini's App Functions integration
enabled, asking the assistant something like "what is my rewards
balance?" or "advance my order" routes through `getRewardsBalance` /
`advanceOrderStage` automatically. This is the user-facing path; it
is also the slowest feedback loop while you're iterating on the
schema.

### Sanity-checking the install

What you *can* poke from the shell is whether the service is bound
correctly and whether the generated schema XML shipped:

```bash
# Confirm the manifest declares the generated service:
adb shell dumpsys package com.umain.io2026 | grep AppFunctionService

# Pull the generated schema out of the installed APK:
adb shell pm path com.umain.io2026
adb pull <one of the APK paths> /tmp/umain.apk
unzip -p /tmp/umain.apk assets/umain_app_functions.xml | xmllint --format -
```

The second snippet prints the typed schema the platform reads to
discover your functions — useful when verifying that a new
`@AppFunction` actually made it through KSP.

## Why a typed surface

The big difference between App Functions and an ad-hoc URI deep-link is
*introspection*: the assistant can read every function's schema (param
types, descriptions, return shape) before choosing one. The KDoc-derived
descriptions (`isDescribedByKDoc = true` on the annotation) carry the
same intent a Model Context Protocol tool's `description` field does in
the MCP world — they tell the model *what the function is for*, not
just *how to call it*.

That's also why every reply on this service is a typed data class
(`RewardsBalance`, `OrderTrackingStatus`) rather than a raw `String` —
the assistant gets typed access to the fields and can render them
without re-parsing prose.

## Links worth bookmarking

- [Developer docs](https://developer.android.com/ai/appfunctions) —
  starting point for the platform-side story.
- [`appfunctions` source tree](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/) —
  the actual runtime, annotations, compiler and testing fakes.
- [`@AppFunction`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/appfunctions-service/src/main/java/androidx/appfunctions/service/AppFunction.kt) —
  the annotation that turns a method into a callable function.
- [`@AppFunctionEntryPoint`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/appfunctions-service/src/main/java/androidx/appfunctions/service/AppFunctionEntryPoint.kt) —
  pairs a service name with its generated XML schema file.
- [`AppFunctionService`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/appfunctions/src/main/java/androidx/appfunctions/AppFunctionService.kt) —
  the abstract base class your `@AppFunctionEntryPoint` subclass
  extends.
- [`BaseSimpleAppFunctionService` (AOSP integration test)](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/integration-tests/multi-modules-testapp/app/src/main/kotlin/androidx/appfunctions/integration/testapp/BaseSimpleAppFunctionService.kt) —
  the canonical reference for what a real-world service looks like.

The integration end-to-end is alpha software; expect the schema XML
format and a few annotation names to move around between alpha
releases. The shape of the developer surface (annotated methods on a
service subclass) is the stable bit.
