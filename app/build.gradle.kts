plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.dilzx.cero"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.dilzx.cero"
        minSdk = 26          // Android 8.0 Oreo
        targetSdk = 35       // Android 15
        versionCode = 1
        versionName = "1.0"

        // RenderScript support for real GPU blur on Android 8 - 11
        renderscriptTargetApi = 21
        renderscriptSupportModeEnabled = true

        buildConfigField("String", "HMAC_SECRET", "\"CERO_V1_HMAC_KEY_CHANGE_ME\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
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
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")

    // Real-time GPU / RenderScript Blur on Android 8 - 11 AND RenderEffect on Android 12 - 15+
    implementation("com.github.Dimezis:BlurView:version-2.0.6")

    // Networking & Real-Time Socket.IO
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("io.socket:socket.io-client:2.1.1") {
        exclude(group = "org.json", module = "json")
    }

    // Media3 ExoPlayer + MediaSession for gapless 40-60s preloaded music + real Android notification
    implementation("androidx.media3:media3-exoplayer:1.5.0")
    implementation("androidx.media3:media3-session:1.5.0")
    implementation("androidx.media3:media3-ui:1.5.0")

    // Encrypted storage (Anti-crack token protection)
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Lightweight image loading
    implementation("io.coil-kt:coil:2.7.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
