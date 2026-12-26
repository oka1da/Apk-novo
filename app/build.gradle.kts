plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Firebase configuration is supplied locally or through CI, never committed.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.oka1da.songsuite"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.oka1da.songsuite"
        minSdk = 26
        targetSdk = 37
        // Acima da versão do app Capacitor (46) para permitir a substituição no futuro
        versionCode = 146
        versionName = "2.3.38"
    }

    signingConfigs.getByName("debug") {
        val keystoreFile = providers.environmentVariable("SONGSUITE_DEBUG_KEYSTORE").orNull
            ?.let(::file)
            ?: rootProject.file(".songsuite-debug.keystore").takeIf { it.exists() }
        keystoreFile?.let { file ->
            storeFile = file
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.12.00")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")

    implementation(platform("com.google.firebase:firebase-bom:34.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.android.gms:play-services-auth:21.4.0")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")

    testImplementation("junit:junit:4.13.2")
    // org.json faz parte do Android, mas não do JVM usado nos testes
    testImplementation("org.json:json:20250517")
}
