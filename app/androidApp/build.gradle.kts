import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Arranque de la app en Android: la Activity, el icono, los permisos y la firma.
// Todo lo demás está en composeApp
plugins {
    alias(libs.plugins.android.aplicacion)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.alejandro.gametrader"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.alejandro.gametrader"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":composeApp"))
    implementation(libs.androidx.activity.compose)
}
