import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Código compartido de la app: pantallas, ViewModels, datos y modelo, para Android, iOS y el ordenador (Windows)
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

    // Ordenador (Windows): la misma app en una ventana, con su instalador .exe (ver compose.desktop, abajo)
    jvm("escritorio") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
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
        val escritorioMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.ktor.motor.okhttp)
                // Dispatchers.Main en una ventana de escritorio (Swing)
                implementation(libs.kotlinx.corrutinas.swing)
                implementation(libs.jna.plataforma)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.corrutinas.test)
            implementation(libs.ktor.motor.prueba)
        }
        // Pruebas de interfaz de la versión de escritorio: Compose dibuja sin ventana y se pulsa como un usuario
        val escritorioTest by getting {
            dependencies {
                implementation(compose.desktop.uiTestJUnit4)
                implementation(compose.desktop.currentOs)
            }
        }
    }
}

// Room genera el código de la base de datos para cada plataforma
dependencies {
    add("kspAndroid", libs.room.compilador)
    add("kspIosArm64", libs.room.compilador)
    add("kspIosSimulatorArm64", libs.room.compilador)
    add("kspEscritorio", libs.room.compilador)
}

// El esquema de la base de datos local se guarda en el repositorio para ver cómo cambia entre versiones
room {
    schemaDirectory("$projectDir/schemas")
}

// Los textos de composeResources se usan desde el código con la clase Res de este paquete
compose.resources {
    packageOfResClass = "com.alejandro.gametrader.recursos"
}

// Versión de la app de escritorio: "1.3.<código>". El código es el mismo versionCode que el del APK (la acción de
// GitHub lo pasa con -PcodigoVersion), y con él la app sabe si hay una versión más nueva. Windows Installer solo
// sustituye una instalación por otra si el número sube, así que no puede ir siempre el mismo. Sin código, 0
val versionEscritorio = "1.3." + (providers.gradleProperty("codigoVersion").orNull ?: "0")

// JDK con el que se empaqueta la versión de escritorio: su jlink crea el Java que va dentro y su jpackage, la app y el
// instalador (tienen que ser del mismo JDK). Tiene que traer la carpeta jmods, que jlink necesita: el JDK 25 de Oracle
// la trae y el de Temurin no. Por defecto, el JDK con el que funciona Gradle; GitHub Actions le pasa con
// -PjdkEscritorio el JDK 25 de Oracle que instala setup-java
val jdkEscritorio = providers.gradleProperty("jdkEscritorio").orNull ?: System.getProperty("java.home")

// Versión de escritorio: "run" la abre en una ventana y "createDistributable" la prepara con su propio Java, así que
// no hace falta tenerlo instalado. El instalador lo crea la tarea instaladorWindows, más abajo
compose.desktop {
    application {
        mainClass = "com.alejandro.gametrader.MainKt"
        // La versión que se empaqueta pasa por ProGuard, que quita lo que no se usa (ver escritorio/proguard-rules.pro)
        buildTypes.release.proguard {
            configurationFiles.from(project.file("escritorio/proguard-rules.pro"))
            obfuscate.set(false)
            optimize.set(false)
        }
        nativeDistributions {
            packageName = "Game Trader"
            packageVersion = versionEscritorio
            vendor = "Game Trader"
            // Solo los módulos de Java que usa la app (en vez de todos), para que el instalador pese menos. Los cuatro
            // primeros los pide el código (los dice ./gradlew suggestRuntimeModules); jdk.crypto.ec, para las conexiones
            // HTTPS (ngrok), jdk.charsets, para leer textos en cualquier codificación, y jdk.accessibility, para los
            // lectores de pantalla de Windows. Los formatos de precios y fechas los hace la app, sin datos de idioma de Java
            modules("java.instrument", "java.management", "jdk.security.auth", "jdk.unsupported", "jdk.crypto.ec", "jdk.charsets", "jdk.accessibility")
            javaHome = jdkEscritorio
            windows {
                iconFile.set(project.file("escritorio/icono.ico"))
            }
        }
    }
}

// Instalador de Windows (build/instalador/Game Trader-<versión>.exe), creado con jpackage a partir de la app que
// prepara createDistributable y con el WiX que descarga el plugin de Compose. No se usa packageExe porque hace falta
// una plantilla de WiX propia (escritorio/wix/main.wxs) para que, al elegir una carpeta, se instale dentro de una
// subcarpeta GameTrader, y el plugin no deja pasársela. Se instala para todo el equipo, en Archivos de programa (Windows
// pide permiso de administrador al instalar y al actualizar), con accesos directos en el escritorio y en el menú Inicio
val instaladorWindows by tasks.registering(Exec::class) {
    description = "Crea el instalador de Windows de la versión de escritorio"
    group = "compose desktop"
    // Se empaqueta la versión que ha pasado por ProGuard (createReleaseDistributable), que pesa mucho menos
    dependsOn("createReleaseDistributable", ":unzipWix")
    val app = layout.buildDirectory.dir("compose/binaries/main-release/app/Game Trader").get().asFile
    val salida = layout.buildDirectory.dir("instalador").get().asFile
    val wix = rootProject.layout.buildDirectory.dir("wix311").get().asFile
    doFirst {
        // jpackage no sobrescribe un instalador anterior, y lo deja de solo lectura: se le quita antes de borrarlo
        salida.walkBottomUp().forEach { it.setWritable(true) }
        salida.deleteRecursively()
        environment("PATH", wix.absolutePath + File.pathSeparator + System.getenv("PATH"))
    }
    commandLine(
        File(jdkEscritorio, "bin/jpackage").path,
        "--type", "exe",
        "--app-image", app.path,
        "--name", "Game Trader",
        "--app-version", versionEscritorio,
        "--vendor", "Game Trader",
        "--description", "Compraventa de consolas, videojuegos y accesorios retro",
        "--icon", file("escritorio/icono.ico").path,
        "--resource-dir", file("escritorio/wix").path,
        // Carpeta que se propone: C:\Program Files\GameTrader (sin --win-per-user-install, jpackage instala para todo el equipo)
        "--install-dir", "GameTrader",
        "--win-dir-chooser",
        "--win-shortcut",
        "--win-menu",
        "--win-menu-group", "Game Trader",
        // Mismo identificador en todas las versiones: así una nueva sustituye a la anterior al instalarla
        "--win-upgrade-uuid", "6f1c2b2e-3a4d-4c7e-9f0a-8b5d1e2c3f40",
        "--dest", salida.path,
    )
}
