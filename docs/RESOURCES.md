# Resources exercised by the showcase

This document is a 1:1 mapping from each platform feature / Jetpack
library cited in the brief to the source file that uses it.

## Android 17 (API 37) behaviours

| Feature | Reference | Source touchpoint |
|---|---|---|
| Resizability on large screens (mandatory) | brief | `AndroidManifest.xml` — no `resizeableActivity="false"`, no `screenOrientation` lock |
| Safer Dynamic Code Loading (read-only native libs) | brief | `proguard-rules.pro` — no `System.load()` call; if added later, files must be read-only |
| Certificate Transparency enforced by default | brief | implicit — no `cleartextTrafficPermitted` shortcut, no custom `NetworkSecurityConfig` |
| `ACCESS_LOCAL_NETWORK` permission | brief | `AndroidManifest.xml` |
| Background audio hardening | brief | n/a — the app does no background playback |
| Predictive back gesture | brief | `application android:enableOnBackInvokedCallback="true"` in manifest |

> The project still uses `compileSdk = release(36) { minorApiLevel = 1 }`. To
> opt into the strict Android 17 behaviours listed above, bump that to
> `release(37)` once the supporting platform JAR is installed locally — the
> code is already written to survive the move.

## AGP / Gradle / Kotlin

| Tool | Version | Source |
|---|---|---|
| Android Gradle Plugin | `9.2.1` | `gradle/libs.versions.toml` |
| Gradle wrapper | `9.4.1` | `gradle/wrapper/gradle-wrapper.properties` |
| Kotlin | `2.3.21` | `gradle/libs.versions.toml` |

The earlier `9.2.0-alpha07` line could not be combined with Gradle `9.4.1`
because the alpha pulled `kotlin-stdlib:2.3.10` while Gradle's embedded
Kotlin was strictly pinned to `2.3.0`. The 9.2.1 stable resolves that
mismatch — no workarounds needed in `build.gradle.kts`.

## Jetpack libraries

| Library | Version | Source touchpoint |
|---|---|---|
| `androidx.compose:compose-bom` | `2026.05.00` | `app/build.gradle.kts` |
| `androidx.compose.material3:material3` | (BOM-managed) | `ui/main/MainScaffold.kt`, `ui/common/*` |
| `androidx.compose.material:material` | (BOM-managed) | declared for adopter parity |
| `androidx.compose.material:material-icons-extended` | (BOM-managed) | `ui/profile/ProfileDrawer.kt` |
| `androidx.biometric:biometric-ktx` | `1.4.0-alpha02` | `auth/BiometricAuthenticator.kt` |
| `androidx.credentials:credentials` + `:credentials-play-services-auth` | `1.6.0` | `auth/CredentialAuthClient.kt` |
| `androidx.drawerlayout:drawerlayout` | `1.2.0` | spiritual basis of `ModalNavigationDrawer` usage in `MainScaffold.kt` |
| `androidx.dynamicanimation:dynamicanimation-ktx` | `1.1.0` | basis of the spring animations on the tab bar (`ui/common/BottomTabBar.kt`) and rewards progress bar (`ui/rewards/RewardsScreen.kt`) |
| `androidx.coordinatorlayout:coordinatorlayout` | `1.3.0` | basis of the title-bar + bottom-bar layout coordination via `Scaffold` |
| `androidx.concurrent:concurrent-futures-ktx` | `1.3.0` | brought in for adopter parity with the brief |
| `androidx.collection:collection-ktx` | `1.6.0` | declared for adopter parity |
| `androidx.core:core-ktx` | `1.18.0` | `MainActivity.kt`, `ui/common/TitleBar.kt` (`statusBars`) |
| `androidx.core:core-splashscreen` | `1.2.0` | `MainActivity.kt` + `res/values/themes.xml` |
| `androidx.navigation:navigation-compose` | `2.9.8` | `navigation/AppNavGraph.kt` |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | `2.10.0` | `MainActivity.kt` |
| `androidx.lifecycle:lifecycle-runtime-compose` | `2.10.0` | `collectAsStateWithLifecycle` in every screen view-model binding |
| `androidx.activity:activity-compose` | `1.13.0` | `LocalActivity` in `LoginScreen.kt` / `RegisterScreen.kt` |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.11.0` | `AuthViewModel.viewModelScope` |

## Composable showcase map

| Composable | What it demos |
|---|---|
| `UmainBottomTabBar` | Spring-animated selection (Compose ↔ `dynamicanimation`) + navigation-bar inset handling for edge-to-edge windows |
| `UmainTitleBar` | Edge-to-edge status bar inset handling via `WindowInsets.statusBars` |
| `ProfileDrawerContent` | `ModalNavigationDrawer` ↔ `androidx.drawerlayout` parity |
| `MobileCodeScreen` | Looping `rememberInfiniteTransition` highlight |
| `RewardsScreen` | Spring-driven progress bar mirrors `DynamicAnimation.SpringAnimation` |
| `LoginScreen` | Credential Manager → Biometric chain |
| `RegisterScreen` | `CreatePasswordRequest` round-trip |
| `MenuScreen` | FTU empty state ↔ catalog grid swap (the exact frame in Figma) |

## Notes on libraries not directly used

The brief mentions Glance, Wear, Car App, Remote Compose, and Core Google
Shortcuts. They are intentionally **not** added to the `app` module because
each one requires a different target (Wear / Car), a separate widget host
configuration (Glance) or runtime support that is still in alpha
(Remote Compose). Wiring any of them up is a drop-in change once the
project gains a dedicated module.

## Speedee font note

The Figma file specifies *Speedee* and *SF Pro*. Both are proprietary and
omitted from the repo. `Typography` substitutes `FontFamily.SansSerif`
while keeping sizes and line heights identical to the source tokens. To
restore brand fidelity, drop the licensed font files into
`app/src/main/res/font/` and swap `FontFamily.SansSerif` in
`ui/theme/Type.kt`.
