plugins {
    kotlin("jvm") version "2.1.20"
    application
}

group = "com.umain.io2026.server"
version = "0.1.0"

application {
    mainClass.set("com.umain.io2026.server.ApplicationKt")
}

kotlin {
    jvmToolchain(21)
}

// `androidx.compose.remote:remote-creation-core` is a pure JVM .jar even
// though it lives in the Google Maven AndroidX namespace — it transitively
// pulls `androidx.annotation:annotation` (also multiplatform-friendly).
// No Android SDK is required to build or run this module.
val ktorVersion = "3.2.0"
val composeRemoteVersion = "1.0.0-alpha010"

dependencies {
    implementation("io.ktor:ktor-server-core:$ktorVersion")
    implementation("io.ktor:ktor-server-cio:$ktorVersion")
    implementation("io.ktor:ktor-server-call-logging:$ktorVersion")
    implementation("io.ktor:ktor-server-status-pages:$ktorVersion")

    // Compose-Remote authoring on the JVM. The `RcScope` DSL in
    // `remote-creation-core` is the pure-JVM equivalent of the
    // `@RemoteComposable` DSL — same wire format, no Android dependency.
    implementation("androidx.compose.remote:remote-creation-core:$composeRemoteVersion")
    implementation("androidx.compose.remote:remote-core:$composeRemoteVersion")

    // SLF4J + Logback — Ktor uses SLF4J under the hood.
    implementation("ch.qos.logback:logback-classic:1.5.18")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
