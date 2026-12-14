plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.andrianleah.lanternfish.iconpack"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "io.github.andrianleah.lanternfish.iconpack"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
    }
    // Sideloaded only, so the release build is signed with the debug key.
    buildTypes {
        release {
            // appfilter.xml names drawables as plain strings, so resource shrinking would strip the icons.
            isMinifyEnabled = true
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // The screen's tests run under Robolectric, which needs the merged resources and manifest.
    testOptions.unitTests.isIncludeAndroidResources = true
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.tv.material)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.coroutines.android)
    // The QR code of an icon request: Nayuki's QR Code generator, MIT.
    implementation(libs.qrcodegen)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    // Tests only: ZXing reads the QR codes back (Apache-2.0), SnakeYAML reads the issue form (Apache-2.0).
    testImplementation(libs.zxing.core)
    testImplementation(libs.snakeyaml)
    // Declares the empty activity the screen tests host their content in.
    debugImplementation(libs.compose.ui.test.manifest)
}
