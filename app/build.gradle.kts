plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.onrender.cifras_app2.twa"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.onrender.cifras_app2.twa"
        minSdk = 26
        targetSdk = 37
        // Acima da versão do app Capacitor (46) para permitir a substituição no futuro
        versionCode = 100
        versionName = "2.0.0"
    }

    buildTypes {
        debug {
            // Instala ao lado do app Capacitor enquanto a migração não termina
            applicationIdSuffix = ".nativo"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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

    testImplementation("junit:junit:4.13.2")
    // org.json faz parte do Android, mas não do JVM usado nos testes
    testImplementation("org.json:json:20250517")
}
