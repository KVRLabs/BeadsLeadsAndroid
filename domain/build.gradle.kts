// The rules, the CPU, the models and what the app needs from storage. No Android code here, so it can move to
// Kotlin Multiplatform as it is. It depends on no other module.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
