import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Código compartido de la app: pantallas, ViewModels, datos y modelo, para Android e iOS
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.libreria)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serializacion)
}

kotlin {
    android {
        namespace = "com.alejandro.gametrader.compartido"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        androidResources { enable = true }
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    // iPhone real y simulador en Mac con Apple Silicon
    listOf(iosArm64(), iosSimulatorArm64()).forEach { destino ->
        destino.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.iconos)
            implementation(libs.compose.recursos)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.navegacion.compose)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.haze)
            implementation(libs.haze.blur)
            implementation(libs.kotlinx.serializacion.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

// Los textos de composeResources se usan desde el código con la clase Res de este paquete
compose.resources {
    packageOfResClass = "com.alejandro.gametrader.recursos"
}
