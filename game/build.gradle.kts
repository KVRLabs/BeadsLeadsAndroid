// The rules, the solver and the CPU. No Android code here, so it can move to Kotlin Multiplatform as it is.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    testImplementation(libs.junit)
}
