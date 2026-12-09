// Keeppu fork: pure flight/airport logic, no UI. Android library so that it builds with AGP's built-in Kotlin and
// needs no extra plugin in upstream's catalog. Data: scripts/data/airports.py.
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "dev.cuberg.keeppu.core"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        minSdk = 28
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    testImplementation(libs.junit)
}
