plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

// The version lives in one file at the repo root (VERSION, "MAJOR.MINOR.PATCH"), and the Android versionCode is made
// from it alone: MAJOR * 1,000,000 + MINOR * 1,000 + PATCH. It is deliberately not the CI run number (POKEPLAN_BUILD) or
// any other hand-set number. A hand build once used 9,001 as its build number; every later release, numbered in the
// hundreds, was then refused with INSTALL_FAILED_VERSION_DOWNGRADE. Every build of one version shares its code, which
// Android accepts as an update, so a build that must install over one already on the phone needs a VERSION bump, not a
// bigger build number.
val appVersion = rootProject.file("VERSION").readText().trim()
val versionParts = appVersion.split('.')
require(versionParts.size == 3) { "VERSION must be MAJOR.MINOR.PATCH, got '$appVersion'" }
val versionNumbers = versionParts.map { part ->
    part.toIntOrNull() ?: error("VERSION must be MAJOR.MINOR.PATCH, got '$appVersion'")
}
require(versionNumbers[0] in 0..2099 && versionNumbers[1] in 0..999 && versionNumbers[2] in 0..999) {
    "VERSION $appVersion does not fit the versionCode scheme (major 0 to 2099, minor and patch 0 to 999)"
}
val appVersionCode = versionNumbers[0] * 1_000_000 + versionNumbers[1] * 1_000 + versionNumbers[2]

// LINK's optional OneDrive photo source (REP-083) identifies the app to Microsoft with the client id of an app
// registration. It is not committed here: set the `onedriveClientId` Gradle property or the ONEDRIVE_CLIENT_ID
// environment variable, and register the redirect URI pokeplan-onedrive://auth for that registration. An empty id keeps
// the source off: the app says it is not set up and never opens a sign-in page.
val oneDriveClientId: String = listOfNotNull(
    findProperty("onedriveClientId") as String?,
    System.getenv("ONEDRIVE_CLIENT_ID"),
).map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: ""

android {
    namespace = "app.pokeplan"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.pokeplan"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersion
        // Read by AndroidOneDrive; an empty value is the deliberate "not set up" build.
        buildConfigField("String", "ONEDRIVE_CLIENT_ID", "\"${oneDriveClientId.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
    }
    buildFeatures {
        buildConfig = true
    }
    // Two keys: the committed key (its password is public, like every Android debug key) and an optional private key from
    // CI secrets: POKEPLAN_KEYSTORE (path to the .jks), POKEPLAN_KEYSTORE_PASSWORD, POKEPLAN_KEY_ALIAS and POKEPLAN_KEY_PASSWORD.
    // The installed app is the release build (owner, 12 December 2026, review question 2A: a non-debuggable, minified build
    // signed with the SAME committed key, so it installs over the earlier debug builds with no reinstall and no data move).
    // A private key would need a one-time export, reinstall and restore (Android refuses an update signed with another key):
    // an owner decision, so the secret is only used when it is set.
    val releaseKeystore = System.getenv("POKEPLAN_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        create("debugKey") {
            storeFile = file("pokeplan-debug.keystore")
            storePassword = "pokeplan"
            keyAlias = "pokeplan"
            keyPassword = "pokeplan"
        }
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = System.getenv("POKEPLAN_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("POKEPLAN_KEY_ALIAS") ?: "pokeplan"
                keyPassword = System.getenv("POKEPLAN_KEY_PASSWORD") ?: System.getenv("POKEPLAN_KEYSTORE_PASSWORD")
            }
        }
    }
    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugKey")
        }
        release {
            // R8 shrinks and optimises (no renaming: proguard-rules.pro keeps names, so stack traces and the diagnostics
            // report stay readable), resources are shrunk, and src/main/baseline-prof.txt is compiled into the APK so ART
            // compiles the startup code ahead of time (profileinstaller writes it on a sideloaded install).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // The phone is arm64; x86_64 is only for emulators, which run the debug build.
            ndk { abiFilters += "arm64-v8a" }
            signingConfig = if (releaseKeystore != null) signingConfigs.getByName("release") else signingConfigs.getByName("debugKey")
        }
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
            it.systemProperty("robolectric.logging.enabled", "false")
            it.maxHeapSize = "2g"
        }
    }
}

dependencies {
    implementation(project(":composeApp"))
    implementation(project(":data"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.glance.appwidget)
    // Installs the release build's baseline profile (and the libraries' own) on a sideloaded install (REP-141).
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    // A dependency brings an old Fragment (before 1.3), whose activity-result handling the release build's lint refuses for
    // every registerForActivityResult call; PokéLife has no fragments, so pinning a current one only satisfies that check.
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    implementation("androidx.health.connect:connect-client:1.1.0")
    // GEAR Media Converter (5.22): FFmpeg 8.1 as the community-maintained FFmpegKit "min" build, LGPL-3.0, no external codecs
    // (the phone's MediaCodec only), 16 KB page aligned. arm64-v8a and x86_64 only; read from the AAR on 30 November 2026.
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-min:8.1.9")
    // GEAR Photo EXIF Editor (5.21): reads and writes the details inside JPEG, PNG and WebP photos.
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    // GEAR Composition Camera (5.24): the live view and still capture (CameraX, Apache-2.0). Only the preview and ImageCapture are used.
    val cameraX = "1.4.2"
    implementation("androidx.camera:camera-core:$cameraX")
    implementation("androidx.camera:camera-camera2:$cameraX")
    implementation("androidx.camera:camera-lifecycle:$cameraX")
    implementation("androidx.camera:camera-view:$cameraX")
    implementation("androidx.camera:camera-extensions:$cameraX")

    testImplementation(kotlin("test-junit"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation(libs.kotlinx.coroutines.test)
}
