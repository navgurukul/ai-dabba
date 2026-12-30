import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// A second app, signed with another key, that uses AI Dabba the way any app on a phone would: only through
// Android's own speech interfaces. The tests in androidTest are the proof for "any app can use it".
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "org.navgurukul.aidabba.client"
    compileSdk = 36
    defaultConfig {
        applicationId = "org.navgurukul.aidabba.client"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    // CI makes a throwaway key for this app (device-tests.yml); without it the debug key is used and the test that the
    // two apps have different keys fails.
    val other = file("other.jks")
    if (other.exists()) signingConfigs.getByName("debug") {
        storeFile = other
        storePassword = "android"
        keyAlias = "other"
        keyPassword = "android"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

dependencies {
    androidTestImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}
