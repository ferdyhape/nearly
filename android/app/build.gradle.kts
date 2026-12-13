import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.owasp.dependencycheck)
    alias(libs.plugins.google.services)
}

// The backend isn't deployed yet (Phase 0's VPS/Cloudflare setup is
// deferred); point this at your own machine for local testing. Set
// nearly.baseUrl in local.properties (gitignored, never the repo) to your
// development machine's LAN IP for a real phone, e.g.
// nearly.baseUrl=http://192.168.1.23:8085/. Defaults to the Android
// emulator's alias for its host machine.
val localProperties =
    Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) load(FileInputStream(file))
    }
val nearlyBaseUrl: String = localProperties.getProperty("nearly.baseUrl") ?: "http://10.0.2.2:8085/"

// Release (built .apk) points at the production backend. Set nearly.releaseBaseUrl in
// local.properties or the NEARLY_RELEASE_BASE_URL env var; it must be https. Debug builds
// keep using nearly.baseUrl above.
val nearlyReleaseBaseUrl: String =
    localProperties.getProperty("nearly.releaseBaseUrl")
        ?: System.getenv("NEARLY_RELEASE_BASE_URL")
        ?: ""

gradle.taskGraph.whenReady {
    val buildsRelease = allTasks.any { it.project == project && it.name.contains("Release") }
    if (buildsRelease && !nearlyReleaseBaseUrl.startsWith("https://")) {
        throw GradleException(
            "Set nearly.releaseBaseUrl (local.properties) or NEARLY_RELEASE_BASE_URL to an https:// URL for release builds.",
        )
    }
}

// MapTiler API key: set nearly.mapKey in local.properties (gitignored). Empty means the map shows a setup hint.
val nearlyMapKey: String = localProperties.getProperty("nearly.mapKey") ?: ""

// Web OAuth client ID (public, not a secret). Empty hides the Google button.
val nearlyGoogleClientId: String = localProperties.getProperty("nearly.googleClientId") ?: System.getenv("NEARLY_GOOGLE_CLIENT_ID") ?: ""

android {
    namespace = "com.ferdyhape.nearly"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ferdyhape.nearly"
        minSdk = 29
        targetSdk = 37
        versionCode = 6
        versionName = "1.2.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BASE_URL", "\"$nearlyBaseUrl\"")
        buildConfigField("String", "MAP_KEY", "\"$nearlyMapKey\"")
        buildConfigField("String", "GOOGLE_CLIENT_ID", "\"$nearlyGoogleClientId\"")
    }

    signingConfigs {
        // Keystore details come from local.properties (gitignored) or env; never the repo.
        // Without them the release APK is simply left unsigned.
        val storeFile = localProperties.getProperty("nearly.signing.storeFile") ?: System.getenv("NEARLY_SIGNING_STORE_FILE")
        if (!storeFile.isNullOrBlank()) {
            create("release") {
                this.storeFile = file(storeFile)
                storePassword =
                    localProperties.getProperty("nearly.signing.storePassword") ?: System.getenv("NEARLY_SIGNING_STORE_PASSWORD")
                keyAlias = localProperties.getProperty("nearly.signing.keyAlias") ?: System.getenv("NEARLY_SIGNING_KEY_ALIAS")
                keyPassword = localProperties.getProperty("nearly.signing.keyPassword") ?: System.getenv("NEARLY_SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            buildConfigField("String", "BASE_URL", "\"$nearlyReleaseBaseUrl\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // Lets unit tests run code that logs through android.util.Log.
        unitTests.isReturnDefaultValues = true
    }
}

ktlint {
    version.set("1.7.0")
    android.set(true)
}

detekt {
    buildUponDefaultConfig = true
    parallel = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

dependencyCheck {
    // An empty string is rejected as an invalid key, so only set it when a
    // real key is present; otherwise the plugin falls back to the slower,
    // rate-limited unauthenticated NVD API on its own.
    System.getenv("NVD_API_KEY")?.takeIf { it.isNotBlank() }?.let { nvd.apiKey = it }
    failBuildOnCVSS = 7.0f
    formats = listOf("HTML")
    // Only what ships in the APK; compiler and build-tool classpaths never
    // reach the phone.
    scanConfigurations = listOf("releaseRuntimeClasspath")
    suppressionFile = rootProject.file("config/dependency-check/suppressions.xml").path
    analyzers.apply {
        // File-type analyzers for ecosystems this project does not use
        // (Node, .NET, Ruby, Go, Swift/Cocoapods, C/C++, ...) disable
        // themselves automatically when no matching files are found.
        // Requires its own Sonatype account/token; skipped rather than
        // adding a new outside account for Phase 0.
        ossIndex.enabled = false
    }
}

dependencies {
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.play.services.location)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.id)
    implementation(libs.maplibre.android)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp.logging.interceptor)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
