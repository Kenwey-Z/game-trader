# Game Trader · API REST

API de Game Trader hecha con **Spring Boot 3.5 y Kotlin**. La usa la app móvil para el registro, el inicio de sesión, el catálogo, los anuncios con sus fotos y las ofertas. La app de gestión de escritorio no pasa por aquí: se conecta directamente a MySQL por JDBC.

## Puesta en marcha

**Requisitos:** JDK 17 o superior (vale el que trae Android Studio, en `C:\Program Files\Android\Android Studio\jbr`) y MySQL con la base de datos creada. El Gradle wrapper usa Gradle 9.1, que funciona con Java 17 a 25.

1. **Crear la base de datos.** Sigue los pasos de [`database/README.md`](../database/README.md). Todos los usuarios de prueba tienen la contraseña `1234`.

2. **Crear la configuración local.** Crea el archivo `api/config/application.yml` con tu contraseña de MySQL y una clave JWT. Git ignora esa carpeta, así que nada de esto se sube:

   ```yaml
   spring:
     datasource:
       password: "tu-contraseña-de-mysql"

   app:
     jwt:
       secret: "una-clave-aleatoria-de-al-menos-32-caracteres"
   ```

   Sin la clave JWT la API no arranca. Para generar una al azar en PowerShell:

   ```powershell
   $b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
   ```

   Si tu MySQL no está en `localhost:3307` o el usuario no es `root`, añade también `url` y `username` debajo de `datasource`.

3. **Configurar el correo.** La API envía emails (el código para confirmar la cuenta, el de cambiar el email y los reportes al soporte), así que necesita un servidor SMTP. Se configura en el archivo `api/.env`, que Git también ignora. Copia la plantilla y rellénala:

   ```bash
   cp .env.example .env
   ```

   | Variable | Para qué | Por defecto |
   | --- | --- | --- |
   | `CORREO_HOST` / `CORREO_PUERTO` | Servidor SMTP y puerto | `smtp.gmail.com` / `587` |
   | `CORREO_USUARIO` / `CORREO_CONTRASENA` | Cuenta con la que se entra al servidor | vacíos |
   | `CORREO_AUTENTICACION` / `CORREO_STARTTLS` | Si el servidor pide usuario y cifrado | `true` / `true` |
   | `CORREO_REMITENTE` | Dirección que aparece como remitente | la de `CORREO_USUARIO` |
   | `CORREO_SOPORTE` | Buzón al que llegan los reportes | la de `CORREO_USUARIO` |

   Hay dos maneras de usarlo:

   - **Un buzón real (Gmail).** La contraseña **no** es la de la cuenta, sino una *contraseña de aplicación*: en la cuenta de Google se activa la verificación en dos pasos y luego, en <https://myaccount.google.com/apppasswords>, se crea una (16 letras). Esa va en `CORREO_CONTRASENA`. Los correos llegan de verdad, así que es lo que se usa en la demo.
   - **Mailpit, para probar.** Es un servidor de correo falso: recibe los emails sin enviarlos a nadie y los enseña en <http://localhost:8025>. Con Docker se arranca desde la raíz del repositorio con `docker compose up -d` (ver `docker-compose.yml`); sin Docker, se descarga `mailpit.exe` de <https://github.com/axllent/mailpit/releases> y se ejecuta tal cual. En el `.env` se pone `CORREO_HOST=localhost`, `CORREO_PUERTO=1025`, `CORREO_AUTENTICACION=false` y `CORREO_STARTTLS=false`.

   Sin correo la API arranca, pero no se pueden crear cuentas: el registro responde 503 porque no puede enviar el código.

4. **Arrancar.**
 Desde la carpeta `api`:

   ```bash
   ./gradlew bootRun        # Git Bash
   gradlew.bat bootRun      # cmd o PowerShell
   ```

   También puedes abrir la carpeta `api` en IntelliJ y ejecutar `GametraderApiApplication`. La API queda escuchando en `http://localhost:8080`.

5. **Comprobar que responde.** Abre `http://localhost:8080/api/anuncios` en el navegador: tienen que salir los anuncios de prueba en JSON.

Las pruebas se lanzan con `./gradlew test`, y `./gradlew build` compila y pasa las pruebas.

### Configuración con variables de entorno

En el portátil que hará de servidor se puede configurar todo sin tocar archivos. Ojo: si existe `config/application.yml`, lo que ponga ese archivo manda sobre estas variables, así que en el servidor se usa una cosa o la otra, no las dos.

| Variable | Para qué | Por defecto |
| --- | --- | --- |
| `DB_HOST` | Servidor de MySQL | `localhost` |
| `DB_PORT` | Puerto de MySQL | `3307` |
| `DB_USER` | Usuario de MySQL | `root` |
| `DB_PASSWORD` | Contraseña de MySQL | vacía |
| `JWT_SECRET` | Clave con la que se firman los tokens (mínimo 32 caracteres) | ninguna: es obligatoria |
| `FOTOS_DIR` | Carpeta donde se guardan las fotos subidas | `./uploads` |
| `PUERTO` | Puerto en el que escucha la API | `8080` |
| `SSL_ACTIVADO` | `true` para servir la API por HTTPS | `false` |
| `SSL_ALMACEN` | Certificado en formato PKCS12, por ejemplo `file:C:/gametrader/certificado.p12` | ninguno |
| `SSL_CONTRASENA` | Contraseña de ese certificado | ninguna |
| `GITHUB_TOKEN` | Token de GitHub de solo lectura para las actualizaciones de la app (ver más abajo). Sin él, la API funciona igual pero no ofrece actualizaciones | ninguno |
| `GITHUB_REPOSITORIO` | Repositorio donde se publican los APK | `Kenwey-Z/game-trader` |
| `CORREO_*` | El correo, igual que en el `.env` (ver el paso 3) | ver el paso 3 |

**Crear el token de GitHub:** en GitHub, *Settings > Developer settings > Personal access tokens > Fine-grained tokens > Generate new token*. En *Repository access* se elige solo este repositorio, y en *Permissions > Contents* se da *Read-only*. El token se pone en `GITHUB_TOKEN` (o en `app.github.token` de `config/application.yml`), **nunca en el repositorio**. Al arrancar, el log dice si las actualizaciones están activadas.

## Ejecutar en el servidor

En el ordenador que hace de servidor no hace falta Gradle ni el código: basta con Java 17 o superior, MySQL con la base de datos creada y el `.jar`.

1. **Generar el `.jar`** en el PC de desarrollo, desde la carpeta `api`:

   ```bash
   ./gradlew bootJar
   ```

   Sale en `api/build/libs/gametrader-api-1.4.0.jar`. Es el único `.jar` que se genera y ya lleva dentro todas las dependencias.

2. **Copiarlo al servidor**, a una carpeta cualquiera (por ejemplo `C:\gametrader`).

3. **Arrancarlo con las variables de entorno.** En PowerShell, desde esa carpeta:

   ```powershell
   $env:DB_PASSWORD = "contraseña-de-mysql"
   $env:JWT_SECRET  = "clave-aleatoria-de-al-menos-32-caracteres"
   $env:FOTOS_DIR   = "C:\gametrader\fotos"
   java -jar gametrader-api-1.4.0.jar
   ```

   Si prefieres un archivo, crea `config\application.yml` al lado del `.jar`, igual que en el paso 2 de la puesta en marcha: Spring lo lee solo.

4. **Comprobar el log.** Al terminar de arrancar, la API escribe su versión, el puerto, la carpeta de fotos y la base de datos a la que se ha conectado (sin la contraseña):

   ```text
   Game Trader API 1.4.0 escuchando en el puerto 8080
   Carpeta de fotos: C:\gametrader\fotos
   Base de datos: jdbc:mysql://localhost:3307/game_trader (usuario root)
   ```

5. **Conectar el móvil.** La API escucha en todas las interfaces de red, no solo en `localhost`. Busca la IP del servidor con `ipconfig` ("Dirección IPv4", por ejemplo `192.168.1.34`) y pon `http://192.168.1.34:8080` en los Ajustes de la app. Desde el navegador del móvil, `http://192.168.1.34:8080/api/version` tiene que devolver la versión. Si no responde, abre el puerto 8080 en el Firewall de Windows para las redes privadas.

## Arquitectura

La API sigue una arquitectura en capas. Cada petición entra por un controlador, que delega en un servicio, y el servicio usa los repositorios para leer y escribir en MySQL.

| Capa | Paquete | Qué hace |
| --- | --- | --- |
| Controladores | `controller` | Reciben las peticiones HTTP, validan los datos de entrada y devuelven JSON |
| Servicios | `service` | Lógica de negocio: permisos, reglas de las ofertas, gestión de las fotos. Cada método es una transacción |
| Repositorios | `repository` | Acceso a datos con Spring Data JPA y consultas JPQL |
| Entidades | `model` | Clases mapeadas a las tablas de `schema.sql` (25 en la 1.4) |
| DTO | `dto` | Lo que entra y sale de la API. Nunca se devuelven las entidades: así no se envía, por ejemplo, el hash de la contraseña |
| Seguridad | `security`, `config` | JWT, filtro de autenticación y reglas de acceso |
| Errores | `exception` | Convierte cualquier error en una respuesta JSON con el mismo formato |

**Decisiones principales:**

- **Autenticación con JWT y sin sesiones.** Al iniciar sesión, la API devuelve un token firmado que caduca a las 72 horas. La app lo envía en cada petición con la cabecera `Authorization: Bearer <token>`. Si el administrador bloquea a un usuario, sus peticiones dejan de funcionar al momento, aunque el token no haya caducado.
- **Contraseñas con BCrypt.** En la base de datos solo se guarda el hash (`contrasena_hash`).
- **Ninguna contraseña ni clave en el repositorio.** Salen de `api/config/application.yml` o de variables de entorno.
- **Fotos en disco, no en la base de datos.** Se guardan en la carpeta `uploads/` con un nombre aleatorio, y en la tabla `foto` se guarda solo ese nombre. Se suben y se descargan como flujos de bytes, sin cargar la foto entera en memoria. Los archivos se borran únicamente cuando la transacción se confirma.
- **El esquema lo crea `schema.sql`, no Hibernate** (`ddl-auto: none`). Así la base de datos es la misma para la API y para la app de gestión.
- **Productos reutilizables.** Al publicar, si ya existe un producto con ese título en esa plataforma, el anuncio lo reutiliza. Si no, se crea.

## Endpoints

El JSON va en `camelCase` y las fechas en ISO 8601. Las rutas marcadas como públicas funcionan sin token; el resto necesitan `Authorization: Bearer <token>`.

### Autenticación y perfil

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| POST | `/api/auth/registro` | Pública | Crea una cuenta (`nombre`, `nombreUsuario`, `email`, `contrasena`, `ciudad`) **sin confirmar**. Si el email ya es de una cuenta confirmada o el nombre de usuario está cogido, 409 con `errores.email = "repetido"` o `errores.nombreUsuario = "ocupado"`. Si el email es de una cuenta **sin confirmar** (un intento anterior que se cortó), la rehace con los datos nuevos y responde igual que la primera vez; el código se reenvía solo si el anterior tiene más de un minuto. Además y envía al email un código de 6 cifras. Devuelve solo el `email`: no hay token hasta confirmar. Si el correo no se puede enviar, 503 y no se crea la cuenta |
| POST | `/api/auth/confirmar` | Pública | Confirma el email (`email`, `codigo`) y devuelve token y usuario. El código caduca a los 15 minutos y admite 5 fallos (400 incorrecto o caducado, 429 demasiados fallos) |
| POST | `/api/auth/reenviar-codigo` | Pública | Envía un código nuevo (`email`), como mucho uno por minuto (429). Responde 204 exista o no la cuenta, para no revelar cuáles hay |
| POST | `/api/auth/login` | Pública | Inicia sesión (`email`, `contrasena`) y devuelve token y usuario. Si la cuenta no está confirmada, 403 con `errores.cuenta = "sin_confirmar"`. Si está bloqueada, 403 con `errores.cuenta = "bloqueada"` y, si pidió el desbloqueo, `errores.peticion` (PENDIENTE o RECHAZADA) y `errores.respuesta` (lo que contestó el administrador) |
| POST | `/api/auth/desbloqueo` | Pública | Un usuario bloqueado pide el desbloqueo (`email`, `contrasena`, `mensaje` de hasta 1000). 401 si la contraseña no es correcta (cuenta para el bloqueo por intentos), 400 si la cuenta no está bloqueada, 409 si ya tiene una pendiente y 429 si pidió otra hace menos de un día. Avisa por correo al soporte; se responde en el panel de escritorio. Responde 204 |
| POST | `/api/auth/logout` | Token | Cierra la sesión en el servidor: el token deja de valer aunque no haya caducado |
| PUT | `/api/auth/contrasena` | Token | Cambia la contraseña (`contrasenaActual`, `contrasenaNueva`, con las reglas del registro). Los tokens anteriores dejan de valer y devuelve uno nuevo. Si la actual no es correcta, 400; los fallos cuentan para el bloqueo de 15 minutos, igual que en el login |
| POST | `/api/auth/email` | Token | Pide cambiar el email (`emailNuevo`, `contrasenaActual`) y envía un código de 6 cifras al email nuevo. La cuenta sigue con el antiguo hasta confirmarlo. 400 si la contraseña no es correcta o el email es el mismo (`errores.emailNuevo = "igual"`), 409 si lo usa otra cuenta (`"repetido"`), 429 si no ha pasado un minuto desde el último código y 503 si el correo no sale. Responde 204 |
| POST | `/api/auth/email/confirmar` | Token | Confirma el cambio con el `codigo` y devuelve el perfil ya con el email nuevo. Al email antiguo le llega un aviso. Mismas reglas que al confirmar el registro: caduca a los 15 minutos y admite 5 fallos |
| GET | `/api/usuarios/me` | Token | Datos del usuario conectado |
| GET | `/api/usuarios/disponible?nombreUsuario=` | Pública | Si un nombre de usuario está libre (`{"disponible": true}`), sin distinguir mayúsculas. La app lo usa mientras se escribe |
| PUT | `/api/usuarios/me` | Token | Edita nombre y ciudad, `nombreUsuario` (opcional; 409 si está cogido), y `aceptaOfertasBiblioteca` (opcional): el interruptor para recibir o no ofertas sobre la biblioteca |
| GET | `/api/usuarios/me/anuncios` | Token | Mis anuncios, en todos sus estados |
| POST / DELETE | `/api/usuarios/me/foto` | Token | Subir mi foto de perfil (multipart, campo `archivo`, JPG, PNG o WEBP), que sustituye a la anterior, o quitarla. Devuelve mis datos con `fotoUrl` |
| GET | `/api/usuarios/{id}/foto` | Pública | La foto de perfil de un usuario. Todos los datos de usuario que da la API (vendedor, autor, amigos, chat...) traen su `fotoUrl`, o null si no tiene. La URL lleva el nombre del archivo, así que cambia al cambiar de foto |

### Catálogo y anuncios

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| GET | `/api/plataformas` | Pública | Lista de plataformas por orden alfabético, con "Otra" la última. Cada una trae sus `modelos` (Fat, Slim...) |
| GET | `/api/productos?plataformaId=&texto=` | Pública | Productos existentes, para sugerir títulos |
| GET | `/api/anuncios` | Pública | Catálogo: anuncios disponibles y reservados. Filtros opcionales: `texto`, `plataformaId`, `modeloId`, `tipo`, `conservacion`, `precioMin`, `precioMax`, `vendedorId`, y de la ficha retro `region` (`PAL_ESP`, `PAL`, `NTSC_U`, `NTSC_J`, `OTRA`) y `completitud` (`SUELTO`, `CON_CAJA`, `COMPLETO`, `PRECINTADO`). Cada anuncio trae su `region`, `incluyeInsertos` y `completitud` |
| GET | `/api/anuncios/{id}` | Pública | Detalle de un anuncio |
| POST | `/api/anuncios` | Token | Publica un anuncio |
| PUT | `/api/anuncios/{id}` | Vendedor | Edita un anuncio (no si está vendido) |
| PATCH | `/api/anuncios/{id}/estado` | Vendedor | Cambia el estado: `DISPONIBLE`, `RESERVADO`, `VENDIDO` o `RETIRADO` |
| DELETE | `/api/anuncios/{id}` | Vendedor o admin | Borra el anuncio con sus fotos y ofertas |

Filtros opcionales de `GET /api/anuncios`: `plataformaId`, `modeloId`, `tipo` (`CONSOLA`, `JUEGO`, `ACCESORIO`), `conservacion` (`SIN_ABRIR`, `COMO_NUEVO`, `MUY_BUENO`, `BUENO`, `ACEPTABLE`, `PARA_PIEZAS`), `precioMin`, `precioMax`, `texto`, que busca en el título, y `vendedorId`, para ver los anuncios activos de un usuario en su perfil público.

Al publicar o editar una consola se puede indicar su `modeloId`, que tiene que ser de la misma plataforma. En un juego o un accesorio la API lo rechaza con un 400.

### Fotos

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| POST | `/api/anuncios/{id}/fotos` | Vendedor | Sube una foto (`multipart/form-data`, campo `archivo`). JPG, PNG o WEBP, hasta 5 MB y 5 fotos por anuncio |
| GET | `/api/fotos/{id}` | Pública | Descarga la foto |
| DELETE | `/api/fotos/{id}` | Vendedor o admin | Borra la foto |

Cada anuncio trae sus fotos en el campo `fotos`, ordenadas por `posicion` y con una `url` relativa, como `/api/fotos/3`. La app le pone delante la dirección del servidor.

### Ofertas

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| POST | `/api/anuncios/{id}/ofertas` | Token | Hace una oferta (`{"importe": 40.00}`) |
| GET | `/api/ofertas/enviadas` | Token | Ofertas que he hecho |
| GET | `/api/ofertas/recibidas` | Token | Ofertas recibidas en mis anuncios |
| POST | `/api/ofertas/{id}/aceptar` | Quien tenga que responder | Acepta la oferta: el vendedor si está `PENDIENTE`, o el comprador si está en `CONTRAOFERTA` (entonces el precio acordado es el de la contraoferta) |
| POST | `/api/ofertas/{id}/rechazar` | Quien tenga que responder | Rechaza la oferta o la contraoferta, con la misma regla |
| POST | `/api/ofertas/{id}/contraofertar` | Vendedor | Propone otro precio (`importe`, distinto del ofrecido) a una oferta `PENDIENTE`. La oferta pasa a `CONTRAOFERTA`, guarda el precio en `contraoferta` y le toca responder al comprador |
| POST | `/api/ofertas/{id}/cancelar` | Comprador o vendedor | Cancela una reserva (oferta `ACEPTADA`) con un `motivo` opcional (hasta 300 caracteres). La oferta pasa a `CANCELADA`, el anuncio vuelve a `DISPONIBLE` (si no está vendido), queda un aviso `OFERTA_CANCELADA` en el chat y a la otra parte le llega un aviso `RESERVA_CANCELADA` |
| GET | `/api/avisos` | Token | Mis últimos 50 avisos: reservas canceladas (`RESERVA_CANCELADA`, con el motivo en `detalle`), anuncios nuevos de mi lista de deseos (`DESEO_EN_VENTA`, con el precio en `detalle`) y reportes míos cerrados (`REPORTE_RESUELTO` y `REPORTE_DESCARTADO`), y favoritos que cambian de precio (`PRECIO_FAVORITO`, con el precio de antes y el de ahora en `detalle`: `"50.00;45.00"`). Al publicar un anuncio, la API avisa sola a quien desea ese producto, y al cambiarle el precio, a quien lo tiene en favoritos |
| POST | `/api/avisos/leidos` | Token | Marca todos mis avisos como leídos |
| GET | `/api/notificaciones` | Token | Lo que tengo pendiente: `mensajesNoLeidos`, `ofertasPorResponder`, `contraofertas`, `solicitudesAmistad` y `avisosNoLeidos`. La app lo pide cada 15 segundos para los números del menú, y en Android cada 15 minutos en segundo plano para avisar con notificaciones |

Cada oferta indica su `origen` (`ANUNCIO` o `BIBLIOTECA`), su `titulo` y el `anuncioId` o el `elementoBibliotecaId`, según corresponda. `precioAnuncio` y `estadoAnuncio` solo vienen en las ofertas de anuncio.

**Reglas de las ofertas:**

- No se puede ofertar en un anuncio propio ni en uno que no esté disponible.
- Cada comprador puede tener una sola oferta pendiente por anuncio.
- Al aceptar una oferta, el anuncio pasa a `RESERVADO` y el resto de ofertas pendientes de ese anuncio se rechazan.
- Las ofertas nunca incluyen el email de nadie: comprador y vendedor se ponen de acuerdo por el chat. Cada oferta hecha, aceptada o rechazada (también las rechazadas automáticamente al aceptar otra) se añade como mensaje en su conversación. Los pagos quedan fuera del proyecto.

### Biblioteca personal

Lo que cada usuario tiene en su colección, esté o no a la venta. Cualquiera puede ver la biblioteca de otro; solo el dueño la modifica.

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| GET | `/api/usuarios/{id}` | Pública | Perfil público: nombre, ciudad, número de objetos, valoración media, número de valoraciones y si acepta ofertas de biblioteca |
| GET | `/api/usuarios/{id}/biblioteca` | Pública | Biblioteca de un usuario |
| GET | `/api/usuarios/{id}/valoraciones` | Pública | Valoraciones de su biblioteca, de la más reciente a la más antigua |
| PUT | `/api/usuarios/{id}/valoraciones` | Token | Crea o cambia mi valoración (`{"puntuacion": 4, "comentario": "..."}`). No se puede valorar la biblioteca propia |
| GET / POST | `/api/usuarios/me/biblioteca` | Token | Ver mi biblioteca y añadir un objeto (`titulo`, `tipo`, `plataformaId`, `conservacion`, `incluyeCaja`, `incluyeManual`, `comentario`) |
| PUT / DELETE | `/api/usuarios/me/biblioteca/{id}` | Dueño | Editar o quitar un objeto (con su foto y sus ofertas) |
| POST | `/api/usuarios/me/biblioteca/{id}/foto` | Dueño | Subir o cambiar la foto del objeto (`multipart/form-data`, campo `archivo`) |
| GET | `/api/biblioteca/{id}/foto` | Pública | Descargar la foto del objeto |
| POST | `/api/biblioteca/{id}/ofertas` | Token | Hacer una oferta sobre un objeto (`{"importe": 40.00}`) |

**Reglas de la biblioteca:**

- Las ofertas sobre un objeto siguen las mismas reglas que las de anuncio, con dos diferencias. Si el dueño tiene desactivadas las ofertas de biblioteca, se rechazan con 409, el mensaje "Este usuario no acepta ofertas sobre su biblioteca" y `errores.biblioteca = "no_acepta_ofertas"`. Y aceptarla no cambia el estado de nada: solo se avisa por el chat.
- Desactivar las ofertas de biblioteca bloquea solo las nuevas. Las pendientes se pueden seguir aceptando o rechazando.
- La valoración media se calcula con una consulta y no se guarda en ninguna columna.

### Reseñas y lista de deseos

| Método | Ruta | Acceso | Qué hace |
| --- | --- | --- | --- |
| GET | `/api/resenas?soloAmigos=` | Token | Feed: las últimas 50 reseñas de todos, o solo las de mis amigos con `soloAmigos=true` |
| GET | `/api/usuarios/{id}/resenas` | Pública | Reseñas de un usuario, la más reciente primero |
| PUT | `/api/usuarios/me/resenas` | Token | Reseñar un juego (`titulo`, `tipo`, `plataformaId`, `puntuacion` de 1 a 10 en medias estrellas y `texto` opcional). Si ya lo había reseñado, se cambia la reseña |
| DELETE | `/api/usuarios/me/resenas/{id}` | Token | Borrar una reseña mía |
| GET | `/api/usuarios/{id}/deseos` | Pública | Lista de deseos de un usuario, con cuántos anuncios de cada juego hay a la venta (`anunciosDisponibles`) |
| POST | `/api/usuarios/me/deseos` | Token | Añadir un juego a mi lista de deseos (`titulo`, `tipo`, `plataformaId`). No se puede repetir (409) |
| DELETE | `/api/usuarios/me/deseos/{id}` | Token | Quitar un juego de mi lista de deseos |
| GET | `/api/usuarios/me/favoritos` | Token | Mis favoritos, el último guardado primero: cada uno con el `anuncio` como está ahora, el `precioGuardado` (el que tenía al guardarlo) y la `fecha` |
| PUT | `/api/usuarios/me/favoritos/{anuncioId}` | Token | Guardar un anuncio en favoritos, con su precio de ahora. Guardarlo dos veces no hace nada; si el anuncio no existe, 404 |
| DELETE | `/api/usuarios/me/favoritos/{anuncioId}` | Token | Quitar un anuncio de favoritos. Quitar uno que no está no da error |
| GET | `/api/catalogo/juegos?texto=&plataformaId=` | Pública | Buscador del catálogo de juegos físicos: por título o código de serie (al menos dos letras), primero los que empiezan por el texto. Como mucho 20. Cada juego trae su `region` y su `caratulaUrl` (null si no tiene). Al publicar o editar un anuncio, un objeto de la biblioteca o un deseo se puede mandar el `juegoId` elegido: entonces el título y la plataforma son los del juego, y la respuesta trae `juego` |
| GET | `/api/catalogo/juegos/{id}` | Pública | Un juego del catálogo |
| GET | `/api/catalogo/juegos/{id}/caratula` | Pública | Su carátula en JPG, leída de la base de datos, con caché de 30 días. 404 si no tiene |
| POST | `/api/catalogo/juegos/{id}/caratula` | Token | Mandar una portada (multipart, campo `archivo`, JPG o PNG) para un juego que no tiene. Se reduce a JPG de 300 px y queda pendiente hasta que un administrador la revisa en la app de gestión (202). 409 si el juego ya tiene carátula o si ya hay una pendiente del mismo usuario (`errores.portada = pendiente`); 429 a partir de 5 al día |
| PUT | `/api/usuarios/me/biblioteca/{id}/destacado` | Token | Marcar o desmarcar un objeto de mi biblioteca como juego favorito (`destacado`). Como mucho 4 (409); los favoritos salen los primeros en la biblioteca |
| GET | `/api/resenas/{id}` | Pública | Una reseña sola (la que se ve encima de sus comentarios) |
| PUT | `/api/resenas/{id}/me-gusta` | Token | Dar "me gusta" a una reseña. Darlo dos veces no hace nada. Devuelve `meGustas` y `meGustaAMi` |
| DELETE | `/api/resenas/{id}/me-gusta` | Token | Quitar mi "me gusta" |
| GET | `/api/resenas/{id}/comentarios` | Pública | Comentarios de una reseña, del más antiguo al más nuevo |
| POST | `/api/resenas/{id}/comentarios` | Token | Comentar una reseña (`texto`, de 1 a 500 caracteres) |
| DELETE | `/api/comentarios/{id}` | Token | Borrar un comentario. Puede hacerlo quien lo escribió o el autor de la reseña (si no, 403) |

El perfil público (`GET /api/usuarios/{id}`) incluye también `numeroResenas` y `numeroDeseos`. Cada reseña lleva `meGustas`, `numeroComentarios` y `meGustaAMi` (si quien la pide le ha dado "me gusta"; sin token, siempre `false`). Los "me gusta" y los comentarios de toda una lista se cuentan con una sola consulta, no con una por reseña.

### Reportes

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| POST | `/api/reportes` | Token | Crea un reporte (multipart): la parte `reporte` en JSON (`tipo` ANUNCIO, USUARIO o APP; `anuncioId` o `usuarioId` según el tipo; `categoria`; `asunto`, hasta 100; `descripcion`, hasta 1000 y obligatoria con `OTRO`) y hasta 3 partes `fotos`. Cada tipo admite solo sus motivos (400 con `errores.categoria = "no_valida"`). No se puede reportar un anuncio propio ni a uno mismo. Como mucho 5 al día (429, `app.reportes.maximo-diario`). Envía un resumen al correo de soporte; si no sale, el reporte se guarda igual |
| GET | `/api/reportes/mios` | Token | Mis reportes con su estado (ABIERTO, EN_REVISION, RESUELTO o DESCARTADO), sin la nota interna del administrador |

Los reportes se revisan en el panel de escritorio. Al cerrarlos como resueltos o descartados, el panel crea un aviso `REPORTE_RESUELTO` o `REPORTE_DESCARTADO` para su autor, con el asunto en `titulo`.

### Actualizaciones de la app

| Método | Ruta | Acceso | Qué hace |
| --- | --- | --- | --- |
| GET | `/api/actualizacion` | Token | Última versión de la app publicada en GitHub (`versionCode`, `versionName`, `notas`, `tamano`). 204 si no hay ninguna o si no está configurado `GITHUB_TOKEN` |
| GET | `/api/actualizacion/apk` | Token | Descarga el APK de esa versión. La API lo va pasando al móvil a medida que llega de GitHub |
| GET | `/api/actualizacion/escritorio` | Token | Descarga el instalador de Windows de la versión de escritorio. La última versión para el escritorio se pide con `GET /api/actualizacion?plataforma=escritorio` (sin el parámetro, Android) |

La acción `.github/workflows/apk.yml` compila el APK firmado en cada cambio de la app en `main` y lo publica como versión del repositorio, con la etiqueta `apk-<versionCode>`. Como el repositorio es privado, el móvil no puede descargarlo: la API lo pide a GitHub con un **token de solo lectura** que está solo en el servidor (`GITHUB_TOKEN`). La API guarda la última versión en memoria 10 minutos para no preguntar a GitHub en cada petición.

### Amigos

Todo necesita token.

| Método | Ruta | Qué hace |
| --- | --- | --- |
| GET | `/api/amigos` | Mis amigos, por orden alfabético |
| GET | `/api/amigos/solicitudes` | Solicitudes de amistad que me han enviado y no he respondido |
| GET | `/api/amigos/relacion/{usuarioId}` | Qué relación tengo con ese usuario: `NINGUNA`, `SOLICITUD_ENVIADA`, `SOLICITUD_RECIBIDA` o `AMIGOS` (con el `solicitudId` si hay una pendiente) |
| POST | `/api/amigos/{usuarioId}` | Enviar una solicitud. Si ese usuario ya me había enviado una, se acepta la suya y pasamos a ser amigos |
| POST | `/api/amigos/solicitudes/{id}/aceptar` | Aceptar una solicitud recibida. Solo quien la recibe |
| DELETE | `/api/amigos/solicitudes/{id}` | Rechazar una solicitud recibida (se borra, y se puede volver a enviar) |
| DELETE | `/api/amigos/{usuarioId}` | Dejar de ser amigos, o cancelar una solicitud que he enviado |

### Chat

Todo necesita token. Cada pareja de usuarios tiene una sola conversación, y solo sus dos participantes pueden leerla o escribir en ella (si no, 403).

| Método | Ruta | Qué hace |
| --- | --- | --- |
| GET | `/api/conversaciones` | Mis conversaciones, la más reciente primero, con el último mensaje y cuántos me quedan por leer |
| POST | `/api/conversaciones` | Abrir la conversación con un usuario (`usuarioId`). Si no existe, se crea |
| GET | `/api/conversaciones/{id}/mensajes?desdeId=` | Mensajes posteriores a `desdeId` (0 o sin indicar: todos). Los del otro usuario quedan como leídos |
| POST | `/api/conversaciones/{id}/mensajes` | Enviar un mensaje (`texto`, de 1 a 1000 caracteres) |

Cada mensaje tiene un `tipo`: `TEXTO` (lo escribe un usuario) u `OFERTA`, `CONTRAOFERTA`, `OFERTA_ACEPTADA` y `OFERTA_RECHAZADA` (los añade la API al hacer, aceptar o rechazar una oferta). Los avisos de oferta llevan en `oferta` la oferta con su estado actual, y la app la muestra como una tarjeta con los botones de aceptar y rechazar para el vendedor. En `texto` va el importe, por si la oferta se borra junto con su anuncio. En la lista de conversaciones, `tipoUltimoMensaje` indica si el último mensaje es un aviso de oferta.

La app no tiene una conexión abierta con el servidor: mientras el chat está en pantalla, pide cada pocos segundos los mensajes posteriores al último que tiene (`desdeId`). Es más sencillo que los WebSockets y suficiente para un chat entre particulares.

## Seguridad

- **Contraseñas** guardadas solo como hash BCrypt, de al menos 8 caracteres con letras y números. El login responde lo mismo si falla el email o la contraseña, para no revelar qué cuentas existen. Los fallos quedan en el log del servidor.
- **Límite de intentos:** tras 5 contraseñas incorrectas seguidas para el mismo email, su login queda bloqueado 15 minutos (429). Frena los ataques de fuerza bruta. Los contadores están en memoria y empiezan de cero al reiniciar la API.
- **Tokens JWT** firmados con la clave de `JWT_SECRET` (mínimo 32 caracteres), que caducan a las 72 horas. Al cerrar sesión (`POST /api/auth/logout`) se guarda la hora en `usuario.tokens_validos_desde`, y los tokens emitidos antes dejan de valer: si alguien hubiera copiado uno, ya no le sirve. Un usuario bloqueado pierde el acceso al momento.
- **Permisos en el servidor:** cada servicio comprueba que el usuario puede hacer lo que pide (sus anuncios, sus ofertas, sus conversaciones...). La app nunca es la que decide.
- **Fotos:** solo JPG, PNG o WEBP de hasta 5 MB. Además del tipo declarado se comprueban los primeros bytes del archivo, se guardan con un nombre aleatorio y no se puede leer nada fuera de la carpeta de fotos.
- **Datos privados:** la API nunca envía el email de otro usuario (solo el propio, en el perfil), y los mensajes del chat solo los ven sus dos participantes.
- **Sin secretos en el repositorio:** contraseñas y claves solo en `api/config/` (ignorada por Git) o en variables de entorno.
- **En el móvil**, el token y la contraseña de la conexión no se guardan en la base de datos de la app, sino cifrados: en Android con una clave del Android Keystore y en iOS en el llavero (Keychain). La app tampoco se incluye en las copias de seguridad de Android.

Al montar el servidor conviene además:

- **Usar un usuario de MySQL propio** para la API, con permisos solo sobre `game_trader`, en lugar de `root`:

  ```sql
  CREATE USER 'gametrader'@'localhost' IDENTIFIED BY 'una-contraseña-larga';
  GRANT SELECT, INSERT, UPDATE, DELETE ON game_trader.* TO 'gametrader'@'localhost';
  ```

- **No abrir el puerto 8080 a internet sin HTTPS.** En la red local la API habla HTTP. Para publicarla en internet hay que activar HTTPS con un certificado de verdad (por ejemplo, de Let's Encrypt, convertido a PKCS12) y las variables `SSL_ACTIVADO`, `SSL_ALMACEN` y `SSL_CONTRASENA`. La app no deja usar una dirección `http://` fuera de la red local.

## Errores

Todos los errores tienen el mismo formato, con un mensaje que la app puede mostrar tal cual:

```json
{
  "estado": 400,
  "mensaje": "Hay datos no válidos",
  "errores": { "precio": "El precio debe ser mayor que 0" }
}
```

| Código | Cuándo |
| --- | --- |
| 400 | Datos no válidos o petición mal formada |
| 401 | Falta el token, ha caducado o el login es incorrecto |
| 403 | La acción no está permitida, por ejemplo editar el anuncio de otro, o la cuenta está bloqueada |
| 404 | El anuncio, la oferta o la foto no existen |
| 409 | Conflicto con el estado actual, por ejemplo ofertar en un anuncio reservado |
| 413 | La foto supera los 5 MB |
| 429 | Demasiados intentos de login fallidos con ese email: hay que esperar 15 minutos |

## Ejemplos con curl

Desde Git Bash. En PowerShell, usa `curl.exe` en lugar de `curl`.

```bash
# Iniciar sesión con un usuario de prueba y guardar el token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"laura@test.com","contrasena":"1234"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

# Catálogo filtrado: juegos de Nintendo 64 por menos de 50 €
curl "http://localhost:8080/api/anuncios?plataformaId=3&tipo=JUEGO&precioMax=50"

# Publicar un anuncio
curl -X POST http://localhost:8080/api/anuncios \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"titulo":"Super Mario Bros. 3","tipo":"JUEGO","plataformaId":1,"precio":40,"conservacion":"BUENO","incluyeCaja":false,"incluyeManual":true}'

# Subir una foto al anuncio 9
curl -X POST http://localhost:8080/api/anuncios/9/fotos \
  -H "Authorization: Bearer $TOKEN" -F "archivo=@foto.jpg"

# Ofertas recibidas en mis anuncios
curl http://localhost:8080/api/ofertas/recibidas -H "Authorization: Bearer $TOKEN"
```
