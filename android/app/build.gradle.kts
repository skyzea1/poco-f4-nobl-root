plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.rootmypoco.munch"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.rootmypoco.munch"
        minSdk = 33
        targetSdk = 35
        versionCode = 13
        versionName = "0.3.0-alpha.12"
    }
    signingConfigs {
        create("release") {
            val path = System.getenv("MUNCH_KEYSTORE_PATH")
            if (!path.isNullOrBlank()) {
                storeFile = file(path)
                storePassword = System.getenv("MUNCH_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("MUNCH_KEY_ALIAS") ?: "rootmypoco"
                keyPassword = System.getenv("MUNCH_KEY_PASSWORD")
                    ?: System.getenv("MUNCH_KEYSTORE_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            val path = System.getenv("MUNCH_KEYSTORE_PATH")
            signingConfig = if (!path.isNullOrBlank()) signingConfigs.getByName("release") else null
            isMinifyEnabled = false
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
