plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

val appVersion = System.getenv("POKEPLAN_VERSION")?.takeIf { it.isNotBlank() } ?: rootProject.file("VERSION").readText().trim()
val versionParts = appVersion.split('.')
require(versionParts.size == 3) { "VERSION must be MAJOR.MINOR.PATCH, got '$appVersion'" }
val versionNumbers = versionParts.map { part ->
    part.toIntOrNull() ?: error("VERSION must be MAJOR.MINOR.PATCH, got '$appVersion'")
}
require(versionNumbers[0] in 0..2099 && versionNumbers[1] in 0..999 && versionNumbers[2] in 0..999) {
    "VERSION $appVersion does not fit the versionCode scheme (major 0 to 2099, minor and patch 0 to 999)"
}
val appVersionCode = versionNumbers[0] * 1_000_000 + versionNumbers[1] * 1_000 + versionNumbers[2]

val namedTests = gradle.startParameter.taskRequests.flatMap { it.args }.any { it == "--tests" || it.startsWith("--tests=") }
val affectedTests = (rootProject.extra["affectedTestFilters"] as? Map<*, *>)?.get(project.path) as? List<*>
tasks.withType<Test>().configureEach {
    if (name == "testDebugUnitTest" && affectedTests != null && !namedTests) {
        affectedTests.forEach { filter.includeTestsMatching(it as String) }
    }
}

android {
    namespace = "app.pokeplan"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.pokeplan"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersion
        ndk { abiFilters += "arm64-v8a" }
        manifestPlaceholders["appLabel"] = "PokéLife"
    }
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
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (releaseKeystore != null) signingConfigs.getByName("release") else signingConfigs.getByName("debugKey")
        }
        create("trial") {
            initWith(getByName("release"))
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debugKey")
            applicationIdSuffix = ".trial"
            manifestPlaceholders["appLabel"] = "PokéLife trial"
            matchingFallbacks += "release"
        }
        create("small") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debugKey")
            applicationIdSuffix = ".small"
            manifestPlaceholders["appLabel"] = "PokéLife small"
            matchingFallbacks += "release"
        }
    }
    packaging {
        resources {
            excludes += "org/bouncycastle/pqc/**"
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
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("androidx.health.connect:connect-client:1.1.0")
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-min:8.1.9")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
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
