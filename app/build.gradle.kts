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

    // Each store gets a build with its own ad network and purchases, and no other: what's in src/<store>/ and the
    // dependencies under <store>Implementation. The same code and look everywhere else.
    flavorDimensions += "store"
    productFlavors {
        // Google Play
        create("play") { dimension = "store" }
        // AppGallery, for phones without Google's services
        create("appgallery") { dimension = "store" }
        // The APK on GitHub releases and the website: no ads, and nothing to buy
        create("github") { dimension = "store" }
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
        // BuildConfig.DEBUG: debug builds play pretend ads, to try every place one shows without a network
        buildConfig = true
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
        unitTests.all { it.systemProperty("storeShots", shots.get()) }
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
