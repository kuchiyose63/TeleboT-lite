plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.mastiwul.telebot"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mastiwul.telebot"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.2.1"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    val ksFile = listOfNotNull(
        System.getenv("KEYSTORE_PATH"),
        "release.keystore",
        "release.jks"
    ).filter { it.isNotBlank() }
        .map { file(it) }
        .firstOrNull { it.exists() && it.length() > 0L }

    val ksPass = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
        ?: System.getenv("STORE_PASSWORD")?.takeIf { it.isNotBlank() }
    val kAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
    val kPass = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: ksPass

    signingConfigs {
        create("release") {
            if (ksFile != null && ksPass != null && kAlias != null) {
                storeFile = ksFile
                storePassword = ksPass
                keyAlias = kAlias
                keyPassword = kPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (ksFile != null && ksPass != null && kAlias != null) {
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += listOf(
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1"
            )
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
