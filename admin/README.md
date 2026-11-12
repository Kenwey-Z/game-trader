# Game Trader · App de gestión

App de escritorio para el **administrador**, hecha con **Java Swing**. Se conecta por **JDBC** a la misma base de datos MySQL que la API y saca informes en PDF con **JasperReports**.

| Pestaña | Qué se hace |
| --- | --- |
| **Usuarios** | Buscar usuarios por nombre, email o ciudad, ver cuántos anuncios tiene cada uno y **bloquearlos o desbloquearlos**. Un usuario bloqueado deja de poder usar la app al momento. A un administrador no se le puede bloquear |
| **Anuncios** | Buscar anuncios por título o vendedor, filtrarlos por estado y **borrar** los que incumplan las normas. Se borran también sus fotos y sus ofertas |
| **Informes** | Generar en PDF los informes de **usuarios registrados**, **anuncios por plataforma** y **ventas** |

Solo pueden entrar los usuarios con rol `ADMIN`. En los datos de prueba: `admin@gametrader.com`, contraseña `1234`.

## Puesta en marcha

Necesita un JDK 21 o más nuevo y la base de datos en marcha (ver `database/README.md`).

1. Copia `config.ejemplo.properties` como `config.properties` y pon la contraseña de MySQL. `config.properties` está en el `.gitignore`: **nunca se sube al repositorio**. También se pueden usar las variables de entorno de la API (`DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASSWORD`, `FOTOS_DIR`).
2. En la carpeta `admin`:

   ```bash
   ./gradlew run
   ```

   En Windows: `gradlew.bat run`.

Para llevarla a otro ordenador: `./gradlew installDist` crea `build/install/gametrader-admin/`, con un `bin/gametrader-admin.bat` que la arranca. Se copia esa carpeta junto con un `config.properties`.

| Dato de `config.properties` | Para qué | Por defecto |
| --- | --- | --- |
| `db.host`, `db.puerto`, `db.usuario`, `db.contrasena` | Conexión con MySQL | `localhost`, `3307`, `root`, vacía |
| `fotos.directorio` | Carpeta de fotos de la API. Si la app de gestión está en el mismo ordenador que la API, al borrar un anuncio se borran también sus fotos del disco | vacía: solo se borran de la base de datos |
| `idioma` | `es` (castellano) o `gl` (gallego) | el del sistema |

## Estructura

| Paquete (`src/main/java/com/alejandro/gametrader/admin`) | Contenido |
| --- | --- |
| *(raíz)* | `Main` (arranque), `Configuracion` (lee `config.properties`) y `Textos` (castellano y gallego) |
| `datos` | `ConexionBD` y los DAO con las consultas JDBC: `UsuarioDAO` y `AnuncioDAO` |
| `modelo` | `Usuario` y `Anuncio`, las filas de las tablas |
| `ui` | Ventanas y pestañas: login, ventana principal, usuarios, anuncios e informes |
| `informes` | `GeneradorInformes`, que compila, rellena y exporta a PDF las plantillas de `resources/informes/*.jrxml` |

Los textos están en `src/main/resources/textos.properties` (castellano) y `textos_gl.properties` (gallego). Los informes también salen en el idioma elegido, porque usan esos mismos textos.

## Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| JDBC directo con `PreparedStatement` | Hibernate o llamar a la API | Es lo que pide el anteproyecto para esta parte. Con `PreparedStatement`, lo que se escribe en el buscador nunca puede alterar el SQL |
| Las consultas van en un `SwingWorker` | Hacerlas en el hilo de la interfaz | Mientras MySQL responde, la ventana no se queda congelada |
| Cada plantilla de JasperReports lleva su consulta SQL | Pasarle los datos desde Java | La plantilla se entiende sola y Java solo la rellena con una conexión |
| Al bloquear, también se invalidan los tokens del usuario | Solo marcarlo como bloqueado | La API ya lo rechazaría en la siguiente petición, pero así queda claro que la sesión se corta al momento |
| Las fotos se borran del disco después de confirmar el borrado en la base de datos | Borrarlas antes | Si algo falla, nunca queda un anuncio sin sus fotos; como mucho, una foto sin usar en el disco |

## Pruebas

```bash
./gradlew test
```

Prueban la regla de acceso (solo un administrador sin bloquear y con su contraseña), la lectura de la configuración, que las tres plantillas compilan y que el gallego tiene los mismos textos que el castellano.
