plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "dev.spacepro.tracing"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.spacepro.tracing"
        minSdk = 35
        testInstrumentationRunner = "dev.spacepro.tracing.QuietTestRunner"
        targetSdk = 35
        versionCode = 3
        versionName = "0.1.2"

        ndk { abiFilters.add("arm64-v8a") }
        androidResources { noCompress += listOf(".bundle", ".glb", ".ktx", ".usdz") }
    }

    // Keep native arm64-v8a .so libraries uncompressed and 16 KB ELF page-aligned (Android 16 & Vibe Lab).
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

// Compile the frozen ruler's bounded ray intersection from its source in this repository.
val sharedPlaneGeometry = tasks.register<Sync>("collectPlaneGeometry") {
    from(rootProject.file("../spatial-measure/app/src/main/kotlin/dev/spacepro/measure/Geometry.kt"))
    into(layout.buildDirectory.dir("generated/source/plane-geometry"))
}

kotlin.sourceSets.named("main") {
    kotlin.srcDir(sharedPlaneGeometry)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.annotation)
    implementation("androidx.activity:activity-compose:1.10.1")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    implementation(platform(libs.spatial.bom))
    implementation(libs.spatial.core)
    implementation(libs.spatial.foundation)
    implementation(libs.spatial.ui.platform)
    implementation(libs.spatial.ui.foundation)
    implementation(libs.spatial.ui.design)
    implementation(libs.spatial.ui.sense)
    implementation(libs.spatial.ui.tracking)
}

// Required by PICO Spatial BOM so upstream Compose UI artifacts do not collide with Spatial UI.
configurations.all {
    resolutionStrategy {
        exclude("androidx.compose.ui", "ui")
        exclude("androidx.compose.ui", "ui-graphics")
        exclude("androidx.compose.ui", "ui-text")
        exclude("androidx.compose.foundation", "foundation")
    }
}
