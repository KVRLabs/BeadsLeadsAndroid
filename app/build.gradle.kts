import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

// The release key stays out of git. Without this file the release build still works, unsigned.
val keystore = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use(::load) }
}

android {
    namespace = "com.kvrae.beadsleads"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kvrae.beadsleads"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "2.1.0"
    }

    signingConfigs {
        if (keystore != null) create("release") {
            storeFile = file(keystore.getProperty("storeFile"))
            storePassword = keystore.getProperty("storePassword")
            keyAlias = keystore.getProperty("keyAlias")
            keyPassword = keystore.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
    }
    // The language can be changed in Settings, so every install needs all of them
    bundle {
        language.enableSplit = false
    }
    // The UI tests run on the JVM with Robolectric, and look words up in the real resources
    testOptions {
        unitTests.isIncludeAndroidResources = true
        // -PstoreShots renders the store screenshots' screens into store/screenshots/raw: see store/screenshots/README.md
        val shots = providers.gradleProperty("storeShots").map { rootProject.file("store/screenshots/raw").path }.orElse("")
        // -PstoreVideo renders the promotional video's clips into store/video/raw: see store/video/README.md
        val video = providers.gradleProperty("storeVideo").map { rootProject.file("store/video/raw").path }.orElse("")
        unitTests.all {
            it.systemProperty("storeShots", shots.get())
            it.systemProperty("storeVideo", video.get())
        }
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
    lint {
        // These checks crash in this lint version with Kotlin 2.1
        disable += setOf("NullSafeMutableLiveData", "RememberInComposition", "FrequentlyChangingValue", "AutoboxingStateCreation")
    }
}

kotlin {
    compilerOptions.jvmTarget = JvmTarget.JVM_21
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":data"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.icons)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
