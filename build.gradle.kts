buildscript {
    dependencies {
        // Versão do Kotlin usada pelo suporte embutido do AGP 9
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    id("com.google.gms.google-services") version "4.4.4" apply false
    id("com.android.application") version "9.4.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
