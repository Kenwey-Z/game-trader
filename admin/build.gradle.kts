// App de gestión de escritorio para el administrador: Java Swing, JDBC contra la misma base de datos MySQL
// que la API, e informes en PDF con JasperReports
plugins {
    java
    application
}

group = "com.alejandro.gametrader"
version = "1.3.0"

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

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "com.alejandro.gametrader.admin.Main"
}

// Se compila para Java 21, aunque en el PC haya un JDK más nuevo
tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release = 21
}

tasks.test {
    useJUnitPlatform()
}
