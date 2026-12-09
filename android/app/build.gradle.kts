plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.owasp.dependencycheck)
}

android {
    namespace = "com.ferdyhape.nearly"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ferdyhape.nearly"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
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
    nvd.apiKey = System.getenv("NVD_API_KEY")
    failBuildOnCVSS = 7.0f
    formats = listOf("HTML")
    analyzers.apply {
        // This is a Kotlin/JVM Android app; disable ecosystem analyzers for
        // languages the project does not use, so they cannot slow the scan
        // or match on unrelated files.
        assemblyEnabled = false
        msbuildEnabled = false
        nuspecEnabled = false
        nugetconfEnabled = false
        nodePackage.enabled = false
        nodeAudit.enabled = false
        retirejs.enabled = false
        golangDepEnabled = false
        golangModEnabled = false
        rubygemsEnabled = false
        bundleAuditEnabled = false
        cocoapodsEnabled = false
        carthageEnabled = false
        swiftEnabled = false
        swiftPackageResolvedEnabled = false
        opensslEnabled = false
        cmakeEnabled = false
        autoconfEnabled = false
        composerEnabled = false
        cpanEnabled = false
        // Requires its own account/token; skipped rather than adding a new
        // outside account for Phase 0.
        ossIndex.enabled = false
    }
}

dependencies {
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
