# Resources exercised by the showcase

This document is a 1:1 mapping from each platform feature / Jetpack
library cited in the brief to the source file that uses it.

## Android 17 (API 37) behaviours

| Feature | Reference | Source touchpoint |
|---|---|---|
| Resizability on large screens (mandatory) | brief | `AndroidManifest.xml` — no `resizeableActivity="false"`, no `screenOrientation` lock; the main scaffold flips to a navigation rail on medium / expanded widths via `NavigationSuiteScaffold` |
| Safer Dynamic Code Loading (read-only native libs) | brief | `proguard-rules.pro` — no `System.load()` call; if added later, files must be read-only |
| Certificate Transparency enforced by default | brief | implicit — no `cleartextTrafficPermitted` shortcut, no custom `NetworkSecurityConfig` |
| `ACCESS_LOCAL_NETWORK` permission | brief | `AndroidManifest.xml` |
| Background audio hardening | brief | n/a — the app does no background playback |
| Predictive back gesture | brief | `application android:enableOnBackInvokedCallback="true"` in manifest |

> The project compiles against `compileSdk = release(37) { minorApiLevel = 0 }`
> (the `platforms;android-37.0` SDK image). Bump `appCompileSdkMinor` to
> `1` in `gradle/libs.versions.toml` once a `platforms;android-37.1` image
> ships in the SDK manager.

## AGP / Gradle / Kotlin

| Tool | Version | Source |
|---|---|---|
| Android Gradle Plugin | `9.3.0-alpha04` | `gradle/libs.versions.toml` |
| Gradle wrapper | `9.5.0` | `gradle/wrapper/gradle-wrapper.properties` |
| Kotlin | `2.3.21` | `gradle/libs.versions.toml` |
| JVM target | `21` | `gradle/libs.versions.toml` (`jvmTarget`) |

## Jetpack libraries

| Library | Version | Source touchpoint |
|---|---|---|
| `androidx.compose:compose-bom` | `2026.05.00` | `app/build.gradle.kts` |
| `androidx.compose.material3:material3` | (BOM-managed) | `ui/main/MainScaffold.kt`, `ui/common/*` |
| `androidx.compose.material:material` | (BOM-managed) | declared for adopter parity |
| `androidx.compose.material:material-icons-extended` | (BOM-managed) | `ui/profile/ProfileDrawer.kt` |
| `androidx.compose.material3.adaptive:adaptive` + `adaptive-layout` | `1.3.0-beta01` | `ui/main/MainScaffold.kt` — `currentWindowAdaptiveInfo()` + `NavigationSuiteScaffold` |
| `androidx.compose.material3:material3-adaptive-navigation-suite` | (BOM-managed) | `ui/main/MainScaffold.kt` — `NavigationSuiteScaffold` on medium / expanded windows |
| `androidx.biometric:biometric` + `:biometric-compose` | `1.4.0-alpha07` | `auth/BiometricGate.kt` — `canAuthenticate` + `rememberBiometricSignInLauncher` (wraps `androidx.biometric.compose.rememberAuthenticationLauncher` from biometric-compose); consumed by `ui/auth/LoginScreen.kt` |
| `androidx.credentials:credentials` + `:credentials-play-services-auth` | `1.6.0` | `auth/CredentialAuthClient.kt` |
| `androidx.drawerlayout:drawerlayout` | `1.2.0` | spiritual basis of `ModalNavigationDrawer` usage in `MainScaffold.kt` |
| `androidx.dynamicanimation:dynamicanimation-ktx` | `1.1.0` | basis of the spring animations on the tab bar (`ui/common/BottomTabBar.kt`) and rewards progress bar (`ui/rewards/RewardsScreen.kt`) |
| `androidx.coordinatorlayout:coordinatorlayout` | `1.3.0` | `ui/common/CoordinatorBanner.kt` — `AndroidView`-hosted `CoordinatorLayout` + a custom `LiftOnDragBehavior` so the View-system Behavior contract is exercised end-to-end without pulling in `com.google.android.material` |
| `androidx.concurrent:concurrent-futures-ktx` | `1.3.0` | `platform/MobileCodeFuture.kt` — `CallbackToFutureAdapter.getFuture { ... }` bridges `UserRepository.currentUser` into a `ListenableFuture<String>` for callers outside the coroutine world (WorkManager, the Car App template host, a RemoteViewsService factory) |
| `androidx.collection:collection-ktx` | `1.6.0` | `data/FakeMenuRepository.kt` — `MutableScatterMap` builds two read-only `ScatterMap` indexes (`itemsByCategory`, `itemById`) so the menu grid and the new `findById` lookup are O(1) instead of linear scans |
| `androidx.car.app:app` | `1.7.0` | `platform/MobileCodeCarService.kt` — `CarAppService` + `MessageTemplate`-rendering `MobileCodeCarScreen`; manifest declares the Auto/Automotive uses-feature flags + the `androidx.car.app.minCarApiLevel` meta-data |
| `com.google.guava:guava` | `33.4.0-android` | classpath dep so `androidx.concurrent` can resolve the `com.google.common.util.concurrent.ListenableFuture` interface it compiles against |
| `androidx.compose.remote:remote-creation-compose` + `remote-player-view` + `remote-core` + `remote-player-core` | `1.0.0-alpha010` | `platform/remote/RewardsBadgeRemoteDoc.kt` (creation DSL) + `platform/remote/RewardsBadge.kt` (AndroidView host of `RemoteComposePlayer`) — rewards tier badge authored as a portable Compose Remote document and played back on-device |
| `androidx.core:core-ktx` | `1.18.0` | `MainActivity.kt`, `ui/common/TitleBar.kt` (`statusBars`) |
| `androidx.core:core-splashscreen` | `1.2.0` | `MainActivity.kt` + `res/values/themes.xml` |
| `androidx.core:core-google-shortcuts` | `1.2.0-alpha01` | `platform/MobileCodeShortcut.kt` — publishes the Mobile Code dynamic shortcut via `ShortcutManagerCompat.pushDynamicShortcut` |
| `androidx.core:core-performance` | `1.0.0` | `platform/PerformanceProbe.kt` — reads `DefaultDevicePerformance.mediaPerformanceClass` at startup |
| `androidx.core:core-role` | `1.1.0` | `platform/RoleSnapshot.kt` — wraps `RoleManager` checks behind `RoleManagerCompat` constants |
| `androidx.core:core-remoteviews` | `1.1.0` | Glance widget renders into `RemoteViews` under the hood — this is the matching Jetpack runtime |
| `androidx.glance:glance-appwidget` + `glance-material3` | `1.2.0-rc01` | `widget/RewardsWidget.kt` + `widget/RewardsWidgetReceiver.kt` — rewards widget with `actionStartActivity` + `actionRunCallback`, tier-driven colour shift and a `LinearProgressIndicator` showing tier progress. `widget/OrderTrackingWidget.kt` + `widget/OrderTrackingWidgetReceiver.kt` — order-tracking widget that reads `OrderTrackingRepository.currentStage`, renders the matching pictogram via `Image` + `ImageProvider`, and draws a `LinearProgressIndicator` filled to the stage's `progressPercent` |
| `androidx.glance:glance-preview` + `glance-appwidget-preview` | `1.2.0-rc01` (debug-only) | three `androidx.glance.preview.Preview` blocks in `widget/RewardsWidget.kt` (partial / gold-tier / guest) plus three more in `widget/OrderTrackingWidget.kt` (empty / cooking / delivered) |
| `androidx.window:window` + `window-core` | `1.5.0-rc01` | `platform/FoldingPosture.kt` — `WindowInfoTracker`-backed Flat / Book / Tabletop sum type gated on `FoldingFeature.isSeparating`. Wired up for any future consumer; the menu catalog no longer branches on posture so it renders a consistent scrolling layout on every device |
| `com.airbnb.android:lottie` + `:lottie-compose` | `6.7.1` | `ui/home/HomeScreen.kt::OrderTrackerTile` plays `res/raw/track.lottie` live; `widget/LottieFrameRenderer.kt` renders the same composition to a Bitmap for `widget/OrderTrackingWidget.kt`. Airbnb's player handles the `.lottie` (dotLottie) container natively since 6.0 |
| `androidx.appfunctions:appfunctions` + `:appfunctions-service` + `:appfunctions-compiler` | `1.0.0-alpha09` | `platform/appfunctions/BaseUmainAppFunctionService.kt` — abstract service annotated with `@AppFunctionEntryPoint`; the KSP compiler generates `UmainAppFunctionService` + `umain_app_functions.xml` schema. Manifest declares the generated service behind `android.permission.BIND_APP_FUNCTION_SERVICE`. See [docs/APPFUNCTIONS.md](APPFUNCTIONS.md) for the full pipeline + adb cheat sheet |
| `androidx.constraintlayout:constraintlayout-compose` | `1.1.1` | `ui/profile/ProfileDrawer.kt::ProfileHeader` — packed vertical chain + barrier-style anchors so the avatar centres against a variable-line text column |
| `androidx.security:security-state` | `1.1.0-beta01` | `platform/SecurityStateLogger.kt` — surfaces the device's Security Patch Level on launch |
| `androidx.navigation:navigation-compose` | `2.9.8` | `navigation/AppNavGraph.kt` |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | `2.10.0` | `MainActivity.kt` |
| `androidx.lifecycle:lifecycle-runtime-compose` | `2.10.0` | `collectAsStateWithLifecycle` in every screen view-model binding |
| `androidx.activity:activity-compose` | `1.13.0` | `LocalActivity` in `LoginScreen.kt` / `RegisterScreen.kt` |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.11.0` | `AuthViewModel.viewModelScope` |

## Compose Stability Analyzer

| Where | Version | Source |
|---|---|---|
| Gradle plugin `com.github.skydoves.compose.stability.analyzer` | `0.7.4` | root `build.gradle.kts`, `app/build.gradle.kts` |
| Runtime annotations (`@TraceRecomposition`, `@IgnoreStabilityReport`) | `0.7.4` | every stateful screen entry point (`HomeScreen`, `MenuScreen`, `RewardsScreen`, `MobileCodeScreen`, `LoginScreen`, `RegisterScreen`, `MainScaffold`, `ProfileDrawerContent`) |
| Baseline output | n/a | `app/stability/` (created by `:app:stabilityDump`) |

CI / IDE tasks:

- `./gradlew :app:debugStabilityDump` — write the current stability snapshot to `app/stability/`.
- `./gradlew :app:debugStabilityCheck` — fail the build if a parameter regresses from stable / immutable to unstable.

`stabilityValidation { failOnStabilityChange.set(true) }` in `app/build.gradle.kts` is what wires the check into the regular build pipeline.

## Composable showcase map

| Composable | What it demos | `@Preview` |
|---|---|---|
| `UmainBottomTabBar` | Spring-animated selection (Compose ↔ `dynamicanimation`) + navigation-bar inset handling | 2 |
| `UmainTitleBar` | Edge-to-edge status bar inset handling via `WindowInsets.statusBars` | 1 |
| `PrimaryButton` / `SecondaryButton` | Brand button tokens | 3 |
| `UmainEmptyState` | Hero + headline + dual CTAs | 2 |
| `ProfileDrawerContent` | `ModalNavigationDrawer` ↔ `androidx.drawerlayout` parity | 2 |
| `HomeScreenContent` | For-You feed cards | 2 |
| `MenuScreenContent` | FTU empty state ↔ catalog grid swap (the exact frame in Figma) | 2 |
| `CategoryChips` / `MenuItemGrid` | Catalog substructure | 2 |
| `RewardsScreenContent` | Spring-driven tier progress + redemption groupings | 2 |
| `MobileCodeScreenContent` | Looping `rememberInfiniteTransition` highlight | 1 |
| `LoginScreenContent` | Credential Manager → Biometric chain (preview drives idle / error / loading) | 3 |
| `RegisterScreenContent` | `CreatePasswordRequest` round-trip (preview drives idle / error) | 2 |

Every "Content" composable is the **stateless** sibling that previews target.
The matching `XxxScreen` composable is the **stateful** entry point —
annotated with `@TraceRecomposition` — that wires up `UserRepository` /
`AuthViewModel`.

## Platform-level integrations

| Concern | Source |
|---|---|
| Dynamic shortcut surfaced to Google Search | `platform/MobileCodeShortcut.kt` |
| Device performance class probe | `platform/PerformanceProbe.kt` |
| Default-role inspection helper | `platform/RoleSnapshot.kt` |
| Security Patch Level logging | `platform/SecurityStateLogger.kt` |
| Glance rewards widget with `actionStartActivity` + `actionRunCallback` + tier progress bar | `widget/RewardsWidget.kt`, `widget/RewardsWidgetReceiver.kt`, `res/xml/rewards_widget_info.xml`, manifest receiver |
| Glance order-tracking widget mirroring the Live Update stage | `widget/OrderTrackingWidget.kt`, `widget/OrderTrackingWidgetReceiver.kt`, `res/xml/order_tracking_widget_info.xml`, manifest receiver. Driven by `data/OrderTrackingRepository.kt` (`StateFlow<OrderStage?>` persisted to `order_tracking.xml`); the in-app tile on `HomeScreen` calls `OrderTrackingWidget().updateAll(context)` after every stage change |
| App Functions / Android-MCP entry point — three typed `@AppFunction` handlers (getRewardsBalance / getOrderTrackingStatus / advanceOrderStage) the system AI assistant can invoke on the user's behalf. KSP-generated dispatcher + schema XML, locked-down service in the manifest | `platform/appfunctions/BaseUmainAppFunctionService.kt`, generated `UmainAppFunctionService`, generated `assets/umain_app_functions.xml`, manifest service. Walkthrough + `adb shell cmd appfunctions` cheat sheet: [`docs/APPFUNCTIONS.md`](APPFUNCTIONS.md) |
| Lottie (`.lottie` / dotLottie) on both order surfaces — `lottie-compose:6.7.1` plays it live inside `HomeScreen.OrderTrackerTile`; the same composition is rendered to a still `Bitmap` by `widget/LottieFrameRenderer.kt` and painted on `OrderTrackingWidget` through `androidx.glance.ImageProvider`, since `RemoteViews` cannot host custom Lottie views | `res/raw/track.lottie`, `widget/LottieFrameRenderer.kt`, `ui/home/HomeScreen.kt`, `widget/OrderTrackingWidget.kt` |
| Notification channel + time-sensitive push + ProgressStyle (Android 17 MetricStyle) + Live Update (`postOrderTrackingLiveUpdate` with the OrderStage chain) | `platform/UmainNotifications.kt`, `POST_NOTIFICATIONS` in `AndroidManifest.xml`, wired from `RewardsScreen` (MetricStyle) and `HomeScreen` (Live Update) |
| Compose-side runtime-permission gate for `POST_NOTIFICATIONS` (request on first tap, run-immediately on pre-Tiramisu) | `platform/NotificationPermission.kt` (`rememberNotificationPermissionRequest`), consumed by `RewardsScreen` and `HomeScreen` |
| Compose Remote document + player — author with the creation DSL (`RemoteBox`, `RemoteColumn`, `RemoteText`), capture to bytes via `rememberRemoteDocument`, play back through the View-side `RemoteComposePlayer` hosted by an `AndroidView` | `platform/remote/RewardsBadgeRemoteDoc.kt`, `platform/remote/RewardsBadge.kt`, wired into the Rewards tab header in `ui/rewards/RewardsScreen.kt`. Catalog: `androidx.compose.remote:remote-creation-compose`, `:remote-player-view`, `:remote-core`, `:remote-player-core` at `1.0.0-alpha010` |
| Quick Settings tile that deep-links to Mobile Code | `platform/MobileCodeTileService.kt`, manifest service entry |
| Sharesheet helper (text + stable URL) | `platform/ShareCenter.kt`, share button wired into `ui/mobilecode/MobileCodeScreen.kt` |
| Folding-posture sum type over `WindowInfoTracker` | `platform/FoldingPosture.kt` |
| `UmainHaptics` semantic vocabulary (tap / confirm / reject) | `ui/common/Haptics.kt`, wired into `PrimaryButton` |
| Predictive back peeling the menu catalog back to the FTU state | `ui/menu/MenuScreen.kt` (`PredictiveBackHandler` + `graphicsLayer`) |
| Animated splash → main hand-off (overshoot scale + fade) | `MainActivity.installSplashScreen().setOnExitAnimationListener { … }` |

## Libraries deliberately not pulled

| Library | Reason |
|---|---|
| `androidx.glance:glance-wear` | Needs a Wear OS target — separate sourceset / module. |
| `core-animation` | The screens already use Compose's `animate*AsState`, `rememberInfiniteTransition` and `spring()`. Pulling `core-animation` would duplicate the surface without a feature to drive it. |
| `com.google.android.material:material` | Carrying the XML Material library only to use `SwipeDismissBehavior` on the CoordinatorLayout would balloon the APK. The custom `LiftOnDragBehavior` in `CoordinatorBanner.kt` showcases the Behavior contract without it. |

Add any of them later by following the same pattern as the Glance receiver
in `widget/`.

## Speedee font note

The Figma file specifies *Speedee* and *SF Pro*. Both are proprietary and
omitted from the repo. `Typography` substitutes `FontFamily.SansSerif`
while keeping sizes and line heights identical to the source tokens. To
restore brand fidelity, drop the licensed font files into
`app/src/main/res/font/` and swap `FontFamily.SansSerif` in
`ui/theme/Type.kt`.
