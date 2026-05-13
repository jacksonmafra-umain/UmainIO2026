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

## CLI cheat sheet

The platform ships an `appfunctions` shell command on API 36+ that
mirrors the `AppFunctionManager` API. Useful while iterating:

```bash
# List every function declared by this app:
adb shell cmd appfunctions list com.umain.io2026

# Invoke a function by id (no args), and print the typed reply:
adb shell cmd appfunctions execute \
    com.umain.io2026 getRewardsBalance

# Push the order tracker forward one stage; the Live Update
# notification + the order-tracking widget both refresh automatically:
adb shell cmd appfunctions execute \
    com.umain.io2026 advanceOrderStage
```

For a function that takes parameters, pass them as JSON after the
function id:

```bash
adb shell cmd appfunctions execute \
    com.umain.io2026 createNote \
    '{"title":"Friday lunch","content":"WcMuffins for everyone"}'
```

If the `cmd appfunctions` surface is not available on the connected
device (anything below API 36), the same calls also flow through the
`AppFunctionManager` API from a privileged test harness — see the
[`appfunctions-testing`](https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:appfunctions/appfunctions-testing/)
artifact for the fake manager used in instrumentation tests.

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
