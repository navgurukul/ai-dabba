import java.net.URI
import java.security.MessageDigest
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing reads keystore.properties (kept out of version control; CI writes it from secrets).
val keyProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "org.navgurukul.aidabba"
    compileSdk = 36

    defaultConfig {
        applicationId = "org.navgurukul.aidabba"
        minSdk = 26 // sherpa-onnx is used and tested from here on in our other apps
        targetSdk = 36
        // CI passes -PversionCode=<one more than Play has seen> (see .github/workflows/play-internal.yml).
        versionCode = (project.findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    signingConfigs {
        if (keyProps.isNotEmpty()) create("release") {
            storeFile = file(keyProps.getProperty("storeFile"))
            storePassword = keyProps.getProperty("storePassword")
            keyAlias = keyProps.getProperty("keyAlias")
            keyPassword = keyProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        debug { ndk { abiFilters += "x86_64" } }
        // The release build as the emulator in CI runs it (device-tests.yml): shrunk the same way, but signed with the
        // debug key, for the emulator's processor too, and with a public test voice from the same computer
        // (tools/ci_test_voice.sh writes src/check/assets/catalogue.json).
        create("check") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            signingConfig = signingConfigs.getByName("debug")
            ndk { abiFilters += "x86_64" }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // Robolectric runs the app's screens as plain unit tests, with no emulator (LaunchSmokeTest).
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

// sherpa-onnx 1.13.8 (Apache-2.0, k2-fsa). It must stay 1.13.x: 2.0.0 removed the espeak-ng step Piper voices need. Not
// on Maven Central, so the official release file is fetched into libs (not in git) and checked against its SHA-256.
val sherpaAar: File = file("libs/sherpa-onnx-static-link-onnxruntime-1.13.8.aar")
val fetchSherpa = tasks.register("fetchSherpaOnnx") {
    val sha = "b22c3fc1b6a45666d28892bb2f7694beeb77a8362d7ebd77c1a5431ec9435471"
    outputs.file(sherpaAar)
    doLast {
        fun sum(x: File) = MessageDigest.getInstance("SHA-256").digest(x.readBytes()).joinToString("") { b -> "%02x".format(b) }
        if (sherpaAar.exists() && sum(sherpaAar) == sha) return@doLast
        sherpaAar.parentFile.mkdirs()
        val tmp = File(sherpaAar.path + ".part")
        URI("https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.13.8/sherpa-onnx-static-link-onnxruntime-1.13.8.aar")
            .toURL().openStream().use { input -> tmp.outputStream().use { out -> input.copyTo(out) } }
        check(sum(tmp) == sha) { "sherpa-onnx AAR checksum mismatch" }
        check(tmp.renameTo(sherpaAar)) { "Could not move the sherpa-onnx AAR into libs" }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(files(sherpaAar).builtBy(fetchSherpa))
    // No ads, analytics, Firebase or Play services libraries: tools/check_release.py fails the build if one appears.
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.12.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.compose.foundation:foundation:1.11.2")
    implementation("androidx.compose.ui:ui:1.11.2")
    implementation("androidx.compose.animation:animation:1.11.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.compose.ui:ui-test-junit4:1.11.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.11.2")
}
