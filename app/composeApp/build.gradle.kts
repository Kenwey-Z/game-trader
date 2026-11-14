import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Código compartido de la app: pantallas, ViewModels, datos y modelo, para Android e iOS
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.libreria)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serializacion)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    android {
        namespace = "com.alejandro.gametrader.compartido"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        androidResources { enable = true }
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        withHostTest {}
    }

    // iPhone real y simulador en Mac con Apple Silicon
    listOf(iosArm64(), iosSimulatorArm64()).forEach { destino ->
        destino.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            // Room usa SQLite incluido en la app, que en iOS necesita enlazar la librería del sistema
            linkerOpts.add("-lsqlite3")
        }
    }

    // Room usa una clase expect/actual para crear la base de datos en cada plataforma
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }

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
            implementation(libs.kotlinx.corrutinas)
            implementation(libs.kotlinx.fechas)
            implementation(libs.ktor.cliente)
            implementation(libs.ktor.negociacion)
            implementation(libs.ktor.json)
            implementation(libs.room.runtime)
            implementation(libs.sqlite.incluido)
            implementation(libs.coil.compose)
            implementation(libs.coil.red.ktor)
            implementation(libs.filekit.nucleo)
            implementation(libs.filekit.dialogos)
        }
        androidMain.dependencies {
            implementation(libs.ktor.motor.okhttp)
            // FileProvider: para pasarle al instalador de Android el APK de una actualización
            implementation(libs.androidx.core)
            // Comprobación periódica en segundo plano, para avisar con notificaciones del sistema
            implementation(libs.workmanager)
        }
        iosMain.dependencies {
            implementation(libs.ktor.motor.darwin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.corrutinas.test)
            implementation(libs.ktor.motor.prueba)
        }
    }
}

// Room genera el código de la base de datos para cada plataforma
dependencies {
    add("kspAndroid", libs.room.compilador)
    add("kspIosArm64", libs.room.compilador)
    add("kspIosSimulatorArm64", libs.room.compilador)
}

// El esquema de la base de datos local se guarda en el repositorio para ver cómo cambia entre versiones
room {
    schemaDirectory("$projectDir/schemas")
}

// Los textos de composeResources se usan desde el código con la clase Res de este paquete
compose.resources {
    packageOfResClass = "com.alejandro.gametrader.recursos"
}
