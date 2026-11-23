# Changelog

Cambios de cada versión de Game Trader. Las fechas son las de la etiqueta en Git.

## [1.4.0] - 2026-11-23

"El Discogs de los videojuegos retro": un catálogo común de juegos físicos, la colección de cada uno sobre ese catálogo y un mercado que habla de región y completitud.

### Catálogo de juegos

- **Unos 57.000 juegos físicos** de 19 plataformas (de NES a PS3 y Xbox 360), sacados de las listas de No-Intro (cartuchos) y Redump (discos), con su región, su código de serie y su carátula. Se importan desde la app de gestión y se guardan en la base de datos; la app pide cada carátula solo cuando la necesita.
- Anuncios, biblioteca, reseñas y lista de deseos pueden **enlazar un juego del catálogo**: se rellenan solos el título, la plataforma y la región, y sale su carátula.
- **Al reseñar y al añadir a la biblioteca, el juego se elige en su propio campo**, con un buscador que enseña la carátula de cada resultado y avisa si no está en el catálogo (entonces se escribe el título a mano).
- **Portadas de los usuarios:** si un juego no tiene carátula, cualquiera puede subir una (de la galería o con la cámara). La revisa un administrador en la app de gestión (aprobar, rechazar o sustituir) y al usuario le llega un aviso con el resultado.

### Ficha retro

- **Región** (PAL España, PAL, NTSC-U, NTSC-J u otra) e **insertos** (folletos, pósteres...) en anuncios y objetos de biblioteca.
- **Etiqueta de completitud** en cada copia: Suelto, Con caja, Completo (CIB) o Precintado. Se ve en las tarjetas y en el detalle.
- **Filtros nuevos** en Inicio: región y completitud.

### Lista de deseos con condiciones

- Cada deseo puede pedir una **región**, una **completitud mínima** y un **precio máximo**. Solo cuentan y avisan los anuncios que las cumplen (quien pide PAL acepta también la PAL española).
- **Aviso nuevo, "Alguien lo tiene":** cuando alguien añade a su biblioteca algo de tu lista de deseos y acepta ofertas. Al tocarlo se abre su biblioteca.

### Interfaz neumórfica

- **Todo en relieve:** el fondo, las tarjetas y los menús son del mismo tono y se distinguen por su luz y su sombra. Botones, chips, pestañas e interruptor salen del fondo; los campos de texto, el buscador y los avisos son huecos hundidos. El menú lateral del ordenador y el menú del móvil, también.
- **Animaciones:** lo que se pulsa se hunde con un muelle, la sección activa del menú y las pestañas se deslizan, y las tarjetas de Inicio y Favoritos entran escalonadas.
- Los textos mantienen el **contraste mínimo de accesibilidad** (4,5:1) en claro y en oscuro, comprobado con pruebas.

### App de gestión

- Sección **Portadas** para revisar las que suben los usuarios.
- **Importar el catálogo** desde las listas de libretro (`gradlew importarCatalogo`).
- Las tablas **se recargan solas** cada 30 segundos mientras no se está trabajando en ellas.
- Corregido un cierre de la app al cambiar de pantalla (apagar o conectar un monitor).

### Base de datos

- Migraciones `1.4.0` (catálogo), `1.4.1` (portadas y reseñas enlazadas), `1.4.2` (ficha retro) y `1.4.3` (condiciones de los deseos). Las copias de seguridad se guardan en `D:\GameTrader\Copias` si existe el disco D.

## [1.3.1] - 2026-11-18

### Favoritos en tu cuenta

- **Los mismos favoritos en el móvil y en el ordenador:** se guardan en el servidor, no en cada dispositivo. Los que ya tenías en el móvil se suben solos a tu cuenta la primera vez que abres esta versión.
- **Aviso de cambio de precio:** si el vendedor cambia el precio de un anuncio que tienes en favoritos, te llega un aviso ("Ha bajado de precio: …, de 50,00 € a 45,00 €"), también como notificación en Android. La tarjeta del favorito dice cuánto ha bajado o subido desde que lo guardaste.

### Moverse por la app

- En el ordenador, el **menú lateral** responde también en las pantallas secundarias (un anuncio, Ajustes…) y marca solo la sección en la que estás. Dentro de Ajustes, y en lo que se abre desde Ajustes, se marca solo Ajustes.
- **Pulsar la sección en la que ya estás la abre desde el principio:** por ejemplo, el Buzón vuelve a Recibidas.
- **Sin bucles al volver atrás:** entrar varias veces en las mismas pantallas (Ajustes, un perfil y su chat…) ya no las apila.
- Cambiar el idioma ya no devuelve a Inicio en el ordenador ni en iOS.
- En el ordenador ya no sale el círculo de "deslizar para recargar" arriba: las pantallas se ponen al día solas.
- **Enviar con Enter** en el chat y en los comentarios del ordenador; Mayús+Enter baja de línea.
- Corregido un cierre de la app al fallar la carga de un perfil, una biblioteca, los amigos o los comentarios: ahora sale el error con "Reintentar".

### Instalador de Windows

- Propone instalar en **Archivos de programa** (`C:\Program Files\GameTrader`), para todo el equipo. Windows pide permiso de administrador. Si tenías una versión anterior, desinstálala una vez antes de instalar esta.

### Interfaz más fluida

- **Transiciones entre pantallas:** fundido entre secciones del menú, y las pantallas secundarias entran desde la derecha y salen por ella al volver.
- **La foto vuela al detalle:** al abrir un anuncio, su foto pasa de la tarjeta a la ficha con una animación, y vuelve al cerrarla. El detalle enseña la foto en cuanto se abre, mientras carga el resto.
- **Las tarjetas responden:** se hunden un poco al pulsarlas y, en el ordenador, se levantan, acercan la foto y ponen el puntero de mano al pasar el ratón. El corazón de favoritos late al marcarlo.
- **Carga con brillo:** los esqueletos de carga tienen un brillo que los recorre, y las listas (anuncios, favoritos, mensajes y conversaciones) se recolocan con animación.

### Sanciones y respuestas del soporte

- **Sanciones por tiempo:** el administrador puede **bloquear** a un usuario (no puede entrar) o **dejarlo sin publicar** (entra y compra, pero no publica), durante 1 día, 3 días, 1 semana, 1 mes, los días que elija o sin fecha. Una sanción temporal se acaba sola, y cualquiera se puede quitar al momento desde el panel.
- **Cuenta atrás:** el usuario bloqueado ve en el login el motivo y cuánto le falta para volver a entrar; el que no puede publicar lo ve en Vender. Al llegar a cero, puede volver a hacerlo.
- **Avisos al sancionado:** si le retiran o le borran un anuncio, o le dejan sin publicar, le llega un aviso con el motivo.
- **Respuesta del soporte:** al cerrar un ticket se puede escribir un mensaje para quien lo reportó. Lo ve en el aviso y en *Mis reportes*.

### App de gestión

- **Ficha del anuncio:** con doble clic en Anuncios (o desde Tickets y desde el registro) se ve el anuncio como en la app: sus fotos con flechas, sus datos, su descripción y su vendedor. Desde ella se va al vendedor, se le bloquea o desbloquea, y se retira o se borra el anuncio.
- **Ficha del usuario:** sus datos, sus anuncios y su historial de moderación, con el botón de bloquear o desbloquear. Se abre desde Usuarios, desde Desbloqueos, desde Tickets y desde la ficha de un anuncio.
- **Registro de moderación:** una sección nueva con todo lo que se hace desde el panel (bloqueos, desbloqueos, anuncios retirados o borrados y tickets cerrados), quién lo hizo, cuándo y por qué. Al bloquear, retirar o borrar se pide un motivo opcional.
- La tabla de anuncios muestra el @usuario del vendedor, y se puede buscar por él.
- **Sesión de 3 días:** el panel no pide la contraseña cada vez que se abre. La sesión va cifrada con la cuenta de Windows, y deja de valer si el administrador es bloqueado o cambia la contraseña.
- **Arranca también ngrok:** *Arrancar servidor* enciende la API y la publica en internet con ngrok, y la sección Servidor muestra el estado de las dos y sus logs.
- **Aspecto nuevo**, con la paleta de la app: menú lateral oscuro, tarjetas, tablas más espaciosas y los botones principales en negro y los peligrosos en rojo.

### Ajustes

- La sección **Avanzado** (dirección, usuario y contraseña del servidor) ya no se ve en ninguna plataforma: aparece al tocar 7 veces el número de versión, que ahora sale al final de Ajustes. Si alguien tenía puesta otra dirección, la sigue viendo para poder volver a la de siempre.

### Versión para el ordenador

- **Menú lateral**, como en un programa de escritorio, en lugar del menú flotante del móvil cuando la ventana es ancha: las secciones con sus contadores, Ajustes y quién ha entrado. El contenido aprovecha el ancho.
- **Buzón en dos paneles:** a todo el ancho mientras no hay ninguna conversación abierta; al abrir una, el Buzón a la izquierda y el chat a la derecha, sin salir del Buzón.
- **Anuncios más grandes** en las cuadrículas (Inicio, Favoritos y los anuncios de un juego).
- Al pulsar en tu nombre del menú lateral se abre siempre tu perfil.
- **Barra de título** de Windows con los colores de la app (oscura en modo oscuro), en vez de la franja blanca.
- **Instalador de la mitad de tamaño** (de 149 a 73 MB), con lo mismo: lleva solo los módulos de Java que usa la app y pasa por ProGuard.

- **Game Trader para Windows:** la misma app en una ventana, con su instalador (`Game Trader-1.3.0.exe`). Lleva su propio Java, se instala sin permisos de administrador y crea accesos directos en el escritorio y en el menú Inicio.
- Al instalar, si se elige una carpeta, la app va dentro de una subcarpeta `GameTrader`; la carpeta que propone es `%LOCALAPPDATA%\GameTrader`.
- En el ordenador las fotos se eligen de los archivos (no hay botón de cámara), la sesión se guarda cifrada con el cifrado de Windows y la app se adapta al tamaño de la ventana, como en una tablet.
- A pantalla completa, el contenido va en una columna centrada de 1200 dp como mucho, en vez de estirarse de borde a borde.
- **Se actualiza sola**, como la de Android: cada cambio en `main` crea también el instalador de Windows, y la app avisa, lo descarga, lo abre y se cierra para instalar la versión nueva.
- Las fotos de los anuncios se pasan con flechas a los lados de la foto, y en el visor a pantalla completa también con las teclas ← y →.

### Emoticonos

- **Selector de emoticonos** en el chat y en los comentarios, en todas las versiones: por grupos (caras, gestos, videojuegos, animales y comida, objetos y símbolos), y se ponen donde está el cursor.
- Los textos se recortan sin partir un emoticono por la mitad al llegar al máximo, y la inicial del avatar puede ser un emoticono.

### Arreglos

- El campo de escribir del chat y de los comentarios ya no tiene una franja rectangular detrás: la caja tiene forma de bocadillo, con su sombra, y el botón de enviar es un círculo aparte.
- La app se caía en iOS (y en el ordenador) al iniciar sesión, por la ruta de reportar, que pasaba un enum que la navegación solo sabe pasar en Android.

## [1.3.0] · 2026-11-15

Versión hecha con lo que pidió el uso real de la app con amigos: correo, reportes, panel del servidor y muchas mejoras de uso. La base de datos cambia, así que al actualizar un servidor hay que pasar antes `database/migraciones/1.3.0.sql`, que la cambia sin perder datos (ver `database/README.md`).

### Panel de escritorio

- La app de gestión es ahora un **panel** con menú lateral: **Servidor** (piloto verde o rojo, arrancar y parar la API y ver su log), **Tickets** (los reportes con filtros, fotos, cambio de estado con nota interna, bloquear al usuario y retirar el anuncio) y **Administración** (usuarios, anuncios e informes, como antes).
- La tabla de usuarios enseña el @usuario y se puede buscar por él.
- **Programa de Windows:** `./gradlew exe` (en `admin`) crea el panel como `Game Trader Gestion.exe`, con su icono y su propio Java, para abrirlo desde un acceso directo en el escritorio.
- **Peticiones de desbloqueo:** quien tiene la cuenta bloqueada lo ve al intentar entrar y puede pedir que la revisen, con un mensaje. El panel tiene una sección **Desbloqueos** para desbloquearle o rechazarla con una respuesta, que el usuario ve al volver a intentarlo. Al soporte le llega un correo con cada petición.
- Arreglado: en el detalle de un anuncio, el corazón y el botón de reportar salían amontonados a la izquierda y sin título. Reportar va ahora en el menú "⋮".

### Reportes

- **Reportar** un anuncio o un usuario con la bandera de arriba, o un problema de la app desde Perfil > Mis reportes: motivo según lo que se reporta, asunto, descripción (obligatoria con «Otro») y hasta 3 fotos. Como mucho 5 al día.
- **Mis reportes** en el Perfil, con su estado (abierto, en revisión, resuelto o descartado), y un aviso cuando se cierran.
- Cada reporte nuevo llega al correo de soporte con su resumen.

### Arreglos

- Los correos tardaban unos 18 segundos en salir y el móvil daba error al registrarse aunque el código llegase. Ahora tardan 2 o 3.
- Si el registro se cortaba, al volver a intentarlo decía que el email ya existía. Ahora se puede repetir y se llega a la pantalla del código.

### Fotos

- **Girar las fotos** antes de subirlas, por si la cámara las guarda de lado: con la flecha de cada foto nueva en los anuncios y en la biblioteca, y con **Girar** en la vista previa de la foto de perfil.

### Correo

- **Cambiar el email** desde Ajustes > Cuenta: se pide con la contraseña, llega un código al email nuevo y la cuenta no cambia hasta escribirlo. Al email antiguo le llega un aviso. El código caduca a los 15 minutos, admite 5 fallos y se puede pedir otro cada minuto.
- **Correo configurable:** el servidor SMTP, la cuenta, el remitente y el buzón de soporte se ponen en `api/.env` (plantilla en `api/.env.example`), sin contraseñas en el repositorio.
- **Mailpit** en `docker-compose.yml` para probar los correos sin enviarlos (http://localhost:8025).

### Reservas y deseos

- **Cancelar una reserva:** el comprador o el vendedor pueden cancelar una oferta aceptada, con un motivo opcional. El anuncio vuelve a estar disponible y la otra persona lo ve en el chat y en sus avisos.
- **Avisos:** nueva pantalla en el Perfil, con su contador, para las reservas canceladas y los anuncios nuevos de juegos de la lista de deseos. En Android llegan también como notificación.

### Mejoras de uso

- **Límite de caracteres** en todos los textos, con el contador "120/500" debajo, que se pone en rojo al llegar al máximo.
- **Nombre de usuario (@usuario)** único, que se pide al registrarse y se puede cambiar en Editar perfil. La app avisa mientras se escribe si ya está cogido.
- **Fotos a pantalla completa** en los anuncios y en las bibliotecas: deslizar entre fotos, pellizcar o tocar dos veces para ampliar.
- **Chat:** al tocar la foto o el nombre de arriba se abre el perfil del otro.
- **Búsquedas recientes** en el buscador (las últimas 10), con opción de quitar una o todas.
- **Desplegables con buscador:** en las plataformas y los modelos se puede escribir para filtrar.
- **Servidor caído:** un aviso distingue "sin internet" de "servidor apagado", con "Reintentar", y se quita solo cuando vuelve.

### Confirmación del email

- Al crear una cuenta llega un código de 6 cifras al email, que hay que escribir para entrar. Caduca a los 15 minutos, admite 5 fallos y se puede pedir otro cada minuto.
- Las cuentas que ya existían quedan confirmadas.
- Los correos salen de soporte.gametrader@gmail.com.

### Datos al día y reseñas desde el feed

- Las pantallas se recargan solas al volver a ellas y al volver a la app. El Buzón y los mensajes, además, en cuanto llega una oferta o un mensaje nuevo.
- Deslizar hacia abajo para recargar también en el Buzón, los mensajes y los favoritos.
- Botón "Reseñar un juego" en Inicio > Reseñas, para escribir una reseña sin ir a "Mis reseñas".

### Favoritos al día

- Los favoritos se actualizan cada vez que se abre su pestaña: precio, estado (reservado, vendido...) y foto. Antes solo se actualizaban la primera vez.
- Si un favorito cambia de precio, su tarjeta dice de cuánto a cuánto: "Bajó de 50,00 € a 40,00 €".
- En Android, el móvil avisa con una notificación cuando un favorito baja o sube de precio.

### Contraofertas y notificaciones

- **Contraofertas:** el vendedor puede responder a una oferta con otro precio, desde el chat o el Buzón. El comprador la acepta o la rechaza, y si la acepta, ese es el precio acordado.
- **Notificaciones dentro de la app:** un punto con el número de cosas pendientes en el menú de abajo (Buzón y Perfil), en las pestañas del Buzón (mensajes sin leer, ofertas por responder y contraofertas) y en "Amigos" (solicitudes).
- **Avisos del móvil (Android):** cada 15 minutos la app mira si hay mensajes, ofertas, contraofertas o solicitudes de amistad nuevas, y avisa con una notificación del sistema. La primera vez pide permiso para enviar notificaciones.

### Foto de perfil

- Cada usuario puede poner una foto de perfil en **Perfil > Editar perfil**, desde la galería o la cámara, y quitarla. Se ve en el perfil, en los anuncios, en el chat y en la lista de amigos; quien no tiene foto sigue mostrando la inicial de su nombre.
- En mi perfil se ven ahora las valoraciones de mi biblioteca con sus comentarios, igual que en el perfil público, y junto a cada valoración la foto de quien la hizo.
- Al tocar una valoración se abre el perfil de quien la hizo.
- Al tocar la foto de perfil de cualquier usuario se abre a pantalla completa, y se puede ampliar pellizcando o tocando dos veces.

### Cuenta

- Se puede cambiar la contraseña en **Ajustes > Cuenta**. Al cambiarla, se cierra la sesión en los demás dispositivos.

### Servidor en internet

- La app se conecta por defecto a la API publicada con ngrok, así que funciona desde cualquier red sin configurar nada.

### Ofertas en el chat

- Las ofertas se gestionan en el chat, como en Vinted: al hacer una oferta le llega al vendedor como una tarjeta en la conversación, y la puede aceptar o rechazar desde ahí. La respuesta también aparece en el chat.
- Ya no se muestra nunca el email de otro usuario. En el Buzón, cada oferta tiene un botón "Ir al chat" en lugar del email.
- En la lista de conversaciones, los avisos se leen como "Oferta de 50,00 €", "Oferta de 50,00 € aceptada"...

## [1.2.0] · 2026-11-13

### App de gestión de escritorio

- Nueva app para el administrador, hecha con Java Swing y conectada por JDBC a la misma base de datos que la API. Solo entran los usuarios con rol de administrador.
- **Usuarios:** buscarlos, ver cuántos anuncios tienen y bloquearlos o desbloquearlos. Al bloquear a alguien, pierde el acceso al momento.
- **Anuncios:** buscarlos, filtrarlos por estado y borrarlos con sus fotos y sus ofertas.
- **Informes en PDF** con JasperReports: usuarios registrados, anuncios por plataforma y ventas.
- En castellano y en gallego, igual que la app móvil.

### Servidor

- Scripts para guardar en un solo `.zip` la base de datos y las fotos (`exportar-datos.ps1`) y para restaurarlo en otro ordenador (`importar-datos.ps1`).
- Guía paso a paso para mover el servidor a otro ordenador (`docs/guia-mover-servidor.md`).

## [1.1.0] · 2026-11-13

### Catálogo y anuncios

- Catálogo completo de unas 50 plataformas (consolas de Nintendo, Sega, Sony, Microsoft, Atari, SNK, NEC y otras, y ordenadores clásicos), más la opción "Otra" para lo que no está en la lista.
- Modelos o versiones de cada consola (Fat, Slim, Lite, XL...). Al anunciar una consola se puede indicar su modelo, el detalle lo muestra y el catálogo se puede filtrar por él.
- Los filtros del catálogo y las plataformas de los formularios se eligen en desplegables.

### Amigos y chat

- Sistema de amigos: enviar, aceptar y rechazar solicitudes desde el perfil público, y una pantalla "Amigos" en el perfil.
- Chat entre usuarios: se abre desde un anuncio ("Enviar mensaje" al vendedor), desde un perfil o desde la lista de amigos. Las conversaciones están en la nueva pestaña "Mensajes" del Buzón, con los mensajes sin leer.

### Reseñas, lista de deseos y juegos favoritos

- Reseñas de juegos de media a 5 estrellas, con un texto opcional. Se escriben, se cambian y se borran desde "Mis reseñas", en el perfil.
- Feed de reseñas en una nueva pestaña de Inicio, con las últimas de todos o solo de mis amigos.
- Lista de deseos: los juegos que busco, con cuántos anuncios de cada uno hay a la venta y un botón para verlos.
- Hasta 4 juegos favoritos destacados arriba de la biblioteca.
- "Me gusta" y comentarios en las reseñas. Un comentario lo puede borrar quien lo escribió o el autor de la reseña.
- La biblioteca de cada usuario se ve en su propia pantalla. El perfil público tiene botones para su biblioteca, sus reseñas y su lista de deseos.

### Actualizaciones y rendimiento

- La app Android se actualiza sola: al abrirla avisa si hay una versión nueva en GitHub y la instala. También se puede buscar en Ajustes > Actualizaciones.
- El APK de la versión release pasa de 21,5 MB a 7,7 MB (R8).
- Las respuestas de la API van comprimidas con gzip: unas cinco veces menos datos por la wifi.
- Se quita la pestaña Bibliotecas de Inicio: las bibliotecas se ven desde el perfil de cada usuario.

### Diseño

- Letra Nunito, redondeada y cercana, incluida en la app.
- Tarjetas de anuncio más pequeñas (dos por fila en el móvil y todas las que quepan en horizontal o en tablet), con esquinas redondeadas y sombra suave. El buscador es una cápsula rellena.
- Todas las pantallas ocupan el ancho completo, también en tablet.
- La conexión con el servidor pasa a Ajustes > Avanzado, y se quita el botón de probar la conexión.

### Correcciones

- Plurales correctos ("1 valoración", "1 objeto").
- El campo de comentario al valorar una biblioteca tiene su propio texto.
- Con la letra del sistema muy grande, la etiqueta del menú flotante y los botones del Buzón ya no se cortan.

### Seguridad

- Tras 5 contraseñas incorrectas seguidas para el mismo email, su login queda bloqueado 15 minutos.
- Las fotos se comprueban por su contenido, no solo por el tipo que declara quien las sube.
- La app ya no se incluye en las copias de seguridad de Android, que guardarían la sesión.

## [1.0.0] · 2026-11-11

Primera versión completa: app para Android (y preparada para iOS), API REST y base de datos.

### Cuenta y perfil

- Registro e inicio de sesión contra la API, con validación en la app y en la API. El mismo mensaje si falla el email o la contraseña, y aviso de cuenta bloqueada.
- Sesión que se mantiene al cerrar la app. Si el token caduca o el usuario es bloqueado, vuelve al login con un aviso.
- Cerrar sesión con confirmación, que borra la sesión y los favoritos del móvil.
- Editar el nombre y la ciudad.

### Catálogo y anuncios

- Catálogo de anuncios disponibles y reservados, del más reciente al más antiguo, con pull-to-refresh.
- Búsqueda por texto y filtros combinables de plataforma, tipo, conservación y precio, que se guardan en el móvil.
- Detalle con fotos deslizables, todos los datos y el vendedor, que lleva a su perfil público.
- Favoritos guardados en el móvil (Room), desde la tarjeta y desde el detalle.
- Publicar y editar anuncios con hasta 5 fotos de la galería o la cámara. El título sugiere productos existentes.
- "Mis anuncios": cambiar el estado (disponible, reservado, vendido o retirado) y borrar con confirmación.

### Ofertas

- Hacer una oferta desde el detalle, con el importe validado.
- Buzón con ofertas recibidas y enviadas, su estado y su origen (anuncio o biblioteca).
- Aceptar y rechazar ofertas. Al aceptar, el anuncio pasa a reservado, se rechazan las demás y suena un aviso.
- En una oferta aceptada, los dos usuarios ven el email del otro y pueden copiarlo o escribirle.

### Biblioteca personal

- "Mi biblioteca": añadir, editar y quitar objetos de la colección, con una foto cada uno. "Poner a la venta" abre Vender con los datos ya rellenados.
- Perfil público con la valoración media, la biblioteca, los anuncios activos y las valoraciones recibidas.
- Valorar bibliotecas de 1 a 5 estrellas, con un comentario opcional.
- "Descubrir bibliotecas" en Inicio, con las mejor valoradas primero y un buscador por juego o plataforma.
- Ofertas sobre objetos de la biblioteca, con un interruptor en Ajustes para no aceptarlas.

### Ajustes

- Idioma (castellano o gallego) y tema (claro, oscuro o el del sistema), con efecto inmediato.
- Conexión con la API configurable, con "Probar conexión".

### Diseño y calidad

- Menú flotante de cristal con desenfoque. Diseño sobrio en blanco, negro y grises.
- Diseño adaptable: el catálogo pasa a cuadrícula en horizontal y en tablet, y el detalle a dos columnas.
- Estados de carga, vacío y error con "Reintentar" en cada pantalla. Sin conexión, la app no se cierra.
- Textos que crecen con el tamaño de letra del sistema y zonas táctiles de al menos 48 dp.

### API y servidor

- API REST con JWT, contraseñas con BCrypt, permisos comprobados en el servidor y un formato de error único.
- `GET /api/version` devuelve la versión.
- Un solo `.jar` (`gametrader-api-1.0.0.jar`) que arranca solo con variables de entorno y escucha en la red local.
- Script que restaura la base de datos y las fotos de la demo en un paso.
