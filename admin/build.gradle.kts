// App de gestión de escritorio para el administrador: Java Swing, JDBC contra la misma base de datos MySQL
// que la API, e informes en PDF con JasperReports
plugins {
    java
    application
}

group = "com.alejandro.gametrader"
version = "1.3.1"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.mysql:mysql-connector-j:9.3.0")
    // Para comprobar las contraseñas, que la API guarda cifradas con BCrypt
    implementation("org.mindrot:jbcrypt:0.4")
    implementation("net.sf.jasperreports:jasperreports:6.21.3")
    // Aspecto moderno para Swing, en claro y en oscuro
    implementation("com.formdev:flatlaf:3.5.4")
    // Para guardar la sesión cifrada con la cuenta de Windows (DPAPI), igual que la app de escritorio
    implementation("net.java.dev.jna:jna-platform:5.17.0")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "com.alejandro.gametrader.admin.Main"
    // Lo mismo que en el .exe (ver la tarea exe): sin Direct3D
    applicationDefaultJvmArgs = listOf("-Dsun.java2d.d3d=false")
}

// Se compila para Java 21, aunque en el PC haya un JDK más nuevo
tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release = 21
}

tasks.test {
    useJUnitPlatform()
}

// Importa el catálogo de juegos (ver ImportarCatalogo y admin/README.md). Se lanza desde la carpeta admin para que
// lea su config.properties
val importarCatalogo by tasks.registering(JavaExec::class) {
    description = "Importa el catálogo de juegos de libretro (No-Intro, Redump y sus carátulas) en la base de datos"
    group = "game trader"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass = "com.alejandro.gametrader.admin.catalogo.ImportarCatalogo"
    workingDir = projectDir
}

// Crea la app como programa de Windows (Game Trader Gestion.exe) con su propio Java dentro, así que funciona en
// un ordenador sin Java. Usa jpackage, que viene con el JDK. Sale en build/exe/Game Trader Gestion/, y al lado del
// .exe hay que poner un config.properties
val exe by tasks.registering(Exec::class) {
    description = "Crea el .exe de la app de gestión con jpackage"
    dependsOn(tasks.installDist)
    val destino = layout.buildDirectory.dir("exe").get().asFile
    doFirst { delete(destino) }
    commandLine(
        File(System.getProperty("java.home"), "bin/jpackage").path,
        "--type", "app-image",
        "--name", "Game Trader Gestion",
        "--app-version", version.toString(),
        "--vendor", "Game Trader",
        "--icon", file("src/packaging/gametrader.ico").path,
        "--input", layout.buildDirectory.dir("install/gametrader-admin/lib").get().asFile.path,
        "--main-jar", "gametrader-admin-$version.jar",
        "--main-class", application.mainClass.get(),
        // Sin Direct3D: en Windows, Java puede cerrarse de golpe al cambiar la pantalla (apagar o conectar un monitor,
        // salir de la suspensión) con Direct3D activado. Para un panel de tablas y botones no se nota la diferencia
        "--java-options", "-Dsun.java2d.d3d=false",
        "--dest", destino.path,
    )
}
