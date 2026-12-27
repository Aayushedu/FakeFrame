import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProps = Properties().apply {
    val propFile = rootProject.file("local.properties")
    if (propFile.exists()) propFile.inputStream().use { load(it) }
}

fun secretOrEnv(key: String): String =
    (localProps.getProperty(key) ?: System.getenv(key) ?: "").trim()

val releaseStoreFile = secretOrEnv("RELEASE_STORE_FILE")
val releaseStorePassword = secretOrEnv("RELEASE_STORE_PASSWORD")
val releaseKeyAlias = secretOrEnv("RELEASE_KEY_ALIAS")
val releaseKeyPassword = secretOrEnv("RELEASE_KEY_PASSWORD")
val resolvedStoreFile = if (releaseStoreFile.isNotEmpty()) {
    File(releaseStoreFile).takeIf { it.isAbsolute } ?: rootProject.file(releaseStoreFile)
} else {
    null
}
val hasReleaseSigning = resolvedStoreFile != null &&
    resolvedStoreFile.exists() &&
    releaseStorePassword.isNotEmpty() &&
    releaseKeyAlias.isNotEmpty() &&
    releaseKeyPassword.isNotEmpty()

android {
    namespace = "com.fakeframes.game"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fakeframes.game"
        minSdk = 23
        targetSdk = 36
        versionCode = 4
        versionName = "2.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        val feedbackEndpointUrl = secretOrEnv("FEEDBACK_ENDPOINT_URL").replace("\"", "\\\"")
        val feedbackSupportEmail = secretOrEnv("FEEDBACK_SUPPORT_EMAIL")
            .ifEmpty { "aayushcwfh@gmail.com" }
            .replace("\"", "\\\"")
        buildConfigField("String", "FEEDBACK_ENDPOINT_URL", "\"$feedbackEndpointUrl\"")
        buildConfigField("String", "FEEDBACK_SUPPORT_EMAIL", "\"$feedbackSupportEmail\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = resolvedStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // Preserve ~18 MB APK footprint while removing debuggable ART overhead
            isMinifyEnabled = false
            isShrinkResources = false
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3:1.5.0-alpha17")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.profileinstaller:profileinstaller:1.4.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.google.zxing:core:3.5.3")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.11.0-beta02")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.11.0-beta02")
}
