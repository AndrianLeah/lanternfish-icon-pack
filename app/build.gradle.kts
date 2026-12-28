plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

/** The version, `X.Y.Z`: the release workflow passes the tag's with `-Ppack.version`; local builds are 1.0.0. */
val packVersion: String = providers.gradleProperty("pack.version").getOrElse("1.0.0")

/**
 * The version code of `X.Y.Z`: `X*10000 + Y*100 + Z`, minor and patch below 100. The updater compares releases with
 * the same formula (`update/Version.kt`), so a newer tag is always a higher code.
 */
fun versionCodeOf(name: String): Int {
    val match = Regex("""(\d+)\.(\d+)\.(\d+)""").matchEntire(name)
        ?: error("pack.version must be X.Y.Z (a plain release tag without its v), not '$name'")
    val (major, minor, patch) = match.destructured.toList().map { it.toInt() }
    require(minor < 100 && patch < 100) { "pack.version '$name': minor and patch must stay below 100" }
    return major * 10_000 + minor * 100 + patch
}

/** The release key, from the release workflow's environment: a PKCS12 store whose key shares its password. */
val releaseStore: String? = providers.environmentVariable("LANTERNFISH_KEYSTORE").orNull?.takeIf { it.isNotBlank() }
val releasePassword: String? = providers.environmentVariable("LANTERNFISH_STORE_PASSWORD").orNull?.takeIf { it.isNotBlank() }

android {
    namespace = "io.github.andrianleah.lanternfish.iconpack"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "io.github.andrianleah.lanternfish.iconpack"
        minSdk = 26
        targetSdk = 37
        versionCode = versionCodeOf(packVersion)
        versionName = packVersion
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
    }
    signingConfigs {
        if (releaseStore != null && releasePassword != null) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = releasePassword
                keyAlias = "lanternfish-icon-pack"
                keyPassword = releasePassword
            }
        }
    }
    buildTypes {
        release {
            // appfilter.xml names drawables as plain strings, so resource shrinking would strip the icons.
            isMinifyEnabled = true
            isShrinkResources = false
            // Every published release is signed with the release key, or Android refuses it over the last one.
            signingConfig = if (releaseStore != null && releasePassword != null) {
                signingConfigs.getByName("release")
            } else {
                logger.warn("Lanternfish Icon Pack release signed with the debug key: not for publishing (no LANTERNFISH_KEYSTORE)")
                signingConfigs.getByName("debug")
            }
        }
    }
    // The words that make a crash report's link short: the same file the site's page unpacks it with.
    sourceSets.named("main") { assets.srcDir(rootProject.file("site/report/words")) }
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
    testImplementation(libs.coroutines.test)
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
