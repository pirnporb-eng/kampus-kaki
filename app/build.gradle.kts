plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.android)
    alias(libs.plugins.google.services) apply false
}

// google-services.json tells the app which Firebase project to use. Without it, the app works but cannot sync.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.joe.week14"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.joe.week14"
        minSdk = 34      // Android 14 is the oldest version the app runs on
        targetSdk = 34
        versionCode = 10
        versionName = "1.6.3"
    }

    buildTypes {
        // The test app. It installs next to the real app and has its own data.
        debug {
            applicationIdSuffix = ".test"
        }
        // The real app. It is faster, and nobody can look inside it with a USB cable.
        release {
            isMinifyEnabled = false
            // The same key as before, so that updates install over the old app
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    packaging {
        dex.useLegacyPackaging = true // squeezes the code, so the APK is about half the size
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
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.1"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.material3)

    // Online sync: Firebase keeps the copy, Credential Manager shows the Google sign-in sheet
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.google.id)
    implementation(libs.protobuf.lite) // used by Firebase. This newer version fixes a known security problem.

    testImplementation(libs.junit)
    testImplementation(libs.json) // the real JSON code, because tests run on the PC and not on a phone
}
