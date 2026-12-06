plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.noor.apps"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.noor.apps"
        minSdk = 26
        targetSdk = 34
        versionCode = 16
        versionName = "1.1.5"
    }

    // 1.1.2: PINNED debug signing key. The default debug keystore lives
    // in /root/.android, which does NOT survive a VM replacement — every
    // previous version was signed with a different throwaway key (1.0.9
    // and 1.1.0 shared one only because they were built on the same VM
    // boot), so no version could install over its predecessor. This
    // keystore lives in ~/workspace (persistent) and signs every future
    // build, so updates install over cleanly from 1.1.2 onward. The 1.1.1
    // private key is unrecoverable (it died with its VM), so 1.1.2 still
    // needs a one-time uninstall + reinstall — back up in-app first.
    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("../noor-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.5")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
