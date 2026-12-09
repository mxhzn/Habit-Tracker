plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val ciRunNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
val computedVersionCode = (System.getenv("BUILD_VERSION_CODE")?.toIntOrNull())
    ?: (if (ciRunNumber != null) 100 + ciRunNumber else 2)
val computedVersionName = "1.2.$computedVersionCode"

android {
    namespace = "com.example.habit_tracker"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.example.habit_tracker"
        minSdk = 26
        targetSdk = 37
        versionCode = computedVersionCode
        versionName = computedVersionName
        androidResources.localeFilters += arrayOf("en")
    }

    val customKeystorePath = System.getenv("SIGNING_KEYSTORE_FILE")
    signingConfigs {
        getByName("debug") {
            if (!customKeystorePath.isNullOrBlank() && file(customKeystorePath).exists()) {
                storeFile = file(customKeystorePath)
                storePassword = System.getenv("SIGNING_KEYSTORE_PASSWORD") ?: "android"
                keyAlias = System.getenv("SIGNING_KEY_ALIAS") ?: "androiddebugkey"
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD") ?: "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    lint {
        checkReleaseBuilds = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += arrayOf("META-INF/*.version", "META-INF/**/LICENSE.txt")
        }
    }
}

dependencies {
    implementation(project(":iris-ui"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.glance)
    implementation(libs.androidx.glance.appwidget)
    testImplementation(libs.junit)
}
