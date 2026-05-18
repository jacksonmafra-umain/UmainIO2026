import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    // `gradle.properties` sets `android.builtInKotlin=false`, so AGP no longer
    // auto-applies the Kotlin Android plugin — we have to do it ourselves for
    // the `kotlin { compilerOptions { ... } }` extension below to resolve.
    //
    // The plugin is already on the buildscript classpath (pulled in
    // transitively by the Compose plugin), so we apply it without a version
    // qualifier — using the catalog alias here would clash with the
    // transient unknown-version entry and fail with
    // "plugin is already on the classpath with an unknown version".
    id("org.jetbrains.kotlin.android")
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.stability.analyzer)
    alias(libs.plugins.ksp)
}

// All SDK / version / JVM-target numbers live in `gradle/libs.versions.toml`
// so every module reads them from the same source of truth.
val appCompileSdk =
    libs.versions.appCompileSdk
        .get()
        .toInt()
val appCompileSdkMinor =
    libs.versions.appCompileSdkMinor
        .get()
        .toInt()
val appMinSdk =
    libs.versions.appMinSdk
        .get()
        .toInt()
val appTargetSdk =
    libs.versions.appTargetSdk
        .get()
        .toInt()
val appVersionCode =
    libs.versions.appVersionCode
        .get()
        .toInt()
val appVersionName = libs.versions.appVersionName.get()
val jvmTarget = JavaVersion.toVersion(libs.versions.jvmTarget.get())

android {
    namespace = "com.umain.io2026"

    // Android 17 baseline. `release(37) { minorApiLevel = 0 }` resolves the
    // `platforms;android-37.0` image locally; the `.1` minor extension is not
    // yet published in the SDK manager. Both numbers live in
    // `gradle/libs.versions.toml` so the bump is a one-line edit.
    compileSdk {
        version =
            release(appCompileSdk) {
                minorApiLevel = appCompileSdkMinor
            }
    }

    defaultConfig {
        applicationId = "com.umain.io2026"
        minSdk = appMinSdk
        targetSdk = appTargetSdk
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables.useSupportLibrary = true

        // Base URL for the Compose-Remote server consumed by
        // `platform.remote.DynamicProfileScreen`. The value flows in from
        // `gradle.properties` (`umain.server.baseUrl`) so the host can be
        // overridden per machine without touching source.
        val serverBaseUrl = providers.gradleProperty("umain.server.baseUrl").get()
        buildConfigField("String", "SERVER_BASE_URL", "\"$serverBaseUrl\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = jvmTarget
        targetCompatibility = jvmTarget
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(libs.versions.jvmTarget.get()))
        }
    }

    buildFeatures {
        compose = true
        // AGP 8+ disabled `BuildConfig` generation by default; flip it back on
        // so `defaultConfig.buildConfigField(...)` actually emits a class.
        buildConfig = true
    }
}

// Skydoves Compose Stability Analyzer — emit a `stability/` baseline next to
// the module so CI can fail the build when a Composable parameter regresses
// from stable / immutable to unstable. The runtime dependency carries the
// `@TraceRecomposition` and `@IgnoreStabilityReport` annotations used by the
// IDE plugin and by lint.
composeStabilityAnalyzer {
    stabilityValidation {
        enabled.set(true)
        outputDir.set(layout.projectDirectory.dir("stability"))
        includeTests.set(false)
        failOnStabilityChange.set(true)
        stabilityConfigurationFiles.add(
            rootProject.layout.projectDirectory.file("stability_config.conf"),
        )
    }
}

dependencies {
    // Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.core.google.shortcuts)
    implementation(libs.androidx.core.performance)
    implementation(libs.androidx.core.role)
    implementation(libs.androidx.core.remoteviews)
    implementation(libs.androidx.collection)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive)
    implementation(libs.androidx.compose.material3.adaptive.layout)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.constraintlayout.compose)

    // Glance — single-pane AppWidget host. Pulls in `core-remoteviews` for the
    // RemoteViews translation that AppWidget surfaces still require.
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    // Lottie — `lottie-compose` for the live in-app animation and the base
    // `lottie` artifact for rendering still frames into a Bitmap from the
    // RemoteViews-bound order-tracking widget.
    implementation(libs.lottie)
    implementation(libs.lottie.compose)

    // Jetpack WindowManager — posture / fold-state aware adjustments.
    implementation(libs.androidx.window)
    implementation(libs.androidx.window.core)

    // Car App — template host SDK used by the Android Auto / Automotive
    // OS surface declared in the manifest under .platform.MobileCodeCarService.
    implementation(libs.androidx.car.app)

    // Compose Remote — emits a portable Compose-shaped document (`creation`)
    // and renders it on any host surface (`player`). The View-based player
    // is the canonical playback surface; `player-compose` is currently
    // `@RestrictTo(LIBRARY_GROUP)`, so the showcase hosts the View through
    // an `AndroidView`. `remote-core` carries the byte-buffer protocol.
    implementation(libs.androidx.compose.remote.creation.compose)
    implementation(libs.androidx.compose.remote.player.view)
    implementation(libs.androidx.compose.remote.core)
    implementation(libs.androidx.compose.remote.player.core)

    // Ktor client — `DynamicProfileScreen` fetches the serialised Compose
    // Remote document from a Ktor server as a raw ByteArray. The OkHttp
    // engine is preferred over CIO: when an Android NetworkSecurityConfig
    // declares a `<domain-config>`, the platform requires the TrustManager
    // to implement the hostname-aware `checkServerTrusted` overload, which
    // OkHttp wraps correctly and CIO does not. The base URL is sourced
    // from `gradle.properties` and surfaced via `BuildConfig.SERVER_BASE_URL`.
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)

    // App Functions — exposes app capabilities to the system AI assistant
    // (Gemini) through a typed schema. The compiler artifact runs through
    // KSP and generates the metadata XML that ships inside the APK.
    implementation(libs.androidx.appfunctions)
    implementation(libs.androidx.appfunctions.service)
    ksp(libs.androidx.appfunctions.compiler)

    // Auth: Credential Manager + Biometrics + Security state
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.biometric.compose)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.androidx.security.state)

    // View-system + concurrency showcase libraries
    implementation(libs.androidx.drawerlayout)
    implementation(libs.androidx.dynamicanimation)
    implementation(libs.androidx.coordinatorlayout)
    implementation(libs.androidx.concurrent.futures)
    // androidx.concurrent compiles against `com.google.common.util.concurrent.ListenableFuture`
    // but doesn't bundle Guava. The matching `concurrent-futures-ktx`
    // artifact pulls Guava in transitively only when the consumer also
    // depends on it explicitly, so we add the Android-flavoured Guava
    // artifact here. ListenableFuture is its only entry point we use.
    implementation("com.google.guava:guava:33.4.0-android")

    // Compose Stability Analyzer runtime
    implementation(libs.skydoves.compose.stability.runtime)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Glance @Preview support — wires `androidx.glance.preview.Preview`
    // into Android Studio's preview pane and provides the AppWidget host
    // surface for the preview to render against. Debug-only so the
    // release APK doesn't grow.
    debugImplementation(libs.androidx.glance.preview)
    debugImplementation(libs.androidx.glance.appwidget.preview)
}
