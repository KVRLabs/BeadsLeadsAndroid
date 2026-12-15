import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Implements the repositories of :domain with DataStore
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.kvrae.beadsleads.data"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    lint {
        // Crashes in this lint version with Kotlin 2.1
        disable += "NullSafeMutableLiveData"
    }
}

kotlin {
    compilerOptions.jvmTarget = JvmTarget.JVM_21
}

dependencies {
    implementation(project(":domain"))
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
