# UmainIO2026 — Android 17 showcase

A small ordering-app prototype that demonstrates the new APIs shipping in
**Android 17 (API 37)** alongside the **AGP 9.2.0** toolchain and a curated
set of Jetpack libraries.

The UI is based on a Figma file (`Browse | Ordering`) describing a
McDonald's-style ordering experience: profile drawer → title bar → four
tabs (For You · Menu · Rewards · Mobile Code) → empty / catalog views.

## Quick start

```bash
./gradlew :app:installDebug
```

Open the app — the launch lands on a Credential-Manager-backed sign-in
screen. The first run has no saved credential, so tap **Create account**
once to register a fake email + password pair through the system
provider, then return to the login screen and tap **Sign in**.

## Docs

- [`docs/FLOW.md`](docs/FLOW.md) — end-to-end user flow and how state moves
  between screens.
- [`docs/RESOURCES.md`](docs/RESOURCES.md) — exhaustive list of every Android
  17 feature and Jetpack library exercised by the project, with the
  matching source file.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — module map of the
  package tree and the responsibilities of each layer.

## Build matrix

| Tool                | Version          |
|---------------------|------------------|
| Android Gradle Plugin | `9.1.0-alpha08` |
| Gradle              | `9.4.1`          |
| Kotlin              | `2.0.21`         |
| Compose BOM         | `2024.09.00`     |
| compileSdk          | API 36 (minor 1) |
| targetSdk           | 36               |
| minSdk              | 33               |

> ### Why not AGP 9.2.0-alpha07 + Kotlin 2.3?
>
> The brief lists AGP `9.2.0-alpha07` paired with Gradle `9.4.1`, but those two
> are mutually incompatible today: AGP 9.2.0-alpha07 transitively requires
> `org.jetbrains.kotlin:kotlin-stdlib:2.3.10`, while Gradle 9.4.1 strictly
> pins its embedded Kotlin to `2.3.0`. Buildscript classpath resolution fails
> with `Could not resolve org.jetbrains.kotlin:kotlin-stdlib:{strictly 2.3.0}`
> before any module is configured.
>
> Until a Gradle release ships an embedded Kotlin `2.3.10+` (or AGP publishes
> a 9.2 alpha that aligns with `2.3.0`), the project stays on
> AGP `9.1.0-alpha08` + Kotlin `2.0.21`. Every Jetpack library targeted by the
> Android 17 brief (Credential Manager 1.6.0-alpha06, Biometric 1.4.0-alpha07,
> DynamicAnimation, DrawerLayout, etc.) is still present and exercised.
