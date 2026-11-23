# Game Trader · App de gestión

App de escritorio para el **administrador**, hecha con **Java Swing**. Es un panel con un menú lateral de botones grandes. Se conecta por **JDBC** a la misma base de datos MySQL que la API y saca informes en PDF con **JasperReports**.

| Sección | Qué se hace |
| --- | --- |
| **Servidor** | Dos tarjetas con el estado de la **API** en este ordenador y de su publicación en **internet con ngrok** (cada 5 segundos), un botón para **arrancar las dos cosas** a la vez (la API con el `.jar` o con Docker Compose, y `ngrok http 8080 --url …`) y otro para pararlas, y los **logs** de la API y de ngrok |
| **Tickets** | Los **reportes** de los usuarios, con filtros por estado, tipo y texto. Se ven la descripción y las fotos, se cambia el estado con una **nota interna** y hay acciones rápidas: **bloquear** al usuario (el reportado o el vendedor), **retirar** el anuncio y abrir la **ficha** del anuncio o del usuario. Al cerrar un reporte, se crea el aviso para su autor |
| **Registro** | Todo lo que se hace desde el panel: **bloqueos y desbloqueos**, anuncios **retirados o borrados** y tickets cerrados, con el administrador, la fecha, sobre qué y el **motivo**. Se filtra por acción y se busca por texto; doble clic abre el anuncio o el usuario afectado |
| **Desbloqueos** | Las **peticiones de desbloqueo** de los usuarios bloqueados, las pendientes primero. Se lee su mensaje y se **desbloquea** al usuario (la petición queda aceptada) o se **rechaza** con una respuesta opcional, que el usuario ve en la app al intentar entrar. Desbloquear desde Usuarios también da por aceptada su petición pendiente |
| **Administración** | Las pestañas de siempre. **Usuarios:** buscar por nombre, @usuario, email o ciudad, abrir su **ficha**, **sancionarlos** (sin entrar o sin publicar, con fecha o sin ella) y **quitarles la sanción**. **Anuncios:** buscar por título, vendedor o @usuario, filtrar por estado, abrir su **ficha** y **borrar**. **Informes:** usuarios registrados, anuncios por plataforma y ventas en PDF |

**Fichas.** Con doble clic (o *Ver anuncio* / *Ver usuario*) se abre la ficha:

- **Anuncio:** sus fotos (se pasan con ‹ ›), sus datos, su descripción y su vendedor, con botones para ir al vendedor, bloquearlo o desbloquearlo, y retirar o borrar el anuncio.
- **Usuario:** sus datos, sus anuncios (doble clic abre uno) y su **historial de moderación**, con el botón de bloquear o desbloquear.

Al bloquear, desbloquear, retirar o borrar se pide un **motivo** opcional, que queda en el registro.

**Sesión de 3 días.** Con *Mantener la sesión iniciada 3 días* marcado (lo está por defecto), el panel no vuelve a pedir la contraseña durante 3 días. Solo guarda qué administrador entró y cuándo, en `%APPDATA%\GameTrader\gestion-sesion.dat`, **cifrado con la cuenta de Windows (DPAPI)**, como la app de escritorio. Al abrirse, comprueba en la base de datos que sigue siendo administrador, que no está bloqueado y que no ha cambiado la contraseña desde entonces. *Cerrar sesión* la borra.

Solo pueden entrar los usuarios con rol `ADMIN`. En los datos de prueba: `admin@gametrader.com`, contraseña `1234`.

## Puesta en marcha

Necesita un JDK 21 o más nuevo y la base de datos en marcha (ver `database/README.md`).

1. Copia `config.ejemplo.properties` como `config.properties` y pon la contraseña de MySQL. `config.properties` está en el `.gitignore`: **nunca se sube al repositorio**. También se pueden usar las variables de entorno de la API (`DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASSWORD`, `FOTOS_DIR`).
2. En la carpeta `admin`:

   ```bash
   ./gradlew run
   ```

   En Windows: `gradlew.bat run`.

Para tenerla como un programa más de Windows: `./gradlew exe` crea `build/exe/Game Trader Gestion/`, con `Game Trader Gestion.exe` y su propio Java dentro (no hace falta tener Java instalado). Se copia esa carpeta donde se quiera (por ejemplo, `%LOCALAPPDATA%\Programs\`), se pone al lado del `.exe` un `config.properties` con **rutas absolutas** (las relativas, como `../api/uploads`, dependen de desde dónde se abra) y se crea un acceso directo en el escritorio. Si `config.properties` no está en la carpeta de arranque, la app lo busca junto al `.exe`.

Para llevarla a otro ordenador sin crear el `.exe`: `./gradlew installDist` crea `build/install/gametrader-admin/`, con un `bin/gametrader-admin.bat` que la arranca. Se copia esa carpeta junto con un `config.properties`.

| Dato de `config.properties` | Para qué | Por defecto |
| --- | --- | --- |
| `db.host`, `db.puerto`, `db.usuario`, `db.contrasena` | Conexión con MySQL | `localhost`, `3307`, `root`, vacía |
| `fotos.directorio` | Carpeta de fotos de la API. Si la app de gestión está en el mismo ordenador que la API, al borrar un anuncio se borran también sus fotos del disco | vacía: solo se borran de la base de datos |
| `idioma` | `es` (castellano) o `gl` (gallego) | el del sistema |
| `api.url` | Dirección de la API, para el piloto de la sección Servidor | `http://localhost:8080` |
| `servidor.modo` | Cómo se arranca la API: `jar` (java -jar) o `docker` (docker compose) | `jar` |
| `servidor.jar` | El `.jar` de la API (se crea con `./gradlew bootJar` en `api/`) | `../api/build/libs/gametrader-api-1.4.0.jar` |
| `servidor.carpeta` | Carpeta desde la que se arranca la API, donde están `config/` y `.env`. El log queda en `logs/api.log` y el número de proceso en `logs/api.pid` | `../api` |
| `servidor.docker` | Carpeta con el `docker-compose.yml` | `..` (la raíz del repositorio) |
| `ngrok.url` | Dirección pública de ngrok, la misma que usa la app. Si está, *Arrancar servidor* abre también `ngrok http <puerto de api.url> --url <dirección>`, con su log en `logs/ngrok.log` | vacía: el panel no se encarga de ngrok |
| `ngrok.comando` | El comando de ngrok, si no está en el `PATH` | `ngrok` |

## Importar el catálogo de juegos

El catálogo de juegos físicos (tabla `juego_catalogo`) y sus carátulas (`caratula_juego`) se rellenan con el importador de la app de gestión, que es independiente de la API: la API solo lee el catálogo. Por cada plataforma de `src/main/resources/catalogo/plataformas.txt` descarga su lista de [libretro-database](https://github.com/libretro/libretro-database) (No-Intro para los cartuchos y Redump para los discos), se queda con los lanzamientos comerciales de las regiones de la app, y descarga y reduce a JPG de 300 px su carátula de [libretro-thumbnails](https://github.com/libretro-thumbnails). Las carátulas se guardan en la base de datos.

```powershell
.gradlew importarCatalogo                                  # todas las plataformas, con carátulas
.gradlew importarCatalogo --args="--plataforma NES"        # solo una
.gradlew importarCatalogo --args="--limite 20"             # los 20 primeros juegos de cada una, para probar
.gradlew importarCatalogo --args="--sin-caratulas"         # solo los datos
.gradlew importarCatalogo --args="--bd otra_base_datos"    # en otra base de datos del mismo servidor
```

Usa la conexión de `config.properties`. Las 19 plataformas son unos 57.000 juegos (las 10 primeras, unos 25.000) y unos 20.000 carátulas: la primera vez descarga unos 7 GB de GitHub, tarda de una a dos horas y deja unos 600 MB en la base de datos. Se puede repetir sin duplicar nada: los juegos que ya están se actualizan y las carátulas que ya están no se descargan otra vez, así que si se corta basta con lanzarlo de nuevo. Para añadir una plataforma, una línea más en `plataformas.txt`.

### Revisar las portadas que mandan los usuarios

Cuando un usuario elige en la app un juego del catálogo sin carátula, puede subir una. Las portadas llegan a la sección **Portadas** del panel, por orden de llegada. Al elegir una se ven lado a lado la carátula actual (si la hay) y la propuesta, y se puede **aprobar** (pasa a ser la carátula del juego), **rechazar** con un motivo que ve el usuario, o **sustituir** por una imagen del ordenador, que se reduce como las del catálogo. Al usuario le llega un aviso, y la decisión queda en el registro de moderación. Al aprobar o sustituir, las demás portadas pendientes de ese juego se rechazan solas.

## Estructura

| Paquete (`src/main/java/com/alejandro/gametrader/admin`) | Contenido |
| --- | --- |
| *(raíz)* | `Main` (arranque), `Configuracion` (lee `config.properties`) y `Textos` (castellano y gallego) |
| `datos` | `ConexionBD` y los DAO con las consultas JDBC: `UsuarioDAO`, `AnuncioDAO`, `ReporteDAO`, `PeticionDesbloqueoDAO` y `RegistroDAO` (el registro de moderación) |
| `modelo` | `Usuario`, `Anuncio`, `AnuncioDetalle`, `Reporte`, `PeticionDesbloqueo` y `EntradaRegistro`, las filas de las tablas |
| `servidor` | `ServidorApi`: arrancar y parar la API, comprobar si responde y leer su log |
| `ui` | Login, la ventana principal con el menú lateral y cada sección: `PanelServidor`, `PanelTickets`, `PanelDesbloqueos`, `PanelRegistro`, las fichas `DialogoAnuncio` y `DialogoUsuario`, y las pestañas de usuarios, anuncios e informes |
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
| Al arrancar la API se guarda su número de proceso en `logs/api.pid` | Guardar solo el `Process` en memoria | Así se puede parar aunque el panel se haya cerrado y vuelto a abrir |
| El aviso de reporte cerrado lo crea el panel, en la misma transacción | Que lo cree la API | El panel trabaja con JDBC y no pasa por la API; con la transacción, o se guardan el estado y el aviso o ninguno |
| Sesión guardada cifrada con DPAPI y comprobada en la base de datos | Guardar la contraseña, o no recordar la sesión | Nunca se guarda la contraseña, el archivo no sirve en otra cuenta de Windows, y un bloqueo o un cambio de contraseña la anulan |
| Antes de abrir ngrok se mira si el túnel ya está abierto (cabecera `Ngrok-Error-Code`) | Lanzarlo siempre | Un segundo ngrok con la misma dirección falla; así, si ya se abrió a mano, no se toca |
| Sanciones con fecha que se acaban solas | Una tarea que las quite | No depende de que nada se ejecute a tiempo: la API y el panel comparan la fecha con la hora |
| Motivo obligatorio al sancionar, y el aviso en la misma transacción | Motivo opcional | El usuario lo ve en la app; sin motivo no entendería la sanción |
| Retirar el anuncio reportado en vez de borrarlo | Borrarlo | Queda como prueba del reporte, y se puede volver a publicar si fue un error |
| Cada acción se apunta en `registro_moderacion` en la misma transacción que la acción | Un archivo de log | O se guardan la acción y su apunte o ninguno, y se puede buscar y abrir desde el panel |
| El registro guarda el título y el @usuario como texto | Solo los ids | Si el anuncio se borra, el registro sigue diciendo cuál era |
| El motivo es opcional | Obligatorio | Muchas acciones son evidentes (spam) y obligarlo invitaría a escribir cualquier cosa |

## Pruebas

```bash
./gradlew test
```

Prueban la regla de acceso (solo un administrador sin bloquear y con su contraseña), la lectura de la configuración, cuándo se avisa al cerrar un ticket y a quién bloquea la acción rápida, cómo se guarda el motivo del registro y que sus acciones son las mismas que en MySQL, cuánto dura la sesión guardada y cuándo deja de valer, el comando de ngrok y cuándo está abierto el túnel, los comandos de arranque del servidor, que las tres plantillas compilan y que el gallego tiene los mismos textos que el castellano.
