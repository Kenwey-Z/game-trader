import java.util.Properties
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
        // La acción de GitHub da a cada APK un versionCode mayor que el anterior (.github/workflows/apk.yml).
        // Al compilar en el PC es 2
        versionCode = providers.gradleProperty("codigoVersion").orNull?.toInt() ?: 2
        versionName = "1.3.0"
    }

    // La firma de la versión release se lee de app/keystore.properties, que Git ignora: ni el keystore
    // ni sus contraseñas están en el repositorio. Si el archivo no existe, la release sale sin firmar
    val datosFirma = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { archivo ->
        Properties().apply { archivo.inputStream().use { load(it) } }
    }

    signingConfigs {
        if (datosFirma != null) {
            create("release") {
                storeFile = file(datosFirma.getProperty("storeFile"))
                storePassword = datosFirma.getProperty("storePassword")
                keyAlias = datosFirma.getProperty("keyAlias")
                keyPassword = datosFirma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 quita el código y los recursos que la app no usa y optimiza el resto: el APK ocupa menos y la
            // app arranca y va más rápida. Las reglas para lo que no se puede quitar están en proguard-rules.pro
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (datosFirma != null) signingConfig = signingConfigs.getByName("release")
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
