# Diario de desarrollo · Game Trader

Una entrada por fase: qué se hizo, qué se decidió (y qué alternativa se descartó) y qué problemas salieron. Sirve de base para la memoria y para preparar la defensa.

---

## Fase 1 · Base de datos renombrada y API compilando

**Rama:** `feature/fase-1-base-datos` · **Fecha:** 10/11/2026

### Qué se hizo

- **Base de datos.** Renombrados según el apartado 5.2 de la especificación: `password_hash` → `contrasena_hash`, `anio` → `anio_lanzamiento`, `estado_conservacion` → `conservacion` y la tabla `imagen_anuncio` → `foto` (con `ruta` → `archivo` y `orden` → `posicion`). Comentario encima de cada tabla. `schema.sql` y `datos_prueba.sql` se ejecutan sin errores y se pueden repetir.
- **API adaptada.** Entidades, DTO, repositorios, servicios y rutas con los nombres nuevos: `/api/imagenes` → `/api/fotos`, `estadoConservacion` → `conservacion` y, en el JSON de login y registro, `password` → `contrasena`.
- **Primera compilación de la API.** Compila sin avisos y pasan las 4 pruebas de JWT.
- **Probada contra MySQL** con un guion de 60 comprobaciones con `curl`: catálogo y filtros, login y registro, permisos de anuncios y fotos, subida y descarga de fotos, reglas de las ofertas, cambio de estado, borrado y usuario bloqueado. Todas correctas.
- **Documentación:** `database/README.md` nuevo y `api/README.md` actualizado.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| La clave JWT sale de `application.yml` y va en `api/config/application.yml` o en `JWT_SECRET`, sin valor por defecto | Dejar una clave "de desarrollo" en el repositorio | Con una clave pública, cualquiera podría fabricar tokens válidos. Sin valor por defecto, si falta la clave la API no arranca y lo dice |
| `password` pasa a `contrasena` en el JSON | Mantener `password` | Todo el proyecto va en español. La app aún no usaba la API, así que no rompía nada |
| La variable de entorno `IMAGENES_DIR` pasa a `FOTOS_DIR` | Mantener `IMAGENES_DIR`, como decía la especificación | Que coincida con `app.fotos.directorio` y con la tabla `foto`: todo el proyecto habla de fotos, no de imágenes |
| Gradle 9.1.0 en el wrapper | Instalar un JDK 17 o 21 aparte | El JDK instalado y el de Android Studio son Java 25, y Gradle 8.14 no funciona con él. Subir el wrapper es cambiar una línea |
| La biblioteca (tablas nuevas) se deja para la fase 7 | Crear ya todas las tablas | Así lo marca la especificación: primero lo obligatorio de la plantilla |
| Errores de seguridad (401, 403 y URL mal formada) con el mismo JSON que el resto, escritos por `EscritorErrores` | La respuesta vacía de Spring Security | La app tiene que poder mostrar siempre un mensaje claro |
| Usuario bloqueado con token válido → **403** "Tu cuenta está bloqueada" | 401, como antes | Con 401 la app no puede distinguir "estás bloqueado" de "tu sesión ha caducado" |

### Problemas y cómo se resolvieron

- **`SecurityConfig.kt` no estaba en GitHub.** La regla `config/` de `api/.gitignore`, pensada para la carpeta de la contraseña, también ignoraba el paquete `config` del código. Quien clonara el repositorio no tenía la configuración de seguridad. Se cambió por `/config/`, que solo afecta a `api/config/`.
- **La compilación fallaba con el mensaje "25".** Era Gradle 8.14, que no reconoce Java 25. Se resolvió con Gradle 9.1.0.
- **Errores en inglés y sin cuerpo.** Las pruebas con `curl` mostraron 401 vacíos y mensajes de Spring como "No static resource". Se tradujeron a mensajes en español con el formato común.

---

## Fase 2 · App Kotlin Multiplatform y menú flotante de cristal

**Rama:** `feature/fase-2-app-multiplatform` · **Fecha:** 10/11/2026

### Qué se hizo

- **Proyecto nuevo en `app/`** con Kotlin Multiplatform y Compose Multiplatform: `composeApp` (código compartido, con `commonMain`, `androidMain` e `iosMain`), `androidApp` (arranque en Android) e `iosApp` (proyecto de Xcode).
- **Migración desde `android/`:** tema claro y oscuro (`Color`, `Tema`, `Tipografia`), modelo y enums, `TarjetaAnuncio` (ahora con la foto arriba y un marcador neutro si no hay foto), las 5 secciones y los textos, en castellano y gallego en `composeResources`. Después se borró `android/`.
- **Navegación** con Navigation Compose multiplataforma y rutas tipadas (`@Serializable`). Cada sección conserva su estado al cambiar de una a otra.
- **Menú flotante "liquid glass"** (`ui/navegacion/MenuFlotante.kt`): cápsula con desenfoque Haze, tinte translúcido, borde de luz y sombra suave. Una píldora se desliza con un muelle hasta la sección activa, los botones encogen un poco al pulsarlos, la etiqueta solo se ve en la sección activa, el menú se encoge al bajar en las listas y se oculta en las pantallas secundarias. Los parámetros del efecto son constantes con nombre al principio del archivo.
- **Probado en el emulador** (Android 16): tema claro y oscuro, cambio de sección y desenfoque del contenido que pasa por detrás.
- **iOS preparado:** `iosApp` con `Info.plist` (red local, permisos de fotos y cámara, castellano y gallego, versión 1.0.0) y los pasos para compilar en el Mac en `app/README.md`.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Módulo `androidApp` aparte, además de `composeApp` | Un solo módulo `composeApp` que sea también la app Android | Desde AGP 9 un módulo Multiplatform no puede ser la aplicación Android. Es la estructura que genera hoy el asistente de JetBrains |
| AGP 9.2.1 y Gradle 9.4.1 | Las últimas (9.5) | Son las que ya usaba el proyecto `android/`, así que Android Studio las soporta seguro |
| `compileSdk 37` con `targetSdk 36` | Bajar todas las librerías a versiones antiguas | Las versiones estables actuales de Compose, Navigation, Lifecycle y Haze exigen compilar con la API 37. `compileSdk` solo cambia qué funciones ve el compilador. El comportamiento de la app lo marca `targetSdk` |
| iOS solo para Apple Silicon (`iosArm64` e `iosSimulatorArm64`) | Añadir también `iosX64` (Mac con Intel) | La librería del desenfoque (Haze) no se publica para Mac con Intel |
| Franja translúcida bajo la barra de estado | Dejar que el contenido pase sin más | En el emulador, al hacer scroll, el título se montaba sobre la hora y los iconos |
| Rojo apagado solo para los errores | Ningún color fuera de la escala de grises | Un mensaje de error tiene que distinguirse a simple vista |

### Problemas y cómo se resolvieron

- **"requires compileSdk 37".** Las librerías actuales piden la API 37 y en el SDK solo estaba la 36. AGP descargó la plataforma 37 solo, porque las licencias ya estaban aceptadas.
- **La API de Haze cambió en la versión 2.** El desenfoque pasó al módulo `haze-blur`, con `hazeBlur` y `HazeBlurStyle`. Se consultó el código fuente de la versión exacta en vez de suponer la API antigua.
- **Pendiente de comprobar:** el aspecto del menú en Android 7 a 11, sin desenfoque. El SDK solo tiene imágenes del emulador de Android 16. Haze aplica allí el tinte opaco (`OPACIDAD_TINTE_SIN_DESENFOQUE`) por sí solo.

---

## Fase 3 · Login, registro, sesión y ajustes de conexión

**Rama:** `feature/fase-3-login` · **Fecha:** 10/11/2026

### Qué se hizo

- **API:** `GET /api/version` (público), que devuelve el nombre y la versión de `build.gradle.kts`. El 403 de usuario bloqueado lleva ahora `errores.cuenta = "bloqueada"`.
- **Capa de datos de la app:**
  - `ClienteApi` (Ktor) pone la URL del servidor de Ajustes y el token en cada petición, y convierte las respuestas de error en `ErrorApi` y la falta de red en `ErrorSinConexion`.
  - Room guarda las preferencias (tabla `preferencia`, clave-valor) y los favoritos.
  - Los repositorios (`PreferenciasRepository`, `SesionRepository` y `UsuarioRepository`) los crea a mano `ContenedorApp`.
- **Pantallas:** login, registro, perfil (con cierre de sesión confirmado), editar perfil y ajustes (tema, y URL, usuario y contraseña del servidor, con "Probar conexión" y "Valores por defecto"). Desde el login se llega a Ajustes, para poder cambiar el servidor antes de entrar.
- **Sesión:**
  - El token se guarda en Room y la sesión se mantiene al reabrir la app.
  - Al abrir la app se comprueba con la API que sigue valiendo.
  - Si el token caduca (401) o la cuenta se bloquea (403 con `cuenta: bloqueada`), se vuelve al login con un aviso.
- **Pruebas:** 7 de validaciones y 6 de los ViewModels de login y registro, contra una API falsa (`MockEngine`).
- **Probado en el emulador contra la API real:**
  - login correcto, incorrecto y con campos vacíos;
  - registro, también con email repetido;
  - sesión que se mantiene al reabrir;
  - edición del perfil (comprobada en MySQL);
  - prueba de conexión correcta, con servidor apagado y con una URL mal escrita;
  - tema oscuro;
  - usuario bloqueado desde MySQL con la sesión abierta;
  - cierre de sesión.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Preferencias como parejas clave-valor en una tabla Room | Una tabla con una columna por preferencia | Añadir una preferencia nueva no cambia el esquema ni obliga a migrar la base de datos |
| La tabla `favorito` se crea ya en esta fase | Crearla en la fase 4 | Así la base de datos local nace con su versión 1 definitiva y no hace falta una migración |
| "Usuario y contraseña" de la conexión sirven para rellenar el login | Autenticación HTTP básica contra el servidor | La plantilla del centro pide esos campos, pero la API usa JWT. Es la interpretación más útil y no añade seguridad falsa |
| Los mensajes de error que la app conoce salen de sus recursos (traducidos), y solo si no conoce el caso enseña el texto de la API | Enseñar siempre el mensaje de la API | La API solo habla castellano. Con gallego elegido, los casos habituales salen traducidos |
| `ContenedorApp` creado en una clase `Application` (Android) y en un `lazy` (iOS) | Crearlo en la `Activity` | La `Activity` se recrea al rotar o al cambiar el idioma. Así hay una sola base de datos y un solo cliente HTTP |
| Las pruebas usan los repositorios reales con una API falsa (`MockEngine`) y un DAO en memoria | Interfaces para cada repositorio y versiones falsas | Se prueba el código real sin añadir interfaces que solo existirían para las pruebas |

### Problemas y cómo se resolvieron

- **La comprobación de "usuario bloqueado" no funcionaba en el emulador.** La API en marcha era la de antes del cambio: se había recompilado pero no reiniciado. Se confirmó con `curl` y se reinició.
- **Un usuario bloqueado seguía dentro hasta hacer algo.** Ahora la app consulta `/api/usuarios/me` al abrirse con una sesión guardada.
- **Iconos de la barra de estado invisibles en modo oscuro** cuando el tema de la app no es el del sistema. Se añadió `AjustarBarrasSistema` (`expect`/`actual`), que en Android ajusta el color de los iconos.
- **Pruebas que fallaban a veces.** El motor falso de Ktor responde en sus propios hilos, así que las pruebas esperan al resultado con `esperarA { ... }` en vez de suponer cuándo llega.

---

## Fase 4 · Catálogo real, filtros, detalle y favoritos

**Rama:** `feature/fase-4-catalogo` · **Fecha:** 10/11/2026

### Qué se hizo

- **Catálogo** con los anuncios de la API, de más reciente a más antiguo y con su foto principal:
  - búsqueda por texto, que espera 400 ms mientras se escribe para no hacer una petición por letra;
  - hoja de filtros (plataforma, tipo, conservación y rango de precio), combinables y con "Limpiar filtros";
  - pull-to-refresh y estados de carga (tarjetas que laten), vacío (con un botón para limpiar filtros) y error (con "Reintentar").
- **Cuadrícula adaptable** (`GridCells.Adaptive`): una columna en un móvil en vertical, y varias en horizontal o en tablet.
- **Detalle:** fotos deslizables con indicador, todos los datos, el vendedor y un aviso si el anuncio está reservado o ya no está a la venta. En pantallas anchas se ve en dos columnas.
- **Favoritos** guardados con Room, que se marcan desde la tarjeta y desde el detalle. Al abrir la sección se comprueban con la API: los que ya no existen desaparecen sin mostrar ningún error.
- **Fotos con Coil 3**, usando el mismo cliente Ktor que la API, con caché en memoria y en disco.
- **Pruebas:** 8 del ViewModel del catálogo.
- **Probado en el emulador:**
  - prueba 3 del guion (buscar "Mario" y filtrar por Super Nintendo);
  - prueba 4 (favorito que se mantiene tras reiniciar);
  - un favorito cuyo anuncio se borra en la API;
  - el estado vacío;
  - el detalle con dos fotos;
  - el catálogo en horizontal.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Las clases del modelo (`Anuncio`, `Plataforma`...) son `@Serializable` y se usan como DTO | Un DTO por clase y una función para convertirlo | El JSON de la API coincide campo a campo con el modelo, así que copiar los datos de una clase a otra no aportaría nada |
| Los últimos filtros del catálogo se guardan en Room | No guardar filtros | La plantilla pide "filtros por defecto" en SQLite. Así el catálogo se abre como se dejó |
| Un genérico `EstadoCarga<T>` (cargando, contenido, error) para todas las pantallas | Un `sealed` distinto en cada pantalla | Es el mismo patrón en todas las pantallas. El vacío es un contenido con una lista vacía |
| Al aplicar filtros con el precio mínimo mayor que el máximo, se intercambian | Mostrar un error | Es lo que el usuario quería decir, y no hace falta un texto de error más |
| Coil comparte el cliente HTTP de la API | Un cliente HTTP aparte para las fotos | Una sola configuración de red, y los tiempos de espera son los mismos |

### Problemas y cómo se resolvieron

- **El botón ✕ del buscador tenía la misma descripción que "Limpiar filtros".** Un lector de pantalla no los distinguía. Ahora es "Borrar búsqueda".
- **El texto de ayuda del buscador ocupaba dos líneas.** Ahora se corta con puntos suspensivos.
- **En horizontal, las tarjetas eran enormes.** El ancho mínimo de tarjeta bajó a 280 dp, así que caben tres columnas.

---

## Fase 5 · Publicar, editar y borrar anuncios con fotos. Mis anuncios

**Rama:** `feature/fase-5-publicar` · **Fecha:** 10/11/2026

### Qué se hizo

- **API:** pruebas de permisos y reglas con Mockito, sin base de datos (8 de anuncios y 6 de fotos):
  - solo el vendedor edita o cambia el estado;
  - borrar lo pueden hacer el vendedor o un administrador;
  - un anuncio vendido no se edita;
  - los productos existentes se reutilizan;
  - las fotos tienen un máximo de 5, tienen que ser imágenes y se guardan con un nombre aleatorio.
- **Vender:**
  - formulario con título (que sugiere productos ya existentes), tipo, plataforma, precio, conservación, caja, manual y descripción;
  - todo se valida antes de enviar;
  - hasta 5 fotos de la galería o la cámara (FileKit), que se comprimen a JPEG de 1600 px antes de subirlas;
  - al publicar se abre el detalle del anuncio nuevo.
- **Editar:** el mismo formulario, que carga el anuncio y permite añadir y quitar fotos. Un anuncio vendido no se puede editar.
- **Mis anuncios** en el perfil, con su estado y un menú para editar, cambiar el estado y borrar con confirmación. El mismo menú aparece en el detalle de un anuncio propio.
- **Pruebas de la app:** 6 del ViewModel de publicar y editar. En total, 27 en la app y 18 en la API.
- **Probado en el emulador:**
  - prueba 5 del guion: anuncio publicado con 3 fotos de la galería, comprobadas en la API;
  - prueba 6: precio 0 con error en el campo y sin enviar nada;
  - prueba 14: girar con el formulario a medias;
  - sugerencias de producto;
  - reservar, editar (quitar una foto y cambiar el precio), marcar como vendido (desaparece "Editar") y borrar con confirmación;
  - comprobación de que el servidor borra los archivos de las fotos.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| FileKit para la galería y la cámara | `expect`/`actual` propio en Android e iOS | Es multiplataforma, usa el selector de fotos del sistema (no pide permisos de galería en Android) y se queda en `commonMain` |
| Las fotos se comprimen a JPEG (1600 px, calidad 85) en el móvil antes de subirlas | Subir el original | Una foto de cámara puede pasar de los 5 MB que admite la API. Así se sube antes y nunca da error 413 |
| El ViewModel recibe los bytes de la foto, y la pantalla es la que lee y comprime el archivo | Que el ViewModel reciba el archivo de FileKit | El ViewModel no depende de FileKit y se puede probar con bytes cualquiera |
| Si falla una foto después de crear el anuncio, el reintento edita ese anuncio | Borrar el anuncio creado, o dejar que se cree otro | Nunca quedan anuncios repetidos, y las fotos que ya se subieron no se suben otra vez |
| El detalle se recarga cada vez que se muestra | Recargarlo solo al crearse | Al volver de editar, se ven los cambios. Mientras llegan, se siguen viendo los datos anteriores |

### Problemas y cómo se resolvieron

- **Textos invisibles en modo oscuro** (el nombre del perfil, los títulos de Mis anuncios...). La raíz de la app era un `Box` con fondo, que no fija el color del texto por defecto, así que los textos sin color salían negros. Ahora es un `Surface`, que da a todos los textos el color que contrasta con el fondo.
- **Una prueba fallaba por algo que la app hace bien.** Al escribir el título se buscan sugerencias. La prueba ahora solo mira las peticiones que envían datos.

---

## Fase 6 · Ofertas: hacer, aceptar, rechazar y Buzón

**Rama:** `feature/fase-6-ofertas` · **Fecha:** 10/11/2026

### Qué se hizo

- **API:**
  - 7 pruebas de las reglas de las ofertas: no se oferta en un anuncio propio ni en uno no disponible; una sola pendiente por comprador; al aceptar, el anuncio se reserva y las demás se rechazan; los emails solo se ven si está aceptada; solo responde el vendedor, y una sola vez.
  - La respuesta de una oferta lleva ahora `origen` (`ANUNCIO` o `BIBLIOTECA`), `titulo` y el id del anuncio o del objeto de biblioteca, como pide la especificación para la fase 7.
- **Hacer oferta:** botón en el detalle de los anuncios disponibles que no son míos, con un diálogo modal que valida el importe. Si ya tengo una oferta pendiente en ese anuncio, en lugar del botón sale un aviso.
- **Buzón:**
  - pestañas Recibidas y Enviadas, con el origen, el estado, la otra persona y la fecha;
  - aceptar y rechazar, con confirmación;
  - al aceptar suena un sonido y se recargan las recibidas, porque las demás pasan a rechazadas;
  - en una oferta aceptada se ve el email del otro, con "Copiar email" y "Escribir" (abre la app de correo).
- **Sonido propio** (`files/oferta_aceptada.wav`): dos notas generadas con un script, sin derechos de autor de terceros. Se reproduce con `MediaPlayer` en Android y `AVAudioPlayer` en iOS (`expect`/`actual`).
- **El código de iOS ya se compila en Windows** (`kotlin.native.enableKlibsCrossCompilation`): `./gradlew build` detecta errores en `iosMain` sin esperar al Mac. Solo el enlazado final y Xcode siguen necesitando macOS.
- **Pruebas:** 4 del ViewModel del Buzón. En total, 31 en la app y 25 en la API.
- **Probado en el emulador:**
  - prueba 7 del guion: Marcos oferta 22 € por el Sonic de Laura, con validación de importe vacío y 0;
  - prueba 8: Laura la acepta, el anuncio pasa a reservado en la API, se ve el email de Marcos y el registro del sistema muestra que el sonido se reproduce entero;
  - el aviso de oferta pendiente en un anuncio ya ofertado;
  - copiar el email.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Formato de la oferta con `origen` desde ya | Cambiarlo en la fase 7 | La app se escribe una sola vez con el formato final de la especificación |
| La app comprueba antes de enseñar el botón (anuncio propio, no disponible, oferta pendiente) | Dejar que la API devuelva el 409 | El usuario ve por qué no puede ofertar sin intentarlo. La API lo sigue comprobando igualmente |
| El aviso de "oferta aceptada" sale del ViewModel por un `Channel` | Un `Boolean` en el estado | Un `Channel` es un evento de una sola vez: el sonido no se repite al girar la pantalla o volver al Buzón |
| Sonido propio generado con un script | Un sonido del sistema | Suena igual en Android y en iOS, y no tiene derechos de terceros |

### Problemas y cómo se resolvieron

- **El primer intento de la prueba 7 no mostraba "Hacer oferta"** en el Zelda. Era correcto: los datos de prueba ya tienen una oferta pendiente de Marcos en ese anuncio. Se repitió la prueba con el Sonic.
- **Una prueba esperaba al sonido con `withTimeout`,** que en las pruebas mide tiempo virtual. Ahora recoge el evento en segundo plano y espera con `esperarA`.

---

## Fase 7 · Biblioteca personal

**Rama:** `feature/fase-7-biblioteca` · **Fecha:** 10/11/2026

### Qué se hizo

- **Base de datos:**
  - tablas `elemento_biblioteca` y `valoracion_biblioteca`;
  - columna `acepta_ofertas_biblioteca` en `usuario`;
  - `oferta` admite anuncio u objeto de biblioteca, con un `CHECK` que obliga a exactamente uno, y la valoración tiene otro `CHECK` que impide valorar la biblioteca propia;
  - datos de prueba: 7 objetos, 4 valoraciones, una oferta sobre un objeto y Sara con las ofertas desactivadas.
- **API:**
  - mi biblioteca (añadir, editar, quitar y una foto por objeto);
  - perfil público, biblioteca y valoraciones de cualquier usuario;
  - "Descubrir bibliotecas", ordenado por valoración media;
  - ofertas sobre objetos y el interruptor en `PUT /api/usuarios/me`;
  - filtro `vendedorId` en el catálogo para "anuncios activos";
  - 12 pruebas nuevas (37 en total) y 36 comprobaciones con `curl`, todas correctas.
- **App:**
  - "Mi biblioteca" (cuadrícula con editar, quitar y "Poner a la venta", que abre Vender ya rellenado) y el formulario de objeto con foto;
  - perfil público (estrellas, biblioteca con "Hacer oferta", anuncios activos, valoraciones y "Valorar biblioteca");
  - pestaña "Bibliotecas" en Inicio;
  - interruptor en Ajustes y mi valoración media en el Perfil;
  - 5 pruebas nuevas, 36 en total.
- **Probado en el emulador:**
  - prueba 9 del guion: Laura añade *Donkey Kong Country* y Marcos lo ve en su perfil público;
  - prueba 10: Marcos cambia su valoración a 4 estrellas y la media pasa de 4,5 a 4,0;
  - prueba 11: Laura desactiva las ofertas; Marcos ve el aviso sin el botón, y la API rechaza la oferta con 409;
  - la oferta pendiente se puede seguir aceptando, y aceptarla no cambia nada más;
  - "Poner a la venta" rellena Vender.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| `CHECK` de "exactamente una" junto con `ON DELETE CASCADE`, como pide la especificación | Sustituir el `CHECK` por un trigger | Se probó en MySQL 8.0.24: la restricción de MySQL solo afecta a acciones que modifican la columna (`SET NULL`), no a `CASCADE`, que borra la fila |
| `AlmacenFotos`: un solo componente guarda y borra las fotos de anuncios y bibliotecas | Copiar la lógica de `FotoService` en la biblioteca | No se repite código, y las dos fotos siguen las mismas reglas (tipos, nombre aleatorio, borrado al confirmar la transacción) |
| "Reutilizar o crear el producto" pasa a `CatalogoService` | Tenerlo dentro de `AnuncioService` | Lo usan los anuncios y los objetos de biblioteca |
| La media se calcula con `AVG` en una consulta y "Descubrir" ordena en Kotlin | Guardarla en una columna, u ordenar con una consulta compleja | Lo pide la especificación, y con pocos usuarios ordenar en memoria es claro y rápido |
| El 409 de "no acepta ofertas" lleva `errores.biblioteca = no_acepta_ofertas` | Que la app compare el texto del mensaje | Si el mensaje cambia de redacción no se rompe nada, y la app lo muestra traducido al gallego |
| Al aceptar una oferta de biblioteca no se rechazan las demás | Hacer lo mismo que con un anuncio | El objeto no está a la venta y el dueño puede hablar con varios. La especificación dice que no cambia el estado de nada |

### Problemas y cómo se resolvieron

- **El botón flotante "Añadir objeto" no aparecía en el árbol de accesibilidad.** Las pruebas automáticas no lo encontraban. Ahora lleva una descripción explícita.
- **La compilación para iOS falló por una coma en el nombre de una prueba.** Kotlin/Native no la admite y la JVM sí. Se detectó en Windows gracias a la compilación cruzada de la fase 6.
- **Prueba accidental.** Al no encontrar el botón, el guion pulsó un objeto y lo editó sin querer, lo que comprobó de paso que editar un objeto funciona. Los datos de prueba se restauran con `schema.sql` y `datos_prueba.sql`.

---

## Fase 8 · Gallego, diseño adaptable, sonido y pulido

**Rama:** `feature/fase-8-pulido`.

### Qué se hizo

- **Cambio de idioma en Ajustes:** castellano, gallego o el del sistema. Se guarda en Room y se aplica al momento, sin reiniciar la app.
- **Textos:** todos están en los dos idiomas, con los mismos nombres de recurso. Se corrigieron los plurales ("1 valoración", "1 objeto") con `plurals`, y el campo del comentario al valorar tiene su propio texto.
- **Letra grande:** con la letra del sistema al 200 %, la etiqueta del menú flotante crece como mucho 1,3 veces y los botones de contacto del Buzón bajan de línea si no caben.
- **API lista para el servidor:**
  - al arrancar escribe en el log la versión, el puerto, la carpeta de fotos y la base de datos (sin contraseña);
  - `bootJar` genera un único `gametrader-api-1.0.0.jar`;
  - escucha en todas las interfaces de red, con el puerto configurable (`PUERTO`);
  - nueva sección "Ejecutar en el servidor" en `api/README.md`.
- **APK firmado:** keystore fuera del repositorio y firma leída de `app/keystore.properties`, que Git ignora. Los pasos están en `app/README.md`.
- **Datos de demostración:**
  - 17 anuncios en los cuatro estados, con juegos de Mario en tres plataformas para la prueba de búsqueda, y ofertas en los tres estados;
  - `database/restaurar-demo.ps1` deja la base de datos y las fotos como al principio en un paso, y las fotos de `database/fotos-demo/` se enlazan por su nombre (`anuncio-1-1.jpg`, `biblioteca-3.jpg`).
- **Documentación:** `README.md` de la raíz reescrito, `CHANGELOG.md`, 33 capturas en `docs/capturas/` (castellano en claro y gallego en oscuro en el móvil, y castellano en claro en la tablet) y `.gitignore` en la raíz.
- Se ordenó el trabajo que se hizo fuera de la 1.0 (ver la entrada siguiente), y el perfil de coleccionista pasa a la versión 1.4 en `docs/directrices-diseno-y-evolucion.md`.
- **Pruebas manuales:** las 15 del guion pasan en el emulador. También se comprobó el resto de pantallas sin conexión, la tablet (simulada a 800 dp), la letra al 200 %, las zonas táctiles de 48 dp y que la API responde en 0,02 s con 67 anuncios.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| El idioma se fuerza con `expect`/`actual`: cada plataforma dice cómo buscar los textos en otro idioma | Cambiar el idioma del sistema | La app no puede ni debe tocar el idioma del móvil |
| En Android se da la nueva configuración y los textos cambian solos; en iOS se vuelve a dibujar la app con `key()` | Redibujar con `key()` en las dos | En Android, `key()` reiniciaba la navegación y se perdía la pantalla abierta. En iOS es la única forma de que cambien los recursos |
| El efecto cristal solo en el menú flotante y el buscador | Cristal en toda la app (fondo en degradado y bordes de luz) | Las directrices de diseño piden una app sobria con superficies planas, y así la foto sigue siendo lo que manda |
| La cuadrícula del catálogo usa `GridCells.Adaptive` (tarjetas de 280 dp como mínimo) | Calcular la clase de tamaño de ventana (`WindowSizeClass`) y fijar las columnas | Hace lo mismo con una línea: una columna en el móvil, tres en horizontal y dos en la tablet. El detalle pasa a dos columnas a partir de 600 dp, el mismo corte que usa `WindowSizeClass` |
| Las fotos de la demo se enlazan por el nombre del archivo | Escribir las filas de `foto` en `datos_prueba.sql` | Si falta una foto, no queda una foto rota: el anuncio se ve con el marcador. Basta con dejar los archivos en la carpeta |
| La etiqueta del menú flotante crece como mucho 1,3 veces | Dejar que crezca sin límite, o hacer el menú más alto | La cápsula tiene una altura fija. El icono no cambia y el lector de pantalla sigue leyendo el nombre de la sección |
| Sin ofuscación (R8) en la release | Activarla | La especificación pide activarla solo si la release se ha probado entera con ella |

### Problemas y cómo se resolvieron

- **Al cambiar de idioma se volvía a la pantalla de inicio.** Era por redibujar la app entera con `key()`. En Android se quitó (ver Decisiones).
- **Las tildes salían mal** ("Laura P├®rez"). Al recrear la base de datos se cargaron los SQL sin `--default-character-set=utf8mb4`, y el cliente de MySQL de Windows los leyó con otra codificación. El script de restauración siempre pasa esa opción.
- **El comando de carga del README de `database/` no funcionaba:** `mysql` no admite dos `source` en el mismo `-e`. Ahora va cada archivo en su propia llamada.
- **Un producto estaba repetido** en los datos de prueba (la Game Boy Color, como 3 y como 15). Se quitó, y todos los productos están en un solo bloque.
- **La lista va a tirones en el emulador**, también con la release firmada (mediana de 42 ms por fotograma). La app de Ajustes del propio Android da casi lo mismo en ese emulador (38 ms), así que el límite es el emulador de este PC. Queda por comprobar en un móvil real.
- **El guion automático leía pantallas viejas:** cuando `uiautomator dump` fallaba, se leía el volcado anterior. Ahora se borra antes de cada volcado.

### Pendiente fuera de esta fase

- Hacer las fotos propias de `database/fotos-demo/`, restaurar la demo y repetir las capturas.
- Probar la release en un móvil Android real, y compilar y arrancar en iOS en el Mac.

---

## Fuera de fase · Perfil de coleccionista (en pausa, versión 1.4)

**Rama:** `feature/perfil-coleccionista`, que sale de la fase 8. No se fusiona hasta que la 1.0 esté cerrada.

### Qué se hizo

- Probé un rediseño: un Inicio parecido a las apps de segunda mano, cristal en toda la app, una biblioteca en portadas como las de las tiendas de juegos de PC y un perfil más personal (foto, biografía, juegos favoritos y reseñas con estrellas).
- **Base de datos:** foto y biografía en `usuario`, y las tablas `juego_favorito` (hasta 4) y `resena` (una por usuario y juego), con datos de prueba.
- **API:** endpoints de foto de perfil, favoritos y reseñas, con 4 pruebas. Las 41 pruebas de la API pasan.
- **App:** modelos, `PerfilRepository`, tarjetas compacta y de portada, el selector de medias estrellas y un Inicio con categorías. Compila, pero aún no tiene las pantallas del perfil.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Aparcarlo y pasarlo a la versión 1.4 | Meterlo en la 1.0 | Según el alcance, solo se añade algo nuevo cuando lo obligatorio está terminado, y la 1.0 aún no lo estaba |
| La puntuación se guarda de 1 a 10 (medias estrellas) | Un `DECIMAL` de 0,5 a 5 | Con un entero no hay problemas de redondeo y se valida con un `CHECK` sencillo |
| Guardar los favoritos sustituye la lista entera | Añadir, quitar y reordenar uno a uno | Son como mucho 4: una sola petición es más sencilla y no deja huecos en las posiciones |
| Una reseña por usuario y juego; si ya existe, se cambia | Permitir varias del mismo juego | Es lo que espera el usuario, y lo garantiza una restricción `UNIQUE` |

### Problemas y cómo se resolvieron

- **Lo empecé antes de cerrar la 1.0**, en contra del orden que me había marcado en las directrices. Lo guardé en su propia rama sin mezclarlo con la fase 8, y anoté en las directrices qué falta y qué choca con el sistema de diseño (el fondo en degradado y el Inicio, que es de la fase 10).

---

## Versión 1.1 · Plataformas con modelos, estilo amigable, amigos y chat

**Ramas:** `feature/plataformas-y-filtros`, `feature/estilo-amigable`, `feature/amigos-y-chat` y `feature/revision-version-1-1`. Se hizo después de cerrar la 1.0 (fusionada en `main` con la etiqueta `v1.0.0`).

### Qué se hizo

- **Plataformas:** el catálogo pasa de 6 a 54 plataformas (consolas de Nintendo, Sega, Sony, Microsoft, Atari, SNK y otras, ordenadores clásicos y "Otra"), en un archivo propio, `database/plataformas.sql`. Cada consola tiene sus **modelos** (Fat, Slim, Lite, XL...) en la tabla `modelo`, y un anuncio de consola puede indicar el suyo.
- **Filtros desplegables:** plataforma, modelo, tipo y conservación se eligen en desplegables, y el catálogo filtra también por modelo. Los formularios usan el mismo desplegable para la plataforma.
- **Estilo amigable:** letra Nunito, esquinas más redondeadas, sombra suave en las tarjetas y tarjetas de anuncio más pequeñas (dos por fila en el móvil). Las pantallas ocupan todo el ancho.
- **Ajustes:** la conexión con el servidor pasa a una sección "Avanzado" plegada, y se quita "Probar conexión".
- **Amigos:** solicitudes de amistad desde el perfil público, y pantalla "Amigos" en el perfil para aceptarlas, rechazarlas o dejar de ser amigos.
- **Chat:** conversaciones entre usuarios, que se abren desde un anuncio, un perfil o la lista de amigos. Están en la pestaña "Mensajes" del Buzón, con los mensajes sin leer.
- **Versión 1.1.0** en la app, en iOS y en la API, y su entrada en el `CHANGELOG.md`.
- **Pruebas nuevas:** en la API, reglas del modelo, de las amistades y permisos del chat (53 en total). En la app, ViewModels del chat y de los amigos y el modelo en Vender (46 en total).

### Cambios respecto a lo planificado

Con la 1.0 cerrada, usé la app con los datos de demostración como lo haría un coleccionista, y algunas cosas del plan no encajaban. El detalle está en el apartado 14 de `docs/directrices-diseno-y-evolucion.md`; en resumen:

- **Estilo (Nunito, tarjetas compactas y sombras).** Las directrices pedían la fuente del sistema con titulares en serif, tarjetas planas y una tarjeta por fila. El resultado era serio y frío para una app de ocio, en el móvil se veían muy pocos anuncios a la vez y las tarjetas blancas no se distinguían del fondo. Lo cambié por una letra redondeada (Nunito), dos tarjetas por fila y una sombra suave, sin tocar los principios: sin color de acento y con la foto como protagonista.
- **Catálogo de plataformas.** Con las 6 plataformas de los datos de prueba no se podía anunciar casi nada, y en el retro el modelo de la consola cambia el precio (Fat o Slim, Lite o XL). Por eso pasé a 54 plataformas con sus modelos, más "Otra" para lo que falte, y los chips se convirtieron en desplegables porque ya no cabían.
- **Chat.** Estaba fuera del alcance porque lo veía caro de construir. Pero para preguntar algo antes de comprar había que hacer una oferta, solo para conseguir el email del otro. Con un chat sencillo, que consulta los mensajes nuevos cada pocos segundos en lugar de usar WebSockets, el coste era razonable y quita ese paso.
- **Amigos.** No estaba previsto. Lo añadí porque refuerza la parte social, que es lo que diferencia a Game Trader de una app de segunda mano generalista.
- **Conexión con el servidor.** Pasó a Ajustes > Avanzado y quité "Probar conexión": la plantilla la exige y hace falta para conectar el móvil, pero era una herramienta de desarrollo que confundía a quien solo usa la app.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Las plataformas van en `plataformas.sql`, separadas de los datos de prueba | Dejarlas en `datos_prueba.sql` | Son datos de referencia que la app necesita siempre, no datos de prueba |
| El modelo es una tabla aparte enlazada al anuncio, y es opcional | Escribirlo en el título, o una columna de texto libre | Así se puede filtrar por modelo, y cada consola solo ofrece sus propios modelos |
| "Otra" es una plataforma más, que la API pone siempre la última | Un campo de texto libre para la plataforma | Cubre lo que no está en la lista sin complicar el formulario ni los filtros |
| Nunito incluida en la app en cinco pesos fijos | La letra del sistema, o la versión variable de Nunito | La letra del sistema no es redondeada, y Android 7 no admite letras variables |
| El chat pide los mensajes nuevos cada 3 segundos mientras está abierto | WebSockets o notificaciones push | Es mucho más sencillo de programar y de explicar, y suficiente para un chat entre particulares |
| Una conversación por pareja, con el id menor siempre como `usuario1_id` | Una conversación por anuncio | Con un `UNIQUE` la base de datos garantiza que no hay dos conversaciones de la misma pareja |
| Rechazar una solicitud o dejar de ser amigos borra la fila | Un estado `RECHAZADA` | Así se puede volver a enviar la solicitud más adelante y la tabla solo guarda lo vigente |
| La conexión con el servidor sigue en Ajustes, pero plegada en "Avanzado" | Quitarla del todo | Es un requisito de la plantilla del centro (apartado 7.4 de la especificación) y hace falta para conectar el móvil al servidor |
| El chat y los amigos entran en la 1.1 | Dejarlos fuera, como decían las directrices | Al usar la app vi que hacían falta (ver "Cambios respecto a lo planificado"). Las directrices se actualizaron y las versiones siguientes pasan a ser la 1.2 a la 1.5 |

### Problemas y cómo se resolvieron

- **Kotlin/Native no admite comas en los nombres de las pruebas** (otra vez, como en la fase 7). Lo detectó la compilación para iOS en Windows, y se quitaron las comas.
- **Una prueba del chat fallaba a veces** porque comparaba fechas con milisegundos con otras recortadas a segundos. Ahora parte de una fecha fija.
- **Los mensajes con "¡" daban error al probar la API desde la terminal.** Era la codificación de la terminal de Windows, no la API: enviando el JSON desde un archivo en UTF-8 funciona.

### Revisión de seguridad

Antes de cerrar la 1.1 revisé la seguridad de la API y de la app. Estaba bien resuelto:

- contraseñas con BCrypt;
- tokens firmados con una clave fuera del repositorio;
- permisos comprobados siempre en el servidor;
- todas las peticiones validadas;
- el email solo visible en ofertas aceptadas;
- fotos que no pueden salirse de su carpeta;
- ningún secreto en Git.

Corregí tres cosas:

| Problema | Riesgo | Solución |
| --- | --- | --- |
| El login no tenía límite de intentos | Alguien podía probar contraseñas sin parar (fuerza bruta) | Tras 5 fallos seguidos con el mismo email, su login queda bloqueado 15 minutos (429). La app muestra el aviso traducido |
| Las fotos se aceptaban por el tipo que declara quien las sube | Se podía subir otro archivo con la etiqueta de imagen | Se comprueban también los primeros bytes del archivo (la "firma" de JPG, PNG y WEBP) |
| La app permitía las copias de seguridad de Android (`allowBackup`) | La copia incluiría la base de datos local, con el token de la sesión | `allowBackup="false"` |

**Decisión:** el límite de intentos es **por email y en memoria**. La alternativa descartada era guardar los intentos en la base de datos, o limitar por dirección IP. Así es sencillo y frena el ataque de verdad, que consiste en probar muchas contraseñas contra una misma cuenta. Como contrapartida, alguien podría bloquear 15 minutos la cuenta de otro a propósito; para una app entre particulares en la red local, es aceptable.

En una segunda vuelta reforcé cuatro puntos más:

| Problema | Solución |
| --- | --- |
| Al cerrar sesión, el token seguía valiendo hasta caducar | `POST /api/auth/logout` guarda la hora en `usuario.tokens_validos_desde`, y la API rechaza los tokens emitidos antes |
| El token y la contraseña recordada se guardaban sin cifrar en el móvil | Van cifrados: en Android con una clave AES del Android Keystore, y en iOS en el llavero (Keychain). Los valores antiguos se pasan solos al almacén cifrado |
| Se aceptaban contraseñas de 6 caracteres | Como mínimo 8, con letras y números, comprobado en la app y en la API |
| La API solo podía ir por HTTP | HTTPS opcional con `SSL_ACTIVADO`, y la app solo deja usar `http://` con direcciones de la red local |

**Limitaciones que quedan, y por qué:**

- **En la red local la API sigue usando HTTP**, porque allí la IP del servidor cambia de un sitio a otro y no se puede tener un certificado de confianza. Para publicarla en internet hay que activar HTTPS (explicado en `api/README.md`).
- **La contraseña de "Ajustes > Avanzado" se guarda en el móvil**, cifrada, porque lo pide la plantilla para rellenar el login. Se puede dejar vacía.

---

## Versión 1.1 · Reseñas de juegos, lista de deseos y juegos favoritos

**Rama:** `feature/resenas-deseos-biblioteca`. Entra en la misma versión 1.1.0, que todavía no estaba etiquetada.

### Qué se hizo

- **Reseñas de juegos**, al estilo de las apps de reseñas de cine: de media a 5 estrellas (se guardan de 1 a 10) y un texto opcional. Cada usuario reseña un juego una vez y puede cambiar o borrar su reseña.
- **Feed de reseñas:** una tercera pestaña en Inicio con las últimas 50 reseñas, de todos o solo de mis amigos. Al pulsar el autor se abre su perfil.
- **Lista de deseos:** los juegos que busca cada usuario. Cada uno dice cuántos anuncios suyos hay a la venta, y al pulsarlo se ven esos anuncios.
- **Juegos favoritos:** hasta 4 objetos de la biblioteca se marcan como favoritos y salen destacados arriba, en carátulas.
- **La biblioteca en su propia pantalla.** El perfil público ya no la muestra entera: tiene tres botones, "Biblioteca", "Reseñas" y "Lista de deseos", con cuántos hay de cada uno. Las ofertas sobre la biblioteca se hacen desde esa pantalla.
- **Base de datos:** tablas `resena` y `deseo`, y la columna `elemento_biblioteca.destacado`. Hay 14 tablas en total.
- **Pruebas nuevas:** en la API, las reglas de las reseñas, los deseos y los favoritos (81 en total). En la app, los ViewModels de reseñas, feed, deseos y favoritos (60 en total).

### Cambios respecto a lo planificado

Las reseñas y los favoritos estaban en la fase 14 (versión 1.5) y la lista de deseos en la fase 12 (versión 1.4). Los adelanté porque son lo que convierte la biblioteca en algo vivo: sin ellos, la parte social de la app se quedaba en ver colecciones. Para que cupieran en la 1.1, los simplifiqué respecto al plan (el detalle está en el apartado 14 de las directrices):

- Los favoritos son una marca en la biblioteca y no una tabla aparte, `juego_favorito`.
- La lista de deseos cuenta los anuncios a la venta de cada juego, en lugar de buscar coincidencias aproximadas con precio máximo y región.
- La foto de perfil, la biografía y los intercambios se quedan en sus fases.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Favoritos como columna `destacado` en `elemento_biblioteca` | La tabla `juego_favorito` del plan | Un favorito tiene que estar en mi colección. Con una columna no hace falta otra tabla ni sincronizar dos listas, y el límite de 4 se comprueba con un `count` |
| Reseñas y deseos apuntan a `producto`, igual que los anuncios | Guardar el título como texto | Así se pueden contar los anuncios del mismo juego, y el título no se repite escrito de varias formas |
| El feed trae las 50 últimas reseñas | Paginación | Con los usuarios de la demo sobra, y no complica la app. La paginación es de la fase 10 |
| Cambiar una reseña no deja cambiar el juego | Dejarlo editable | La reseña es de ese juego. Para otro juego, se escribe otra |
| Las medias estrellas se eligen pulsando la mitad izquierda o derecha de cada estrella | Un control deslizante | Es lo que se hace en las apps de reseñas. Con lector de pantalla funciona como un control deslizante |
| Los anuncios de un deseo se piden al buscador del catálogo y la app se queda con los del título exacto y que no son míos | Un endpoint nuevo | El buscador ya filtra por plataforma. Al filtrar en la app, la lista coincide con el número que da la API |

### Problemas y cómo se resolvieron

- **Las carátulas de los favoritos sin foto no se distinguían** del recuadro destacado, porque el hueco de la foto tiene el mismo gris. Las metí en una superficie con sombra.
- **La app del emulador no se dejaba actualizar** porque estaba firmada con la clave de la versión release. La desinstalé del emulador y puse la de depuración.

---

## Versión 1.1 · Comentarios y "me gusta", actualizaciones automáticas y optimización

**Rama:** `feature/comentarios-likes-actualizaciones`. Sigue dentro de la versión 1.1.0.

### Qué se hizo

- **"Me gusta" y comentarios en las reseñas.** Cada reseña tiene un corazón y un bocadillo con su número. El "me gusta" se ve al momento y, si la API falla, vuelve a como estaba. Los comentarios tienen su pantalla, con la reseña arriba y el campo para escribir abajo, el mismo que el del chat (lo pasé a `componentes` para no repetirlo).
- **Se quita la pestaña Bibliotecas de Inicio**, y con ella el endpoint `/api/bibliotecas`, su consulta y sus textos. Las bibliotecas se siguen viendo desde el perfil de cada usuario.
- **Actualizaciones automáticas de la app Android.** Una acción de GitHub compila el APK firmado en cada cambio de la app en `main` y lo publica como versión del repositorio. Al abrir la app se le pregunta a la API si hay una versión más nueva; si la hay, se descarga con una barra de progreso y se abre el instalador de Android.
- **Optimización:**
  - R8 en la versión release: el APK baja de 21,5 MB a 7,7 MB.
  - Las respuestas JSON de la API van comprimidas con gzip: unas cinco veces menos datos por la wifi (el catálogo de la demo pasa de 6,9 KB a 1,5 KB).
  - El JSON se lee fuera del hilo principal.
- **Base de datos:** tablas `me_gusta_resena` y `comentario_resena` (16 tablas en total).
- **Pruebas:** en la API, "me gusta", recuentos, permisos de los comentarios y lectura de la versión de GitHub (89 en total). En la app, "me gusta" con su vuelta atrás si falla, comentarios y actualizaciones (67 en total).

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Los "me gusta" y comentarios de una lista de reseñas se cuentan con una consulta `GROUP BY` | Contarlos reseña a reseña | Con 50 reseñas serían 100 consultas más; así son 3 en total |
| El "me gusta" se ve al momento y se deshace si la API falla | Esperar la respuesta de la API | Es lo que espera el usuario de un corazón: que responda al tocarlo |
| Un comentario lo borra quien lo escribió o el autor de la reseña | Solo quien lo escribió | Así cada uno puede moderar lo que se dice en sus reseñas |
| El APK se descarga a través de nuestra API | Hacer público el repositorio, o un repositorio público solo para los APK | El código sigue privado y el token de GitHub no sale del servidor: ni va en la app ni en el repositorio |
| El `versionCode` lo pone la acción de GitHub (100 + número de ejecución) | Subirlo a mano en cada cambio | Siempre crece, que es lo que necesita Android para instalar encima, y no se olvida nunca |
| Instalar con el instalador de Android (`ACTION_VIEW` y un `FileProvider`) | La API `PackageInstaller` | Es mucho menos código y Android pide confirmación al usuario igualmente |
| Activar R8 ahora | Dejarlo desactivado, como en la 1.0 | Con las pantallas ya estables, merecía la pena: probé la release entera en el emulador y todo funciona |
| Medir las consultas de cada endpoint antes de tocar la base de datos | Añadir índices o `JOIN FETCH` por si acaso | Todos los endpoints hacían entre 2 y 7 consultas y respondían en menos de 40 ms: no había nada que arreglar ahí |

### Problemas y cómo se resolvieron

- **Dos pruebas fallaban de vez en cuando** después de leer el JSON en otro hilo: una respuesta llegaba cuando la prueba ya había terminado. Ahora el hilo de lectura se puede elegir, y en las pruebas se lee en el mismo.
- **Se había subido al repositorio un archivo temporal del compilador de Kotlin** (`api/.kotlin/`). Lo quité y añadí la carpeta al `.gitignore`.
- **El registro de SQL no salía** con `LOGGING_LEVEL_ORG_HIBERNATE_SQL`: Spring pasa el nombre a minúsculas y el logger se llama `org.hibernate.SQL`. Se mide con `SPRING_JPA_SHOW_SQL=true`.

---

## Versión 1.2 · App de gestión de escritorio y guía para mover el servidor

**Ramas:** `feature/app-gestion` y `feature/guia-mover-servidor`. La 1.1.0 quedó cerrada antes, con su etiqueta `v1.1.0`.

### Qué se hizo

- **App de gestión de escritorio** (`admin/`), con Java Swing, JDBC y JasperReports, como pedía el anteproyecto. Solo entran los administradores. Tiene tres pestañas:
  - **Usuarios:** buscar, ver cuántos anuncios tiene cada uno y bloquear o desbloquear;
  - **Anuncios:** buscar, filtrar por estado y borrar, con sus fotos;
  - **Informes:** tres PDF (usuarios registrados, anuncios por plataforma y ventas), en castellano o en gallego.
- **Scripts para mover el servidor:** `exportar-datos.ps1` guarda la base de datos y las fotos en un `.zip`, e `importar-datos.ps1` lo restaura en otro ordenador. Los probé de ida y vuelta: un comentario con tildes y una foto de prueba volvieron tal cual.
- **Guía para mover el servidor** (`docs/guia-mover-servidor.md` y en Word): qué hay que llevarse, qué instalar en el ordenador nuevo, el firewall y cómo conectar los móviles.
- **Pruebas de la app de gestión:** 9 pruebas. Comprueban la regla de acceso, la configuración, que las tres plantillas compilan y que el gallego tiene todos los textos. Además la probé contra la base de datos de verdad: login, listas, bloquear, borrar y los tres informes.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| La app de gestión entra como versión 1.2, antes que las fases nuevas | Dejarla para el final | Es parte del anteproyecto, y lo obligatorio va antes que lo nuevo |
| JDBC con `PreparedStatement` y un DAO por tabla | Hibernate, o que la app de gestión use la API | Es lo que pide el anteproyecto para esta parte, y con `PreparedStatement` el buscador no puede alterar el SQL |
| La contraseña se comprueba con jBCrypt, igual que la API | Pedir el login a la API | La app de gestión no depende de que la API esté encendida, y el hash es el mismo |
| Cada plantilla `.jrxml` lleva su propia consulta | Pasarle los datos desde Java | La plantilla se entiende sola y Java solo la rellena con una conexión |
| JasperReports 6.21 | JasperReports 7 | El formato `.jrxml` de la 6 es el que se explica en todos los tutoriales, y la 6.21 ya genera los PDF con OpenPDF |
| Las consultas en un `SwingWorker` | Hacerlas en el hilo de la interfaz | Mientras MySQL responde, la ventana no se congela |
| Copia con `mysqldump --result-file` y fotos en un `.zip` | Copiar a mano la carpeta de datos de MySQL | Funciona entre versiones de MySQL, con la API encendida y sin parar el servicio |

### Problemas y cómo se resolvieron

- **Al copiar la base de datos desde PowerShell, `mysqldump ... > copia.sql` estropea las tildes**, porque el `>` de PowerShell guarda en UTF-16. El script usa `--result-file`, y quité ese comando del manual de mantenimiento.
- **En PowerShell, `--result-file=(Join-Path ...)` no se une en un solo argumento.** Se arregló guardando la ruta antes en una variable.
- **En el informe de usuarios, "Santiago de Compostela" se cortaba.** Esas celdas crecen ahora hacia abajo cuando el texto no cabe.
- **En la tabla de anuncios, los precios salían como "45.00".** Ahora salen con coma decimal y el símbolo del euro.
- **La primera prueba real de las actualizaciones, con GitHub de verdad, sacó tres fallos** que las pruebas automáticas no veían, porque en ellas GitHub es simulado:
  - **El token de GitHub no veía las versiones publicadas**, porque al crearlo no se le dio el permiso *Contents: Read-only*. GitHub respondía 403, y ahora el manual lo explica paso a paso.
  - **La descarga del APK daba 401.** Al enviar el archivo por partes, Spring hace una segunda pasada interna asíncrona de la misma petición, y Spring Security volvía a pedir el token. Ahora esa pasada no se comprueba otra vez, porque los permisos ya se miraron en la primera.
  - **GitHub devolvía la ficha del archivo en vez del archivo**, porque la petición llevaba dos cabeceras `Accept`: `header()` añade y `setHeader()` sustituye. Además, ahora la conexión con GitHub se abre antes de empezar a responder, para que un fallo llegue al móvil como un error normal y no como un APK cortado.
  - Con eso arreglado, la actualización funcionó entera en el emulador, de la `versionCode` 2 a la 101, sin perder la sesión. Pero si Android pedía antes el permiso para instalar, al volver a la app el aviso ya no estaba. Ahora el aviso se queda abierto hasta que la app se actualiza.

---

## Ofertas en el chat y sin emails

**Rama:** `feature/ofertas-en-chat`.

### Qué se hizo

- **Ya no se comparte el email de nadie.** Antes, al aceptar una oferta, cada uno veía el email del otro. Ahora la API no lo envía nunca (solo el propio, en el perfil).
- **Las ofertas pasan por el chat, como en Vinted.** Al hacer, aceptar o rechazar una oferta, la API añade un mensaje de ese tipo (`OFERTA`, `OFERTA_ACEPTADA` u `OFERTA_RECHAZADA`) en la conversación entre comprador y vendedor, y la crea si no existía. También avisa a los compradores cuyas ofertas se rechazan solas al aceptar otra.
- **En la app,** la oferta se ve como una tarjeta (producto, importe, precio del anuncio y estado), y si me la han hecho a mí y está pendiente, tiene los botones de aceptar y rechazar. Las respuestas salen como un aviso en el centro. En el Buzón, el email se cambia por "Ir al chat".
- **Datos de prueba:** las 11 ofertas tienen sus mensajes en tres conversaciones, en orden y con las últimas sin leer.
- **Pruebas:** 4 nuevas en la API (los avisos llegan al chat con el autor correcto, y al aceptar se avisa también de las rechazadas) y 3 en la app (la tarjeta, aceptar desde el chat y que una tarjeta antigua se actualice al llegar la respuesta). Probado también en el emulador.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Los avisos de oferta son mensajes con un `tipo` y la oferta enlazada | Mezclar en la app la lista de ofertas con la de mensajes | Una sola lista ordenada por id, y el sondeo cada 3 segundos trae también las respuestas sin hacer nada más |
| El mensaje lleva la oferta con su estado actual | Copiar el estado en el mensaje | Así la tarjeta siempre sabe si se puede responder; si llega una respuesta nueva, la app actualiza las tarjetas anteriores de esa oferta |
| En `texto` se guarda el importe | Dejarlo vacío | Si se borra el anuncio, la oferta se borra con él (`ON DELETE SET NULL` en el mensaje) y el chat sigue pudiendo mostrar "Oferta de 40,00 €" |
| El Buzón se mantiene, con un botón al chat | Quitar las pestañas de ofertas | Es la forma rápida de ver todas las ofertas juntas, y aceptar sigue funcionando igual desde los dos sitios |

### Problemas y cómo se resolvieron

- **En las pruebas, `eq()` de Mockito devuelve null en Kotlin**, y el parámetro no admite null. Se añadió `igual()`, que hace lo mismo que `cualquiera()` pero devolviendo el valor.

---

## La app sale a internet con ngrok

**Rama:** `feature/servidor-ngrok`.

- **La dirección por defecto de la app es ahora la de ngrok** (`https://...ngrok-free.dev`), igual en Android y en iOS, así que pasó de `expect`/`actual` a una constante en `commonMain`. Así se puede pasar el APK a otras personas y funciona en cualquier red, sin tocar los ajustes.
- **Base de datos para usarla de verdad:** sin los datos de prueba, solo con el administrador y una cuenta real. `datos_prueba.sql` sigue en el repositorio para la demo y la defensa.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| ngrok con el dominio fijo gratuito | Abrir un puerto del router o alquilar un servidor | No hay que tocar el router, da HTTPS sin configurar certificados y la dirección no cambia |
| La dirección va escrita en el código | Pasarla al compilar con una propiedad de Gradle | Es una sola línea, fácil de encontrar y de explicar, y se puede cambiar en Ajustes > Avanzado |

---

## Cambiar la contraseña

**Rama:** `feature/cambiar-contrasena`.

- **API:** `PUT /api/auth/contrasena`, con la contraseña actual y la nueva. La nueva sigue las reglas del registro. Al cambiarla se guarda la hora en `tokens_validos_desde`, igual que al cerrar sesión, y se devuelve un token nuevo. Los fallos con la actual cuentan para el bloqueo por intentos, para que nadie con un token robado pueda adivinar la contraseña desde aquí.
- **App:** un botón **Cambiar contraseña** en **Ajustes > Cuenta**, que abre una pantalla con la actual y la nueva dos veces. El token nuevo se guarda, así que en este móvil se sigue conectado.
- **Pruebas:** 3 en la API (cambio correcto, tokens anteriores revocados y actual incorrecta) y 3 en la app.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Al cambiarla se cierran las demás sesiones | Dejar los tokens antiguos vivos | Si alguien cambia la contraseña porque cree que se la han robado, el ladrón tiene que perder el acceso |
| La API devuelve un token nuevo | Obligar a volver a iniciar sesión | El usuario que la cambia no tiene por qué salir de la app |

---

## Foto de perfil

**Rama:** `feature/foto-perfil`.

- **Base de datos:** columna `foto` en `usuario`, con el nombre del archivo, igual que la foto de los objetos de la biblioteca. En la base de datos real se añadió con un `ALTER TABLE`, sin tocar los datos.
- **API:** `POST` y `DELETE /api/usuarios/me/foto`, y `GET /api/usuarios/{id}/foto`, que es pública como el resto del perfil. La foto pasa por las mismas comprobaciones que las demás (tipo y primeros bytes del archivo). Todos los datos de usuario que se ven desde fuera salen ahora de un solo sitio, `Usuario.aResumen()`, y traen `fotoUrl`.
- **App:** un componente `Avatar` que enseña la foto o, si no hay, la inicial, y que sustituye a la inicial en el perfil, el perfil público, el detalle del anuncio, el chat y los amigos. En **Editar perfil** se elige de la galería o de la cámara y se sube al momento.
- **Pruebas:** 4 en la API y 3 en la app. Probado también a través de ngrok y en el emulador.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| El nombre del archivo va en la URL de la foto (`?v=...`) | Una URL fija por usuario | El móvil guarda las fotos en caché; si la URL no cambiara, seguiría enseñando la foto antigua |
| La foto se guarda en cuanto se elige | Esperar a pulsar "Guardar" | Es lo que espera quien cambia una foto, y no depende de que el nombre o la ciudad sean válidos |
- **Valoraciones en mi perfil:** hasta ahora, en mi perfil solo se veía la media de las valoraciones de mi biblioteca; los comentarios solo salían en el perfil público. Ahora mi perfil los enseña también, con la misma fila (`FilaValoracion`, que pasó a los componentes compartidos) y la foto de quien valora.
- **Emulador:** actualizado a Android 17 (API 37), que es para el que se compila la app. Al cambiar de versión de Android hubo que borrar los datos del emulador.
- **Del comentario al perfil y fotos con zoom:** cada valoración lleva al perfil de quien la hizo. Al tocar una foto de perfil se abre `VisorFoto`, a pantalla completa, con zoom al pellizcar o con doble toque. El zoom se hace con `detectTransformGestures` y `graphicsLayer`, sin librerías nuevas. En la prueba en el emulador se vio que, al ampliar una foto clara, la X blanca de cerrar desaparecía; ahora lleva un fondo oscuro semitransparente.

---

## Contraofertas y notificaciones

**Rama:** `feature/contraofertas-y-notificaciones`.

### Qué se hizo

- **Contraofertas.** Nuevo estado `CONTRAOFERTA` en las ofertas, con el precio en la columna `contraoferta`, y un tipo de mensaje del mismo nombre en el chat. Aceptar y rechazar los usa ahora "quien tenga que responder" (`Oferta.quienResponde`): el vendedor si está pendiente, y el comprador si hay contraoferta. El aviso del chat lo escribe quien da el paso, y en el texto va el importe de ese paso.
- **Notificaciones dentro de la app.** `GET /api/notificaciones` devuelve cuatro números con cuatro consultas `COUNT`. La app los pide cada 15 segundos mientras está delante y al cambiar de pantalla, y los enseña con un punto (`Contador`, un `Badge` de Material 3) en el menú, las pestañas del Buzón y "Amigos".
- **Avisos del móvil en Android.** `AvisosWorker`, con WorkManager, pide los mismos números cada 15 minutos y, si alguno ha subido, publica una notificación del sistema. Los últimos números se guardan en el móvil para avisar solo de lo nuevo, y con la app delante no se avisa.
- **Pruebas:** 4 en la API (contraofertar, quién puede, aceptar y rechazar la contraoferta) y 4 en la app. Probado en el emulador con dos cuentas: el punto en el menú y en las pestañas, la tarjeta de contraoferta en el chat y aceptarla desde ahí.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Una sola ronda: el vendedor contraoferta y el comprador acepta o rechaza | Regateo sin fin, con contraofertas de los dos | Es lo que hace Vinted y se explica en una frase. Si el comprador quiere otro precio, puede hacer una oferta nueva |
| Los mismos endpoints de aceptar y rechazar para los dos | Endpoints aparte para el comprador | La regla de quién responde está en un solo sitio, y la app no tiene que saber a cuál llamar |
| Avisos con WorkManager cada 15 minutos | Notificaciones push con Firebase | Firebase obliga a crear un proyecto de Google, configurar claves en el servidor y en la app, y en iOS un certificado de Apple. Para este proyecto, 15 minutos de retraso es aceptable. Queda como mejora |
| Los avisos del móvil solo en Android | Hacerlos también en iOS | En iOS las tareas en segundo plano las decide el sistema y no se pueden probar sin un iPhone; las notificaciones dentro de la app sí funcionan en los dos |

### Problemas y cómo se resolvieron

- **WorkManager no deja forzar un trabajo periódico antes de su hora** con `cmd jobscheduler run`: lo vuelve a programar. Una vez pasados los 15 minutos sí se puede forzar, y así se probó (`cmd jobscheduler run -f -n androidx.work.systemjobscheduler <paquete> <id>`).

---

## Favoritos al día y avisos de precio

**Rama:** `feature/favoritos-al-dia`.

- **El fallo:** los favoritos se ponían al día con la API solo al crear su ViewModel, que sigue vivo mientras la app está abierta; al volver a la pestaña no se actualizaban. Además no guardaban el estado del anuncio, así que uno vendido seguía pareciendo disponible. Ahora se actualizan cada vez que se abre la pestaña, y guardan el estado.
- **Precio de antes:** si el precio cambia, se guarda el anterior en `precioAnterior` y la tarjeta enseña "Bajó de 50,00 € a 40,00 €" (o "Subió...").
- **Avisos:** la misma comprobación de cada 15 minutos de Android pone al día los favoritos y avisa de cada cambio de precio.
- **Base de datos local, versión 2:** dos columnas nuevas en `favorito`. Room hace la migración solo (`AutoMigration`), a partir de los esquemas que exporta en `composeApp/schemas`, y nadie pierde sus favoritos al actualizar la app.
- **Pruebas:** 3 del repositorio de favoritos (bajada de precio, sin cambios y anuncio borrado).

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Los favoritos siguen en el móvil y es el móvil el que mira los precios | Guardar los favoritos en el servidor y avisar desde allí | Los favoritos ya eran locales (se ven sin conexión), y así no hace falta tocar la API ni la base de datos del servidor |
| `AutoMigration` de Room | Borrar la base de datos local al cambiar de versión | Solo se añaden columnas con valor por defecto, que es justo el caso que Room migra solo, y no se pierde nada |

---

## Datos al día y reseñas desde el feed

**Rama:** `feature/favoritos-al-dia` (sigue a la de contraofertas y notificaciones).

- **Datos al día:** muchas pantallas cargaban solo la primera vez que se abrían (`LaunchedEffect(Unit)`), y al volver a la app se seguían viendo datos viejos. Ahora cargan con `LifecycleEventEffect(ON_RESUME)`, que se lanza al abrir la pantalla y cada vez que la app vuelve a primer plano. El Buzón y la lista de conversaciones, además, se recargan cuando cambian los contadores de notificaciones, y se pueden recargar deslizando hacia abajo (`ZonaRecargable`), igual que el catálogo y el feed. El catálogo se pone al día sin que se note, y si falla se siguen viendo los anuncios de antes.
- **Reseñas desde el feed:** botón "Reseñar un juego" en Inicio > Reseñas, con el mismo formulario que "Mis reseñas". Al guardar, el feed se recarga.
- **Permisos:** la app solo pide el de notificaciones. La galería es el selector de fotos del sistema y la cámara es la app de cámara del sistema: ninguno de los dos necesita permiso, y pedir permisos que no se usan es justo lo que hace que Play Protect desconfíe. Comprobado en el emulador: el botón "Cámara" abre la cámara sin preguntar nada.
- **Avisos del móvil, comprobado:** con la app en segundo plano, al llegar un mensaje nuevo Android muestra "Tienes mensajes nuevos". La prueba de la noche anterior no llegó a avisar porque el emulador se cerró por falta de memoria antes de la siguiente comprobación.
- **Favoritos, comprobado en el emulador:** al bajar el precio de un anuncio guardado, su tarjeta dice "Bajó de 30,00 € a 25,00 €".

---

## Confirmación del email

**Rama:** `feature/confirmar-email`.

- **API:** el registro crea la cuenta sin confirmar (`usuario.email_confirmado`) y envía un código de 6 cifras con Spring Mail desde una cuenta de Gmail del proyecto (`soporte.gametrader@gmail.com`). Del código solo se guarda el hash BCrypt, su caducidad (15 minutos) y los fallos (máximo 5). `POST /api/auth/confirmar` devuelve el token, y `POST /api/auth/reenviar-codigo` envía otro, como mucho uno por minuto. Sin confirmar no se puede iniciar sesión (403 con `cuenta = "sin_confirmar"`). Si el correo no sale, el registro responde 503 y no se crea la cuenta.
- **App:** pantalla del código después del registro, y también al intentar entrar con una cuenta sin confirmar. Solo admite 6 cifras, y tiene el botón "Enviar otro código".
- **Base de datos real:** cuatro columnas nuevas en `usuario` con `ALTER TABLE`. Las cuentas que ya había quedan confirmadas.
- **Contraseña de Gmail:** es una contraseña de aplicación (no la de la cuenta), guardada solo en `api/config/application.yml`, que Git ignora. Probada enviando un correo de prueba por SMTP.
- **Pruebas:** 8 en la API (registro, login sin confirmar, código bueno, fallos, caducidad, reenvío, email inexistente y fallo del correo) y 6 en la app.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Código de 6 cifras | Enlace en el correo | La app no tiene página web: un enlace necesitaría una web que lo abriera, y dependería de que la dirección de ngrok no cambie |
| Guardar los fallos aunque la respuesta sea un error (`noRollbackFor`) | Dejar que la transacción los deshaga | Si no, se podrían probar códigos sin límite |
| Reenviar responde igual exista o no la cuenta | Decir "ese email no existe" | Así nadie puede usarlo para averiguar qué emails tienen cuenta |

---

## Bloque A · Mejoras de uso

**Rama:** `feature/mejoras-uso`.

- **Límites de texto:** un solo sitio con los límites (`modelo/Limites.kt`), iguales que las columnas de `schema.sql` y que los `@Size` de la API. `CampoTexto` y `CampoEscribir` no dejan escribir más (tampoco al pegar) y enseñan el contador, que se pone del color de error al llegar al máximo.
- **Chat:** la barra de arriba lleva la foto y el nombre del otro, y al tocarlos se abre su perfil (y desde ahí, su foto en grande).
- **Visor de fotos:** `VisorFotos` con `HorizontalPager` para deslizar entre fotos, zoom con dos dedos y doble toque. El gesto de zoom solo se queda con el dedo cuando la foto está ampliada; si no, el deslizamiento pasa al carrusel. Se abre desde la galería del anuncio, las fotos de la biblioteca y las de perfil.
- **Búsquedas recientes:** las 10 últimas, guardadas en las preferencias del móvil (Room) como JSON. Se guardan al pulsar "Buscar" o al abrir un resultado, y se borran al cerrar sesión.
- **Desplegables con buscador:** al abrir el desplegable se puede escribir, y la lista se filtra por nombre o fabricante.
- **Servidor caído:** el cliente de la API distingue "sin internet" (lo dice Android con `NET_CAPABILITY_VALIDATED`) de "servidor apagado" (hay red pero no responde, o contesta ngrok con su cabecera `ngrok-error-code`). Un aviso fijo arriba lo dice, con "Reintentar", y comprueba `/api/version` cada 5 segundos hasta que vuelve.
- **Nombre de usuario:** antes solo había nombre visible. Ahora hay `nombre_usuario` único (de 3 a 30 caracteres, en minúsculas). La colación de MySQL no distingue mayúsculas, así que el `UNIQUE` tampoco. Las cuentas que ya existían recibieron uno a partir de su nombre (por ejemplo, Rubén pasó a `@ruben`); no había nombres repetidos ni en los datos de prueba ni en los reales.
- **Pruebas:** 4 en la API y 14 en la app.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Saber si hay internet preguntando a Android | Hacer una petición a una web conocida (Google) | No se manda nada a terceros y es inmediato. En iOS se da por hecho que hay internet |
| Búsquedas recientes en las preferencias | Una tabla nueva en Room | Son 10 textos: no merecen tabla ni migración |
| Nombre de usuario en minúsculas y sin tildes | Permitir mayúsculas y tildes | Evita que "Laura" y "laura" parezcan distintos, y se escribe igual en cualquier teclado |

---

## Bloque B · Reservas y deseos

**Rama:** `feature/reservas-y-deseos`.

- **Cancelar reservas:** nuevo estado `CANCELADA` en las ofertas, con `motivo_cancelacion`, y un tipo de mensaje `OFERTA_CANCELADA` en el chat. Pueden cancelar el comprador y el vendedor, solo si la oferta está aceptada y el anuncio no se ha vendido. El anuncio vuelve a `DISPONIBLE`. En la app, el botón "Cancelar reserva" del Buzón pide confirmación y deja escribir un motivo.
- **Avisos:** tabla `aviso` para lo que no es un mensaje ni algo pendiente: una reserva que te cancelan, o un anuncio nuevo de un juego de tu lista de deseos. La lista de deseos ya existía y va por producto, así que un anuncio coincide si es del mismo producto (mismo título y plataforma). Al publicarlo, la API avisa a quien lo desea, menos al vendedor. En la app, "Avisos" en el Perfil con su contador (que también suma en el menú), y en Android otra notificación del sistema.
- **Base de datos real:** `ALTER TABLE` en `oferta` y `mensaje`, y la tabla `aviso` nueva, sin tocar los datos.
- **Pruebas:** 3 en la API (cancelar, quién puede y avisar a quien desea el juego) y 2 en la app.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Tabla de avisos guardados | Contar las reservas canceladas como "pendientes" | Una cancelación no es algo que haya que hacer, es algo que hay que saber. Con una tabla se ve la lista, se marca como leída y sirve también para los avisos de los reportes |
| La app forma el texto del aviso según el tipo | Guardar el texto ya escrito | Así sale en el idioma de cada uno (castellano o gallego) |

---

## Bloque C · Correo

**Rama:** `feature/cambio-email`.

- **Correo en el `.env`:** las variables `CORREO_*` (servidor, puerto, usuario, contraseña, remitente y soporte) se leen de `api/.env`, que Spring carga solo con `spring.config.import: optional:file:.env[.properties]`. La cuenta de Gmail que estaba en `config/application.yml` se ha pasado al `.env`, y en el repositorio solo queda la plantilla `.env.example` con las dos opciones (Gmail y Mailpit).
- **Mailpit:** `docker-compose.yml` en la raíz con el servicio `mailpit` (SMTP en el 1025 y web en el 8025). Este portátil no tiene Docker, así que se documenta también cómo usar `mailpit.exe` sin instalar nada. Cuando se haga la fase 9 (servidor con Docker), MySQL y la API se añaden al mismo archivo.
- **Cambiar el email:** columna `email_pendiente` en `usuario`. `POST /api/auth/email` (email nuevo y contraseña actual) guarda el pendiente y envía el código al email nuevo; `POST /api/auth/email/confirmar` lo comprueba, cambia el email y avisa al antiguo. El código reutiliza los campos de la confirmación del registro (hash, caducidad e intentos), y la comprobación del código, de la contraseña y del minuto de espera son ahora funciones comunes de `AuthService`. En la app, "Cambiar email" en Ajustes > Cuenta, con los dos pasos en la misma pantalla.
- **Base de datos real:** `ALTER TABLE usuario ADD COLUMN email_pendiente`, sin tocar los datos.
- **Pruebas:** 9 en la API (contraseña, email repetido, espera, código bueno, malo y caducado, aviso que no sale) y 4 en la app.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Código de 6 cifras | Enlace de verificación por email | Es lo mismo que ya usa el registro, y un enlace necesitaría una web pública que abra la app |
| Reutilizar los campos del código del registro | Una tabla de códigos aparte | Una cuenta confirmada ya no usa esos campos, y así no hay tablas nuevas |
| Pedir la contraseña actual | Solo la sesión iniciada | Quien coja el móvil desbloqueado no puede quitarle la cuenta al dueño |
| Si el aviso al antiguo no sale, el cambio se queda | Deshacer el cambio | El email nuevo ya se ha comprobado; el fallo queda en el log |
| `.env` cargado por Spring | Variables de entorno del sistema | Se edita como un archivo, vale igual con y sin Docker, y Git lo ignora |

---

## Arreglo · Girar las fotos

**Rama:** `fix/girar-fotos`.

- Algunos móviles guardan las fotos de la cámara de lado. FileKit ya endereza las que traen la orientación en sus datos EXIF, pero no todas la traen bien, así que se puede girar a mano cualquier foto antes de subirla: un botón con una flecha en cada foto nueva del anuncio y de la biblioteca, y una vista previa con **Girar** para la foto de perfil (que se sube nada más elegirla).
- El giro es lo único que depende de la plataforma (`expect fun girarFoto`): en Android con `Bitmap` y `Matrix`, y en iOS con Skia, la librería con la que Compose ya dibuja. Falta comprobarlo en el Mac.
- **Error "La ruta no existe" al confirmar el cambio de email:** no era de la app. La API que estaba en marcha se arrancó antes de fusionar el bloque C y no tenía las rutas nuevas. Basta con reiniciarla desde `main`.
- **Pruebas:** 1 en la app (la foto girada sustituye a la original sin moverse de sitio). Probado en el emulador.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Girar a mano | Solo corregir con el EXIF | FileKit ya usa el EXIF; cuando falla es porque el móvil lo guarda mal, y ahí solo vale que el usuario la gire |
| Skia en iOS | `UIImage` y `UIGraphicsImageRenderer` | Es menos código y Compose ya trae Skia, sin añadir dependencias |

---

## Arreglo · Correos lentos

**Rama:** `fix/correo-lento`.

- **Problema:** al registrarse desde el móvil, el correo con el código llegaba pero la app daba error y no pasaba a la pantalla del código. La petición tardaba 18 segundos y, por ngrok y con datos móviles, el móvil se cansaba de esperar.
- **Causa:** con un volcado de hilos (`jstack`) durante el registro se vio que no tardaba Gmail, sino Java: para el `Message-ID` de cada correo pregunta a Windows el nombre completo del equipo, y esa consulta tardaba unos 12 segundos.
- **Solución:** `mail.from` (el remitente) y `mail.smtp.localhost` en la configuración del correo, para que no tenga que preguntarlo. El registro pasa de 18 a 2 o 3 segundos.
- Se borraron de la base de datos real las cuentas de prueba sin confirmar que se crearon al investigarlo.

---

## Bloque D · Reportes

**Rama:** `feature/reportes`.

- **Base de datos:** tablas `reporte` (autor, tipo, anuncio o usuario reportado, motivo, asunto, descripción, estado y nota interna) y `reporte_foto`, y dos tipos de aviso más (`REPORTE_RESUELTO` y `REPORTE_DESCARTADO`). Aplicado en la base de datos real sin tocar los datos.
- **API:** `POST /api/reportes` en multipart (los datos en JSON y hasta 3 fotos en la misma petición) y `GET /api/reportes/mios`. Los motivos que admite cada tipo están en el propio enum `TipoReporte`, así que la regla vive en un solo sitio. Las fotos se guardan con `AlmacenFotos`, igual que las de los anuncios. Al crear el reporte se envía un resumen a `CORREO_SOPORTE`; si falla, se guarda igual y se apunta en el log.
- **App:** la bandera en el detalle de un anuncio y en un perfil público (no en los propios), "Mis reportes" en el Perfil con el botón "Informar de un problema", el formulario con el motivo en un desplegable, contadores de caracteres y fotos que se pueden girar, y los avisos de reporte cerrado, que abren "Mis reportes".
- **Quién cierra los reportes:** el panel de escritorio (bloque E), que trabaja con JDBC; por eso es el panel el que crea el aviso al cerrar uno.
- **Pruebas:** 7 en la API (motivos por tipo, "Otro", reportarse a uno mismo, fotos, límite diario, correo que falla) y 5 en la app. Probado contra la API real con una foto y en el emulador.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Datos y fotos en una sola petición multipart | Crear el reporte y subir las fotos después | El correo al soporte sale con todo, y no quedan reportes a medias si falla una foto |
| Límite de 5 reportes al día | Sin límite | Evita que alguien llene el buzón de soporte |
| Nota interna en el reporte | Una tabla de comentarios | Basta con una nota que el administrador va completando |

---

## Arreglo · Repetir un registro cortado

**Rama:** `fix/registro-sin-confirmar`.

- Cuando el registro se cortaba (el móvil se cansaba de esperar al correo), la cuenta quedaba creada sin confirmar y, al repetirlo, la API decía que el email ya existía: no había forma de llegar a la pantalla del código salvo iniciando sesión.
- Ahora, si el email es de una cuenta sin confirmar, el registro la rehace con los datos nuevos y responde como la primera vez. Si el código se envió hace menos de un minuto, sigue valiendo y no se manda otro.
- No se le quita la cuenta a nadie: sin el código que llega a ese correo, no se puede entrar.
- **Pruebas:** 3 más en la API.

---

## Bloque E · Panel de escritorio

**Rama:** `feature/panel-escritorio`.

- **Panel único:** `VentanaPrincipal` deja las pestañas y pasa a un menú lateral con botones grandes y un `CardLayout` a la derecha. Administración conserva las tres pestañas de antes, sin cambios, más la columna @usuario.
- **Servidor:** `ServidorApi` (sin interfaz, para poder probarla) comprueba `/api/version` con `HttpClient`, arranca la API con `ProcessBuilder` (`java -jar` con el mismo Java del panel, o `docker compose up -d`) y lee las últimas 300 líneas del log. En modo jar, la salida va a `logs/api.log` y el número de proceso a `logs/api.pid`, con el que se para aunque el panel se haya cerrado entre medias. Si la API se arrancó desde otro sitio (el IDE), el panel no la para y lo explica.
- **Tickets:** `ReporteDAO` lista los reportes con sus datos (autor, anuncio y vendedor, o usuario reportado), lee las fotos de la carpeta de fotos de la API y guarda el estado y la nota. Al cerrar un reporte inserta el aviso `REPORTE_RESUELTO` o `REPORTE_DESCARTADO` en la misma transacción. Acciones rápidas: bloquear (reutiliza `UsuarioDAO.cambiarBloqueo`) y retirar el anuncio (`estado = 'RETIRADO'`).
- **Probado:** con un programa de prueba en local se abrió el panel contra la base de datos real, se vio el ticket con su foto, se cerró y la API devolvió el aviso al usuario. Después se borraron el reporte, su foto y el aviso.
- **Pruebas:** 5 nuevas (comandos y log del servidor, cuándo se avisa y a quién se bloquea).

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Menú lateral con `CardLayout` | Más pestañas | Con tres secciones grandes, los botones se ven mejor y Administración sigue igual por dentro |
| Comprobar el servidor por `/api/version` | Mirar si el proceso existe | Lo que importa es que responda; además vale aunque se haya arrancado fuera del panel |
| Las fotos de los tickets se leen del disco | Descargarlas de la API | El panel ya trabaja en el mismo ordenador que la API y con su carpeta de fotos, como al borrar anuncios |

---

## Cierre de la versión 1.3.0

**Rama:** `release/1.3.0`.

- **Número:** 1.3.0. Son funcionalidades nuevas que no rompen nada a quien ya usa la app (la 1.2.0 era la última publicada), así que sube el número de en medio. La app, iOS, la API y el panel llevan desde ahora el mismo número. Las fases planificadas (10 a 14) pasan una versión hacia delante.
- **Base de datos:** `database/migraciones/1.3.0.sql` pasa una base de datos de la 1.2.0 a la 1.3.0 sin perder datos. Se probó con una copia de la 1.2.0 con sus datos de prueba, comparándola después columna a columna con una creada con el `schema.sql` actual: 127 columnas iguales.
- **Documentación:** CHANGELOG, memoria (alcance, requisitos RF-27 a RF-31, tablas, API, seguridad, pruebas, despliegue y conclusiones), manual de usuario, manual de mantenimiento y guía para mover el servidor.
- **Dos fallos que salieron al pasar el `build` completo:** siete nombres de pruebas con comas, que Kotlin/Native no admite (en Android no fallaban, por eso no se vio antes), y una carrera en el registro y en Editar perfil: si se pulsaba "Registrarse" antes del medio segundo de espera, la comprobación del @usuario llegaba después y borraba el error que había dado la API. Ahora, al enviar, se cancela la comprobación pendiente.
- **Comprobado:** `build` pasa en `api` (136 pruebas), `app` (115) y `admin` (14); `GET /api/version` del `.jar` nuevo devuelve 1.3.0; ningún secreto en el repositorio; mismas claves de texto en castellano y gallego.

**De la lista final de `docs/version-1.0.md` (apartado 9), hay que repetir:**

| Casilla | Por qué | Estado |
| --- | --- | --- |
| `./gradlew build` pasa | Hay código nuevo en las tres partes | Hecho |
| Las 15 pruebas manuales en el emulador | La 1 (registrarse) ahora pide el código del correo, y la 7 y la 8 (ofertas) tienen contraofertas | Pendiente |
| La app compila y arranca en iOS | Hay código nuevo solo de iOS (girar fotos con Skia) que no se puede comprobar en Windows | Pendiente, en el Mac |
| Ningún texto sin traducir al gallego | Muchos textos nuevos | Claves comprobadas; falta mirar las pantallas nuevas en gallego |
| Ninguna contraseña, clave ni keystore en el repositorio | El correo tiene contraseña nueva (en `.env`) | Hecho |
| Datos de demostración que se restauran en un paso | `datos_prueba.sql` cambió (@usuario) | Pendiente, en una base de datos que no sea la real: `restaurar-demo.ps1` borra todo |
| El `.jar` arranca solo con variables de entorno | Hay variables nuevas (`CORREO_*`) | Pendiente |
| Versión en la app, iOS y la API, y `/api/version` | Sube a 1.3.0 | Hecho |
| READMEs, CHANGELOG, diario y capturas al día | Pantallas nuevas | Textos hechos; faltan capturas de las pantallas nuevas |
| Ramas fusionadas, etiqueta y *release* con el APK | Nueva versión | Falta la etiqueta `v1.3.0`, cuando se dé el visto bueno |

No hace falta repetir "todas las funcionalidades del apartado 1" ni "los requisitos de la plantilla": ya estaban cumplidos y la 1.3 solo añade.

---

## Arreglo · Botones de la barra amontonados

**Rama:** `fix/menu-reportar`.

- En el detalle de un anuncio, el corazón de favoritos y la bandera de reportar salían pegados a la izquierda, uno encima del otro, y sin el título. La causa: `BarraSecundaria(...) { ... }` pasaba el bloque al último parámetro, que era `cabecera` (el título), y no a `acciones`. Ahora `acciones` es el último parámetro, y el título y los botones vuelven a su sitio. Pasaba también en el perfil público.
- Además, "Reportar" va ahora dentro de un menú "⋮", a la derecha del corazón, para no pulsarlo sin querer.

---

## Peticiones de desbloqueo

**Rama:** `feature/peticiones-desbloqueo`.

- Un usuario bloqueado no puede entrar, así que la petición se hace desde el login: `POST /api/auth/desbloqueo` es pública y la cuenta se demuestra con el email y la contraseña (los fallos cuentan para el bloqueo por intentos). Solo una pendiente a la vez y una al día. Al soporte le llega un correo.
- El 403 de una cuenta bloqueada dice ahora cómo va su última petición (`errores.peticion` y `errores.respuesta`), y la app lo enseña en un recuadro con el botón "Pedir el desbloqueo". Así el usuario sabe si sigue pendiente o qué le contestaron, sin necesitar correo ni sesión.
- Tabla `peticion_desbloqueo`, añadida también a `migraciones/1.3.0.sql` (la 1.3.0 aún no tiene etiqueta) y a la base de datos real.
- En el panel, la sección **Desbloqueos**: aceptar desbloquea al usuario en la misma transacción, y desbloquear desde Usuarios da por aceptada su petición pendiente.
- **Probado** contra la API con un usuario temporal: login bloqueado, contraseña mala (401), petición (204), login con "PENDIENTE", segunda petición (409), aceptarla con el DAO del panel y entrar. Después se borró el usuario.
- **Pruebas:** 6 en la API y 3 en la app.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| La respuesta se ve al intentar entrar | Enviarla por correo | No depende de que el correo llegue, y es donde el usuario la va a buscar |
| Una petición pendiente como mucho, y una al día | Sin límite | Evita que alguien llene la lista o el buzón de soporte |

---

## El panel como programa de Windows

**Rama:** `feature/exe-panel`.

- Tarea `exe` en `admin/build.gradle.kts` con **jpackage** (viene con el JDK): crea una carpeta con `Game Trader Gestion.exe` y su propio Java, unos 145 MB. El icono es el de la app, convertido a `.ico` metiendo el PNG dentro del archivo, que Windows admite.
- `Configuracion` busca `config.properties` en la carpeta de arranque y, si no está, junto al `.exe` (jpackage pasa su ruta en la propiedad `jpackage.app-path`). Así funciona aunque se abra desde un acceso directo.
- En este ordenador está en `%LOCALAPPDATA%\Programs\Game Trader Gestion`, con un acceso directo en el escritorio y un `config.properties` con rutas absolutas. Probado: se abre desde el acceso directo.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Carpeta con el `.exe` (`app-image`) y un acceso directo | Instalador `.msi` o `.exe` | El instalador necesita WiX; la carpeta funciona igual y se copia tal cual |
| Java incluido | Pedir que se instale Java | Se abre con doble clic en cualquier Windows |

---

## Versión para el ordenador

**Rama:** `feature/version-escritorio`.

- Nuevo destino `jvm("escritorio")` en `composeApp`. Todo el código común (pantallas, ViewModels, API, Room) se usa tal cual; en `escritorioMain` solo va lo propio del ordenador: sesión cifrada con DPAPI (el cifrado de Windows, con JNA), Room en `%APPDATA%\GameTrader`, OkHttp, idioma, sonido con Java, girar fotos con Skia (como en iOS) y el punto de entrada con la ventana.
- La cámara pasa a una función `expect` (`rememberLanzadorCamara`) que en el ordenador devuelve null: las cuatro pantallas con fotos esconden el botón y "Galería" ocupa todo el ancho.
- **Fallo encontrado al probarla:** al iniciar sesión, la app se caía porque la ruta `RutaReportar` llevaba un enum, y la navegación solo sabe pasar enums en Android. En iOS habría pasado lo mismo. Ahora el tipo va como texto.
- **Instalador:** el plugin de Compose (`packageExe`) crea `Game Trader-1.3.0.exe` con jpackage y WiX, que Gradle se descarga solo. Lleva su propio Java, se instala para el usuario sin permisos de administrador y crea accesos directos.
- **Probado** en una ventana y en la versión empaquetada: login, sesión recordada al volver a abrir, catálogo en cuadrícula, anuncio en dos columnas y Vender sin botón de cámara. Las 118 pruebas pasan también en el destino de escritorio.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Un destino más del mismo módulo | Un proyecto aparte para el ordenador | Así se comparte todo el código y las pruebas pasan en los tres sistemas |
| DPAPI para la sesión | Guardarla en un archivo sin cifrar | Es lo que usa Windows para guardar secretos de cada usuario, igual que el llavero en iOS |
| El código de girar fotos repetido en iOS y en el ordenador | Un conjunto de fuentes compartido solo por los dos | Son 15 líneas; un conjunto de fuentes más complicaría el Gradle más de lo que ahorra |
| Sin notificaciones del sistema ni actualizaciones automáticas | Hacerlas ya | Los avisos se ven dentro de la app; se pueden añadir más adelante |

---

## Arreglo · Instalar dentro de una carpeta GameTrader

**Rama:** `fix/instalador-carpeta`.

- Con el diálogo estándar de WiX, al elegir una carpeta la app se instalaba suelta en ella. Ahora, al pulsar "Siguiente" o "Aceptar" en el explorador de carpetas, si la ruta no termina en `GameTrader` se le añade, y se ve en la pantalla antes de instalar.
- Se hace con cuatro `Publish` en un bloque `<UI>` de una copia de la plantilla `main.wxs` del JDK (`composeApp/escritorio/wix/`), con orden 0 para que vayan antes de `SetTargetPath` (orden 1). El plugin de Compose vacía la carpeta de recursos de jpackage y no deja pasar una plantilla propia, así que el instalador lo crea una tarea propia, `instaladorWindows`, que llama a jpackage con la app de `createDistributable` y el WiX que descarga el plugin.
- **Comprobado:** en la tabla `ControlEvent` del MSI están las cuatro acciones con orden 0, y en una instalación de verdad, escribiendo una carpeta sin `GameTrader`, al volver atrás la ruta ya lo lleva, al pulsar otra vez "Siguiente" no se repite y la app queda en `<carpeta>\GameTrader`. Después se desinstaló.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Plantilla de WiX propia con jpackage | Cambiar a Inno Setup, que lo hace solo | Habría que instalar otra herramienta; con cuatro líneas de WiX basta |

---

## Arreglo · La app de escritorio a pantalla completa

**Rama:** `fix/escritorio-pantalla-completa`.

- Maximizada en un monitor ancho (2576 px), las pantallas, pensadas para móvil y tablet, se estiraban de borde a borde: interruptores pegados a la derecha, líneas que cruzaban toda la pantalla y textos perdidos en una esquina.
- En `App.kt`, todo el contenido va ahora en una columna centrada de 1200 dp como mucho, y el fondo cubre el resto de la ventana. Se hace una sola vez en la raíz, en vez de pantalla por pantalla. En el móvil y en la tablet no cambia nada, porque no llegan a ese ancho.
- **Probado** maximizando la ventana: el perfil, el formulario de reportar y el catálogo (seis columnas de tarjetas) se ven centrados.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Ancho máximo en la raíz de la app | Adaptar cada pantalla | Un solo cambio arregla todas, también las que se añadan después |

---

## Arreglo · Volver a crear el instalador

**Rama:** `fix/instalador-regenerar`.

- La tarea `instaladorWindows` fallaba la segunda vez (`AccessDeniedException`): jpackage deja el instalador de solo lectura y la tarea no podía borrarlo antes de crear el nuevo. Ahora le quita ese atributo antes de borrarlo.

---

## Avanzado, escondido

**Rama:** `feature/avanzado-oculto`.

- La sección **Avanzado** de Ajustes (URL, usuario y contraseña del servidor) confundía a quien solo usa la app, que ya trae la dirección del servidor. Se pidió quitarla, pero es un requisito de la plantilla ("preferencias de conexión"), así que se esconde en vez de borrarla: aparece al tocar 7 veces el número de versión, como las opciones de desarrollador de Android. También se ve si ya había otra dirección guardada, para poder volver a la de siempre.
- El número de versión sale al final de Ajustes con una función `expect` nueva, `nombreVersionInstalada()`: el `versionName` en Android, `CFBundleShortVersionString` en iOS y la propiedad `jpackage.app-version` en el ordenador.
- **Probado** en el emulador: sin tocar la versión no aparece "Avanzado"; tras 7 toques, sí.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Esconderla tras 7 toques en la versión | Borrarla | Es un requisito de la plantilla: así se cumple y se puede enseñar en la defensa, pero los usuarios no la ven |

---

## Pasar las fotos en el ordenador

**Rama:** `feature/fotos-escritorio`.

- En el ordenador no se podían pasar las fotos de un anuncio: el carrusel se desliza con el dedo, y con el ratón no responde igual. Ahora salen flechas a los lados de la foto (`FlechasFotos`), en el detalle y en el visor a pantalla completa, y en el visor también funcionan las teclas ← y →. La izquierda no sale en la primera foto ni la derecha en la última.
- Las flechas solo salen en el ordenador, con una constante `expect` nueva, `CON_RATON`: en el móvil se siguen pasando deslizando, sin nada encima de la foto.
- **Pruebas de interfaz de escritorio:** `escritorioTest` tiene ahora `compose.desktop.uiTestJUnit4`, con el que Compose dibuja sin ventana y se pulsa como un usuario. 3 pruebas de las flechas, sin tener que mover el ratón del ordenador.
- **Dos pruebas intermitentes arregladas** (`CambiarEmail` y `CambiarContrasena`): comprobaban las preferencias justo al acabar el ViewModel, pero se ven un instante después. Ahora esperan a que lleguen.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Flechas solo en el ordenador | Flechas en todas las plataformas | En el móvil se desliza con el dedo y las flechas taparían la foto |
| Prueba de interfaz sin ventana | Probarlo a mano moviendo el ratón | No depende de que nadie esté usando el ordenador y queda como prueba |

---

## La versión de escritorio se actualiza sola

**Rama:** `feature/actualizacion-escritorio`.

- **GitHub Actions:** un segundo trabajo en `windows-latest` (jpackage solo crea instaladores de Windows en Windows), después del APK, crea el instalador con `-PcodigoVersion` y lo sube a la misma versión `apk-<código>` con `gh release upload`.
- **Versión:** el instalador pasa a ser `1.3.<código>`, con el mismo código que el APK. Windows Installer solo sustituye una instalación por otra si el número sube, así que no podía ir siempre `1.3.0`. La app lo lee de la propiedad `jpackage.app-version` (comprobado en el `.cfg` del lanzador) y saca el código del último número.
- **API:** `PlataformaActualizacion` (ANDROID con `.apk`, ESCRITORIO con `.exe`); `GET /api/actualizacion?plataforma=escritorio` y `GET /api/actualizacion/escritorio`. Sin el parámetro sigue siendo Android, para no romper las apps que ya están instaladas. Se guarda en memoria la respuesta de GitHub y se lee para cada plataforma.
- **App:** `PLATAFORMA_ACTUALIZACION` (expect\/actual) dice qué pedir; en el ordenador, `abrirInstalador` guarda el `.exe` en la carpeta temporal, lo abre y cierra la app.
- **Pruebas:** 2 en la API y 1 en la app. Además, dos arreglos de pruebas que fallaban a veces al haber más pruebas en paralelo: la lista de peticiones de la API falsa (`Falsos.kt`) se leía mientras otro hilo la llenaba, y ahora es una lista inmutable que se sustituye entera.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| El instalador en la misma versión de GitHub que el APK | Versiones aparte para el escritorio | Un solo número para las dos, y la API ya sabe leer esa versión |
| Abrir el instalador y cerrar la app | Instalar en silencio | El usuario ve lo que pasa, y es lo mismo que hace Android con su instalador |

---

## Fichas y registro de moderación en la app de gestión

**Rama:** `feature/panel-moderacion`.

- **Ficha del anuncio (`DialogoAnuncio`):** las fotos se leen de la carpeta de fotos de la API y se pasan con ‹ ›; al lado, los datos, la descripción y el vendedor. Acciones: ver al vendedor, bloquearlo o desbloquearlo, retirar y borrar. Se abre con doble clic en Anuncios, desde Tickets y desde el registro.
- **Ficha del usuario (`DialogoUsuario`):** sus datos, sus anuncios (que abren su ficha) y su historial de moderación. Se abre desde Usuarios, Desbloqueos, Tickets y la ficha de un anuncio.
- **Registro (`registro_moderacion`, `RegistroDAO`, `PanelRegistro`):** cada bloqueo, desbloqueo (también al aceptar una petición), anuncio retirado o borrado y ticket cerrado se apunta con el administrador, la fecha, el usuario o el anuncio, una descripción y el motivo. Se apunta con la misma conexión que la acción, dentro de su transacción. La tabla está en `schema.sql` y en la migración `1.3.0.sql`.
- Al bloquear, retirar o borrar se pide un **motivo opcional** (`Avisos.pedirMotivo`) en lugar de la confirmación de antes.
- La tabla de Anuncios tiene la columna del @usuario del vendedor y se puede buscar por él.
- **Pruebas:** 3 nuevas (17 en total) del motivo, de cómo se nombra un anuncio y de que las acciones son las del `ENUM` de MySQL. Además, un programa aparte probó las consultas en una copia de la base de datos (`gt_moderacion_prueba`, que se borró al terminar): bloquear, desbloquear, retirar y borrar con su apunte, los filtros, y que si la acción falla no se apunta nada. En la base de datos real solo se leyó.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| El apunte va en la misma transacción que la acción | Apuntarlo después | O quedan las dos cosas o ninguna: no puede haber un bloqueo sin apunte |
| Guardar el título y el @usuario como texto | Guardar solo los ids | Si el anuncio o el usuario se borran, el registro sigue diciendo de quién era |
| Fichas en ventanas (`JDialog`) | Otra pestaña | Se abren desde cualquier sección y se cierran al terminar, sin perder lo que se estaba mirando |

---

## Sesión de 3 días, ngrok y aspecto nuevo del panel

**Rama:** `feature/panel-sesion-ngrok`.

- **Sesión (`SesionGuardada`):** al entrar con *Mantener la sesión iniciada 3 días* se guarda `id;segundos` cifrado con DPAPI (JNA, `Crypt32Util`, igual que la app de escritorio) en `%APPDATA%\GameTrader\gestion-sesion.dat`. Al arrancar, `Main` lo lee y `UsuarioDAO.recuperarSesion` comprueba que sigue siendo ADMIN, que no está bloqueado y que `tokens_validos_desde` es anterior a la sesión (un bloqueo o un cambio de contraseña la anulan). Un archivo estropeado, caducado o de otra cuenta de Windows se borra y se pide entrar.
- **ngrok (`ServidorApi`):** con `ngrok.url` en `config.properties`, *Arrancar servidor* abre lo que falte: la API y `ngrok http 8080 --url … --log stdout`, con su log y su `.pid` en `logs/`. Antes mira si el túnel ya está abierto: ngrok contesta con la cabecera `Ngrok-Error-Code: ERR_NGROK_3200` solo cuando no hay túnel, y con otro error si el túnel está abierto pero la API parada. *Parar* cierra lo que arrancó el panel.
- **Aspecto (`Estilo`):** la paleta de la app (negro, blanco y grises, rojo solo para lo peligroso) en FlatLaf: menú lateral oscuro, login en una tarjeta, la sección Servidor con dos tarjetas de estado y los logs como consola, tablas con más aire, botones principales en negro y peligrosos en rojo. Las divisiones de Tickets y Desbloqueos se colocan en proporción al tener tamaño (antes la tabla salía estrecha). Comprobado dibujando cada sección en PNG, sin mover el ratón.
- **Pruebas:** 5 nuevas (22 en total). Además se probó el cifrado de verdad, la recuperación de la sesión en la base de datos (solo lectura) y que el panel encuentra ngrok y ve el túnel abierto.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Guardar la sesión cifrada con DPAPI | Guardar la contraseña o un archivo sin cifrar | Sin la contraseña, y nadie puede fabricar el archivo para entrar sin ella |
| Comprobar `tokens_validos_desde` al recuperar la sesión | Fiarse del archivo durante los 3 días | Igual que la API: un bloqueo o un cambio de contraseña cierran las sesiones abiertas |
| Mirar la cabecera de error de ngrok | Mirar solo si la API contesta por internet | Con la API parada el túnel sigue abierto, y lanzar otro ngrok fallaría |

---

## Sanciones por tiempo, avisos al sancionado y respuesta del soporte

**Rama:** `feature/sanciones`.

- **Base de datos:** en `usuario`, `bloqueado_hasta` y `motivo_bloqueo`, y `sin_publicar`, `sin_publicar_hasta` y `motivo_sin_publicar` (fecha NULL: sin fecha). `reporte.respuesta` para quien lo reportó. Avisos nuevos `ANUNCIO_RETIRADO`, `ANUNCIO_BORRADO` y `SIN_PUBLICAR`, y `aviso.detalle` pasa a 1000 caracteres para que quepa la respuesta. En el registro, `LIMITAR_PUBLICAR` y `PERMITIR_PUBLICAR`. Todo en `schema.sql` y en la migración `1.3.0.sql`, y aplicado a la base de datos real (solo añade columnas y valores).
- **API:** `Usuario.estaBloqueado()` y `puedePublicar()`: una sanción con fecha deja de valer al pasarla, sin ninguna tarea programada. El 403 de una cuenta bloqueada lleva `motivo`, `hasta` y `segundos`; publicar estando sin publicar responde 403 con `publicar: sancion`; el perfil propio dice si se puede publicar. 6 pruebas nuevas (150).
- **Panel:** `DialogoSancion` (qué no puede hacer, cuánto tiempo y el motivo, obligatorio porque lo ve el usuario), *Quitar sanción* (si tiene las dos, se elige cuál), la columna *Sanción* en Usuarios, el motivo en la ficha del usuario, y en Tickets la *Respuesta para quien lo reportó*. Al retirar o borrar un anuncio y al dejar sin publicar se crea el aviso en la misma transacción (`AvisoDAO`). 4 pruebas nuevas (26), y el flujo entero probado en una copia de la base de datos que se borró al terminar.
- **App (Android, iOS y escritorio):** en el login, el motivo del bloqueo y una cuenta atrás (`segundosRestantes`, con el reloj monótono); en Vender, una tarjeta con el motivo y la cuenta atrás y el botón de publicar desactivado; los avisos nuevos con su motivo, y la respuesta del soporte en el aviso y en *Mis reportes*. 6 pruebas nuevas.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| La sanción actual en columnas de `usuario` y el historial en `registro_moderacion` | Una tabla de sanciones | Se comprueba en cada petición sin consultas de más, y el historial ya existía |
| La sanción con fecha se acaba sola al compararla con la hora | Una tarea programada que la quite | No hay nada que pueda fallar o quedarse sin ejecutar si la API está parada |
| La API manda los segundos que faltan | Mandar solo la fecha | La cuenta atrás sale bien aunque el reloj del móvil no esté en hora |
| Motivo obligatorio al sancionar | Opcional, como en el registro | El usuario lo ve: una sanción sin explicación no se entiende |

---

## El instalador de Windows se crea también en GitHub

**Rama:** `fix/instalador-github`.

- El trabajo `escritorio` de GitHub Actions fallaba siempre en `createRuntimeImage`: Gradle descargaba un JDK 25 de Temurin (lo pide `gradle-daemon-jvm.properties`), y desde la versión 24 Temurin ya no trae la carpeta `jmods`, que `jlink` necesita para crear el Java que va dentro del instalador. En el PC funcionaba porque el JDK 25 de Oracle sí la trae.
- Ahora el JDK con el que se empaqueta se puede elegir con `-PjdkEscritorio` (por defecto, el de Gradle), y GitHub instala el JDK 25 de Oracle y lo usa para `jlink` y `jpackage`. Tienen que ser del mismo JDK: con JDK 21 para `jlink` y 25 para `jpackage`, el 25 rechaza la app que crea el 21.
- Se probó en el PC igual que en GitHub, pasando la ruta del JDK.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| JDK 25 de Oracle para empaquetar | Pasar todo a JDK 21 | La plantilla del instalador (`escritorio/wix`) está hecha para el jpackage 25, y es el mismo JDK que en el PC |

---

## Campo de escribir del chat sin franja

**Rama:** `fix/chat-campo-mensaje`.

- La barra de escribir (chat y comentarios) tenía un fondo rectangular de lado a lado detrás de la caja redondeada. Ahora no tiene fondo: la caja es un bocadillo con relleno y una sombra con su misma forma, sin borde hasta que se escribe, y el botón de enviar es un círculo aparte con una sombra más marcada cuando hay texto.
- Comprobado dibujándolo en claro y en oscuro, vacío y con texto.

---

## Las actualizaciones de escritorio se ven antes

**Rama:** `fix/actualizacion-cache`.

- GitHub publica la versión con el APK y unos minutos después le añade el instalador de Windows. Si la API preguntaba a GitHub en medio, guardaba 10 minutos una versión sin instalador y los ordenadores no veían la actualización. Ahora, si a la última versión le falta el archivo de alguna plataforma, la API vuelve a preguntar al minuto (`tiempoCache`). 1 prueba nueva (151).

---

## Emoticonos y versión de escritorio más profesional

**Rama:** `feature/escritorio-profesional`.

- **Emoticonos:** la base de datos ya era `utf8mb4` en todas las columnas, y la API pasa a decirlo en la conexión (`characterEncoding=UTF-8`). Selector propio (`SelectorEmoticonos`) en el campo de escribir, con unos 230 emoticonos por grupos y sin librerías: los dibuja la fuente de emoticonos del sistema, también en Windows (comprobado dibujándolo). Se ponen en el cursor (`insertarTexto`). `recortar` y `primerSimbolo` no parten un emoticono (pares sustitutos, tonos de piel, variantes y uniones de ancho cero). 9 pruebas nuevas.
- **Barra de título:** se mantiene la de Windows (arrastrar, encajar, maximizar) y se pinta con DWM por JNA (`DwmSetWindowAttribute`: modo oscuro y colores de fondo, borde y texto), desde el `actual` de escritorio de `AjustarBarrasSistema`.
- **Menú lateral y dos paneles:** con ratón y la ventana de 900 dp o más, `NavegacionPrincipal` pone `MenuLateral` a la izquierda en vez del menú flotante (`LocalMenuLateral` quita el hueco de abajo), y el Buzón se ve con `BuzonDosPaneles`. En el móvil no cambia nada. Comprobado abriendo la app de verdad y capturando la ventana, sin tocar el ratón.
- **Optimización:** Android ya pasaba por R8 (APK de 7,7 MB). En el ordenador, el instalador llevaba todos los módulos de Java y las librerías enteras (149 MB). Ahora lleva solo los módulos que hacen falta (los de `suggestRuntimeModules` más HTTPS, codificaciones y accesibilidad) y pasa por ProGuard sin ofuscar ni optimizar: 73 MB. ProGuard quitaba una interfaz de las corrutinas y Java rechazaba la clase al arrancar (`VerifyError`), así que se mantienen las corrutinas y todas las interfaces.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Pintar la barra de Windows | Ventana sin marco con una barra dibujada por la app | Se pierden arrastrar a los lados, el menú de la ventana y el comportamiento de Windows |
| Selector de emoticonos propio | Una librería de emoticonos | Una lista de texto basta y funciona igual en las tres plataformas |
| Menú lateral solo con ratón y ventana ancha | Ponerlo también en tabletas | Lo pedido era el ordenador; en el móvil la app sigue igual |
| ProGuard solo quitando lo que no se usa | Ofuscar y optimizar | Lo que más pesa son las librerías sin usar; ofuscar complica entender un fallo y no aporta en una app de escritorio |

---

## Buzón, anuncios y perfil en el ordenador

**Rama:** `fix/buzon-escritorio`.

- El Buzón con el menú lateral enseñaba a la derecha un panel vacío ("Elige una conversación") incluso en las pestañas de ofertas. Ahora ocupa todo el ancho y solo se divide en dos al abrir un chat, con una animación; al cerrarlo vuelve a ocupar todo.
- Las tarjetas de anuncio, con el menú lateral, tienen como mínimo 280 dp de ancho en vez de 160 (`anchoMinimoTarjeta`).
- Pulsar en tu nombre del menú lateral llevaba a la sección Perfil restaurando la última pantalla abierta en ella (por ejemplo, Ajustes). Ahora abre siempre tu perfil (`irAMiPerfil`).
- Comprobado abriendo la app y capturando la ventana.

---

## Interfaz más fluida

**Rama:** `feature/interfaz-fluida`.

- **Transiciones** en `NavHost` (`transicionEntrada`, `transicionSalida`... en `Animaciones.kt`): fundido entre secciones y desplazamiento lateral hacia las pantallas secundarias, 320 ms.
- **Foto compartida:** `SharedTransitionLayout` alrededor del `NavHost`; cada pantalla deja su ámbito de animación con `pantalla<Ruta>` (en vez de `composable<Ruta>`), y la tarjeta y el carrusel del detalle llevan `fotoCompartida(id)`. Para que la foto tenga dónde llegar, la tarjeta apunta su foto en `FotosVistas` y el detalle la enseña mientras carga (`CargandoConFoto`, con un esqueleto de los datos).
- **Respuesta al tacto y al ratón** (`respuestaAlPulsar`): escala con muelle al pulsar o al pasar el ratón, puntero de mano, sombra al pasar por encima y acercamiento de la foto. Corazón que late al cambiar.
- **Esqueleto con brillo** en `BloqueCargando` (degradado que se desplaza) y `animateItem()` en las cuadrículas y en las listas del chat.
- **Pruebas:** una prueba de interfaz de escritorio de la foto compartida, y comprobado capturando fotogramas de la animación con el reloj de la prueba parado. Al pasar todas las pruebas salió una carrera en Vender: si la comprobación de "puedo publicar" llegaba después de un 403 al publicar, borraba el aviso; ahora esa comprobación solo pone la sanción, nunca la quita.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Animaciones de Compose (transiciones, `sharedElement`, muelles) | Una librería de animaciones | Compose ya lo trae y funciona igual en las tres plataformas |
| Duraciones cortas (320 ms) | Animaciones largas y vistosas | La app tiene que sentirse rápida; la animación acompaña, no hace esperar |

---

## Arreglo · Cambiar el idioma sin volver al inicio

**Rama:** `fix/ajustes-sin-volver-al-inicio`.

- En el ordenador y en iOS, al cambiar el idioma en Ajustes la app volvía a Inicio. `ConIdioma` vuelve a dibujar la app entera con `key()` (es la única forma de que cambien los textos en esas plataformas), y la navegación, que se creaba dentro, se creaba de nuevo.
- Ahora el `NavController` se crea en `App`, fuera de `ConIdioma`, y se pasa a `NavegacionPrincipal`. Lleva `key(usuarioId)`, así que se crea uno nuevo con cada sesión: al volver a entrar no se abre la pantalla en la que se cerró la anterior.
- **Pruebas:** 1 prueba de interfaz de escritorio (`CambioIdiomaTest`): con Ajustes abierto, cambiar el idioma deja Ajustes en pantalla.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Sacar la navegación fuera de lo que se redibuja | Guardar la ruta abierta y volver a ella tras el cambio | Es un cambio de dos líneas y conserva también la pila de pantallas, no solo la última |

---

## Arreglo · El menú lateral del ordenador en las pantallas secundarias

**Rama:** `fix/menu-lateral`.

- **El fallo:** en el ordenador, al abrir un anuncio, Ajustes o cualquier otra pantalla secundaria, los botones del menú lateral parecían desactivados. Ninguna sección salía marcada, y pulsar la sección en la que se estaba no hacía nada.
- **La causa:** el menú se pensó para el móvil, donde el menú flotante se esconde en las pantallas secundarias, así que nunca se pulsaba desde ellas. `irASeccion` restaura la pila guardada de la sección (`restoreState`), y esa pila tenía encima la pantalla secundaria: se volvía a la misma pantalla. Y la sección marcada solo se calculaba en las pantallas principales.
- **Solución:** `irASeccion` (ahora en `NavegacionSecciones.kt`) restaura la sección y después vuelve a su pantalla principal con `popBackStack`, que la conserva tal como estaba (filtros y scroll). El menú lateral marca la última sección abierta, salvo en Ajustes, que tiene su propio botón. "Mi perfil" pasa a usar la misma función, porque ya hacía lo mismo.
- **Pruebas:** 2 de interfaz de escritorio (`MenuSeccionesTest`), que fallan sin el arreglo y pasan con él.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Pulsar una sección lleva siempre a su pantalla principal | Volver a la pantalla secundaria en la que se dejó | Es lo que espera quien pulsa un botón de un menú fijo; la pantalla principal conserva su estado, así que no se pierde nada |
| Marcar la última sección abierta | No marcar ninguna en las pantallas secundarias | Con el menú siempre visible, que no haya ninguna marcada parece que está desactivado |

---

## Revisión · Nada se bloquea al moverse por la app

**Rama:** `fix/navegacion-bloqueos`.

- Llegaron avisos de amigos: en el ordenador, desde Ajustes, los botones del menú lateral no respondían, y "en el Buzón no se puede ir a Mensajes". Para comprobarlo en las dos versiones a la vez, `NavegacionCompletaTest` dibuja la navegación real (`NavegacionPrincipal` con un `ContenedorApp` de verdad: Room en memoria y una API falsa que responde a todo con un error) y la recorre como un usuario:
  - de cada sección a cada una de las otras, con el menú;
  - todas las pestañas del Buzón entre sí, también después de salir de la sección y volver;
  - desde una pantalla secundaria (Ajustes) a todas las secciones: en el ordenador con el menú lateral, y en el móvil volviendo atrás, porque ahí el menú se esconde.

  Cada recorrido se hace con la ventana ancha (menú lateral) y con una de 420 dp (menú flotante, como el móvil).
- **Resultado:** las 6 pruebas pasan con el código de `main`. Con el código anterior al arreglo del menú lateral falla justo una, la de Ajustes en el ordenador (se queda en Ajustes al pulsar Inicio): era el fallo que veían los amigos, y les llega con la siguiente versión publicada. En el móvil no fallaba nada.
- Los botones de los dos menús llevan una etiqueta de prueba (`testTag`), para que la prueba los encuentre sin confundirlos con textos de las pantallas.
- **Cancelar una reserva siendo el comprador:** la API ya lo permitía y lo probaba, y el Buzón enseña "Cancelar reserva" también en Enviadas. Faltaba la prueba en la app: `el comprador cancela la reserva desde sus enviadas`.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Probar la navegación real con una API que siempre falla | Preparar respuestas falsas para cada pantalla | Lo que se prueba es moverse entre pantallas; con el error, cada una pinta su estado de error y no hace falta mantener decenas de respuestas |
| La prueba ejecuta la acción de pulsar en el hilo de la interfaz | Simular el toque con `performClick` | En el ordenador la navegación solo acepta cambios desde el hilo de la ventana, que es por donde llegan los clics reales; el toque simulado llega desde el hilo de la prueba |

---

## Arreglo · Sin círculo de carga arriba en el ordenador

**Rama:** `fix/escritorio-sin-recargar-arriba`.

- **El fallo:** en el ordenador, a veces se quedaba arriba el círculo de carga, como si la app intentara actualizarse. Era el "deslizar para recargar" del móvil (`PullToRefreshBox`): con el touchpad o arrastrando con el ratón también se activa, pero en el ordenador no hay un "soltar" como el del dedo que lo cierre, así que el círculo se quedaba a medias.
- **Solución:** `DeslizarParaRecargar` (en `ZonaRecargable.kt`) es una caja normal en el ordenador (`CON_RATON`) y el gesto de siempre en el móvil. Lo usan `ZonaRecargable` (Buzón, conversaciones y Favoritos), Inicio y el feed de reseñas, que antes usaban `PullToRefreshBox` directamente.
- **Pruebas:** 1 de interfaz de escritorio (`ZonaRecargableTest`): arrastrar la lista hacia abajo no recarga ni enseña el círculo. Fallaba antes del arreglo (recargaba una vez) y pasa con él.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Quitar el gesto en el ordenador | Arreglar el gesto para el ratón | En el ordenador no se espera ese gesto, y las pantallas ya se ponen al día solas al volver a ellas y cada pocos segundos |
| Un solo componente para todas las pantallas | Cambiar cada pantalla por separado | La regla queda en un sitio, y una pantalla nueva no puede olvidarla |

---

## Arreglo · Menú, Ajustes y volver atrás sin bucles

**Rama:** `fix/menu-ajustes-y-atras`.

- **Marcas sueltas en el menú lateral:** dentro de Ajustes, y sobre todo en lo que se abre desde Ajustes (Cambiar contraseña, Cambiar email...), el menú marcaba la última sección visitada, que parecía cualquiera. Ahora lo marcado sale de la pila de pantallas (`marcaDelMenu`): se busca desde arriba la primera sección o Ajustes, y a esa pertenece la pantalla abierta. Lo que se abre desde Ajustes marca solo Ajustes.
- **Ajustes como una sección más:** el botón Ajustes del menú lateral apilaba otro Ajustes encima de lo que hubiera. `irAAjustes` lo abre como una sección, sin apilarse.
- **Pulsar la sección en la que se está la abre desde el principio:** por ejemplo, el Buzón vuelve a Recibidas, sin ningún chat abierto. Se quita la sección de la pila y se abre de nuevo, así que su ViewModel también empieza de cero.
- **Sin bucles al volver atrás:** entrar varias veces en las mismas pantallas (Ajustes → Cambiar contraseña → Ajustes..., o perfil → chat → perfil → chat) las apilaba, y al ir hacia atrás se pasaba otra vez por todas. Ahora las pantallas secundarias se abren con `abrir`: si la pantalla ya está más abajo en la pila (con los mismos datos), se vuelve a ella en vez de apilar otra.
- **En el móvil:** el menú flotante se esconde en las pantallas secundarias, así que no marcaba nada raro; los bucles al volver atrás y lo de pulsar la sección en la que se está sí pasaban también, y se arreglan igual.
- **Pruebas:** `NavegacionCompletaTest` pasa de 6 a 11 recorridos: en cada cambio de sección comprueba que solo se marca esa, que en Ajustes y en Cambiar contraseña solo se marca Ajustes, que el Buzón vuelve a Recibidas, y que después de entrar cuatro veces en las mismas pantallas se sale con volver atrás una vez.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Calcular lo marcado a partir de la pila de pantallas | Recordar la última sección visitada | La pila dice de verdad dónde se está; lo recordado se quedaba desfasado al abrir Ajustes |
| Volver a una pantalla ya abierta en vez de apilarla | Dejar que se apilen, como un navegador web | Con perfiles y chats que se enlazan entre sí, la pila crecía sin fin y volver atrás parecía un bucle |
| Pulsar la sección actual la reinicia | Que no haga nada | Es lo que hacen las apps con menú de pestañas, y da una forma rápida de volver al estado de siempre |

### La app se podía cerrar al abrir un perfil

- Al ampliar la prueba de navegación salió un fallo que no tenía que ver con el menú: abrir un perfil público con la API respondiendo un error lanzaba una excepción que nadie capturaba. En Android eso cierra la app.
- **Causa:** el perfil público, la biblioteca de un usuario, los amigos y los comentarios piden varias cosas a la vez con `async` dentro de `cargarEstado`. Si una falla, en Kotlin el error no solo sale por el `await` (que sí estaba dentro del `try`): también se propaga a la corrutina padre, la del ViewModel, que no lo captura.
- **Solución:** `cargarEstado` ejecuta la carga dentro de `coroutineScope { }`. Así el error de cualquier `async` sale por un solo sitio, el `try`, y se convierte en un `EstadoCarga.Error` con "Reintentar". Un cambio en un sitio arregla las cuatro pantallas.
- **Pruebas:** `CargarEstadoTest`, que falla con la versión anterior (el error se escapa) y pasa con la nueva.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| `coroutineScope` dentro de `cargarEstado` | Un `try` en cada una de las cuatro pantallas | Es la forma que recomienda Kotlin para lanzar varias tareas a la vez, y queda en un solo sitio para las pantallas que vengan |

---

## Enviar con Enter en el ordenador

**Rama:** `feature/enviar-con-enter`.

- En el ordenador, Enter envía el mensaje del chat o el comentario, y Mayús+Enter baja de línea, como en los chats de escritorio. En el móvil no cambia nada: Enter baja de línea y se envía con el botón.
- Está en `CampoEscribir`, el campo que comparten el chat y los comentarios, con `onPreviewKeyEvent` (se mira la tecla antes de que llegue a la caja de texto). Si el campo está vacío o se está enviando, Enter no hace nada: ni envía ni baja de línea.
- **Pruebas:** 3 de interfaz de escritorio (`CampoEscribirTest`): Enter envía, Mayús+Enter baja de línea y Enter con el campo vacío no hace nada.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Solo en el ordenador (`CON_RATON`) | También en el móvil | En el teclado del móvil Enter es la forma de bajar de línea, y el botón de enviar está al lado del pulgar |
| Mayús+Enter para bajar de línea | Ctrl+Enter para enviar | Es lo habitual en los chats de escritorio (WhatsApp, Discord, Teams) |

---

## Favoritos en el servidor

**Rama:** `feature/favoritos-en-servidor`.

- **El problema:** cada dispositivo guardaba sus favoritos en su propio SQLite (Room), con una copia de los datos del anuncio. Con la app en el móvil y en el ordenador, cada uno tenía los suyos y no coincidían. Además, era el móvil quien detectaba las bajadas de precio, comparando cada 15 minutos con su copia.
- **Base de datos:** tabla `favorito` (usuario, anuncio, `precio_guardado` y fecha), sin repetir el mismo anuncio, y que se borra sola con su anuncio (`ON DELETE CASCADE`). Nuevo tipo de aviso `PRECIO_FAVORITO`. `migraciones/1.3.1.sql` lo añade a un servidor que ya tiene datos, sin tocar nada más. En los datos de prueba, Marcos tiene guardado el Mario de Laura de cuando costaba 50 €, para que en la demo se vea "Bajó de 50,00 € a 45,00 €".
- **API:** `GET`, `PUT` y `DELETE` en `/api/usuarios/me/favoritos`. Guardar o quitar dos veces no da error. Cuando el vendedor cambia el precio de un anuncio, la API crea un aviso para cada usuario que lo tiene en favoritos, con el precio de antes y el de ahora. Llega como los demás avisos: el contador, la pantalla Avisos y la notificación de Android.
- **App:** `FavoritoRepository` habla con la API. El corazón cambia al momento y vuelve atrás si la API falla, como los "me gusta". Room se queda solo con las preferencias de cada dispositivo (sesión, tema, idioma, filtros, búsquedas recientes y dirección del servidor), que es lo que pide la plantilla del centro ("preferencias en SQLite").
- **Sin perder los favoritos que ya había:** la base de datos local pasa a la versión 3 con una migración (`MIGRACION_2_A_3`) que apunta los ids de los favoritos en una preferencia y borra la tabla. Al entrar, la app los sube a la cuenta una vez y borra la preferencia. Si se cierra la sesión antes, se borran también, para que nunca se suban a la cuenta de otra persona.
- **Pruebas:** en la API, 8 nuevas (159 en total): guardar con el precio de ese momento, no repetir, anuncio que no existe, quitar, cada uno ve los suyos, y el aviso al cambiar el precio, también que no llega al vendedor ni salta si el precio es el mismo escrito de otra forma (40.0 y 40.00). En la app: el repositorio contra una API falsa, el corazón del catálogo, y la migración de Room sobre un SQLite de verdad (con favoritos y sin ellos).

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Favoritos en el servidor | Seguir en el móvil y sincronizarlos | Un solo sitio con la verdad: el móvil y el ordenador ven lo mismo sin tener que resolver conflictos |
| Las preferencias siguen en Room | Llevarlo todo al servidor | El tema, el idioma o la dirección del servidor son de cada dispositivo, no de la cuenta, y la plantilla pide preferencias en SQLite |
| Avisar del cambio de precio desde la API, al editar el anuncio | Que cada dispositivo compare precios cada 15 minutos | Se avisa al momento, una sola vez y en todos los dispositivos, y reutiliza los avisos que ya existían |
| `precio_guardado` en la tabla | Una tabla con el historial de precios | Basta para enseñar "Bajó de... a...". El historial completo sigue en la fase 11 |
| Los ids pendientes en una preferencia, y subirlos con la API | Leer la tabla vieja antes de que Room la borre | La migración es SQL puro, se prueba sola y no deja ninguna tabla local de favoritos |
| `id` propio y `UNIQUE (usuario_id, anuncio_id)` | Clave primaria compuesta | Es como las demás tablas del proyecto (`me_gusta_resena`, `deseo`) y JPA no necesita una clase aparte para la clave |

**Lo que cambia para el usuario:** sin conexión ya no se ven los favoritos; sale el aviso de "sin conexión", como en las demás pantallas. Una app sin actualizar no entiende el aviso nuevo y su pantalla Avisos daría error hasta que se actualice, cosa que hace sola al abrirse.

## El instalador de Windows, en Archivos de programa

- El instalador proponía `%LOCALAPPDATA%\GameTrader`, en la carpeta del usuario. Ahora propone `C:\Program Files\GameTrader`: se quita `--win-per-user-install` y jpackage instala para todo el equipo. Sigue dejando elegir otra carpeta, siempre dentro de una subcarpeta `GameTrader`.
- Windows pide permiso de administrador al instalar y al actualizar.
- Quien tenga una versión anterior tiene que desinstalarla una vez: Windows no sustituye una instalación de usuario por una de todo el equipo, aunque sea la misma app.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Instalar para todo el equipo | Seguir en la carpeta del usuario | Es donde se espera encontrar un programa en Windows, y se pidió así |

## La acción de pruebas cabe en las máquinas de GitHub

- La nueva acción `Pruebas` (`.github/workflows/pruebas.yml`) pasa `./gradlew build` de la API, la app y la app de gestión en cada push y cada pull request. La de la app se cortaba a los 8 minutos: "The runner has received a shutdown signal".
- **Causa:** en los repositorios privados, las máquinas Linux de GitHub tienen 7 GB de memoria y 2 núcleos. La configuración del PC (4 GB para Gradle y otros 3 GB para el compilador de Kotlin en un proceso aparte) no cabía junto a Kotlin/Native para iOS y las pruebas. La acción del APK sí cabía porque solo compila Android.
- **Solución:** en la acción, el compilador de Kotlin va dentro del proceso de Gradle (`kotlin.compiler.execution.strategy=in-process`) y se hacen como mucho 2 tareas a la vez. La configuración del PC no cambia.
- La acción del APK no estaba rota: el último fallo era del 17 de noviembre y lo había arreglado el cambio al JDK de Oracle. Todas las versiones de después llevan el APK y el instalador.

---

## Bloque 0 · Puesta a punto para la entrega

**Ramas:** `fix/ci-verde`, `release/1.3.1` y `docs/alcance-entrega`. **Fecha:** 18/11/2026.

- **Cambio de alcance:** Game Trader se presenta como "el Discogs de los videojuegos retro" (catálogo, colección y mercado con precios reales). Congelación de funcionalidades el 23 de noviembre, entrega el 29 y defensa el 1 de diciembre. Los bloques y lo que sustituye cada uno están en el apartado 17 de las directrices. La especificación apunta a él.
- **Ramas:** había 60 ramas ya fusionadas, en local y en GitHub, y se borraron. La única sin fusionar, `feature/perfil-coleccionista`, se descartó: la foto de perfil, las reseñas y los favoritos ya estaban en `main` hechos de otra forma, y traía el fondo en degradado que las directrices quitaron. Queda guardada en la etiqueta `archivo/perfil-coleccionista`.
- **GitHub Actions:** dos acciones, la que publica el APK y el instalador (`apk.yml`) y la de pruebas (`pruebas.yml`). Las dos en verde (ver "La acción de pruebas cabe en las máquinas de GitHub").
- **Versión 1.3.1:** número nuevo en la app, iOS, la API y el panel, entrada en el CHANGELOG y etiquetas `v1.3.0` (que no se había puesto) y `v1.3.1`. El `.jar` de la API pasa a `gametrader-api-1.3.1.jar`; la ruta por defecto del panel y la guía para mover el servidor se actualizaron.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Descartar `perfil-coleccionista` y guardarla en una etiqueta | Fusionarla, o borrarla sin más | Lo útil ya estaba en `main`; la etiqueta permite recuperarla y enseñarla en la defensa |
| Poner `v1.3.0` en la fusión de su rama de cierre | Dejar la 1.3.0 sin etiqueta | Cada versión cerrada tiene su etiqueta, como pide el apartado 13 de las directrices |

---

## Bloque 1 · Catálogo de juegos físicos

**Rama:** `feature/catalogo`. **Fecha:** 18/11/2026.

### Qué se hizo

- **Fuentes, comprobadas antes de empezar:** las listas de [libretro-database](https://github.com/libretro/libretro-database) (`metadat/no-intro/*.dat` para los cartuchos y `metadat/redump/*.dat` para los discos, en formato clrmamepro) y las carátulas de los repositorios `libretro-thumbnails/<sistema>` (carpeta `Named_Boxarts`, un PNG con el nombre exacto del juego en la lista). Algunas carátulas son enlaces simbólicos a otra (el archivo solo trae el nombre del destino), y el importador los sigue.
- **Cifras de las 10 plataformas** (NES, Super Nintendo, Nintendo 64, Game Boy, Game Boy Color, Game Boy Advance, Master System, Mega Drive, PlayStation y Dreamcast): unos 25.000 juegos, unos 20.000 con carátula (82 %), unos 7 GB a descargar y unos 600 MB en la base de datos, medidos con una muestra real (30 KB por carátula en JPG de 300 px).
- **Base de datos:** `juego_catalogo` (plataforma, título, región, código de serie y nombre original) y `caratula_juego` (la imagen, aparte), y `juego_id` opcional en `anuncio`, `elemento_biblioteca` y `deseo`. `migraciones/1.4.0.sql` para el servidor que ya tiene datos.
- **Importador, en la app de gestión:** `LectorDat` (lee las listas), `FiltroCatalogo` (las reglas), `Caratulas` (descarga, con reintentos y siguiendo los enlaces simbólicos), `Redimensionador` (PNG a JPG de 300 px) y `CatalogoDAO` (guarda con JDBC en lotes). Se lanza con `./gradlew importarCatalogo` y se puede repetir sin duplicar nada.
- **Reglas del catálogo:** solo lanzamientos comerciales (fuera prototipos, betas, demos, hacks, piratas, sin licencia, BIOS y reediciones digitales o en recopilatorios); el título sin etiquetas y con el artículo delante ("Legend of Zelda, The" pasa a "The Legend of Zelda"); un juego por región, y "(USA, Europe)" da dos; China, Taiwán, Corea y Brasil fuera, y "(World)" como `OTRA`; las revisiones cuentan una vez.
- **API:** `GET /api/catalogo/juegos` (buscador por título o código de serie), `/api/catalogo/juegos/{id}` y `/api/catalogo/juegos/{id}/caratula` (la imagen desde la base de datos, con caché de 30 días). Anuncios, biblioteca y deseos aceptan `juegoId`; si llega, el título y la plataforma son los del juego.
- **App:** `BuscadorCatalogo`, un buscador reutilizable que usan Vender, el formulario de la biblioteca y la lista de deseos: al escribir el título salen los juegos del catálogo con su carátula, plataforma, región y código de serie; al elegir uno se rellenan el título, el tipo y la plataforma. Cambiar el título a mano quita el enlace. Los objetos de la biblioteca sin foto enseñan la carátula de su juego, y los deseos, también. Pantalla **Acerca de**, desde Ajustes, con los créditos (libretro, No-Intro y Redump) y la nota sobre el uso académico de las carátulas.
- **Datos de demostración:** `enlazar-catalogo-demo.sql` enlaza los juegos de la demo con su juego del catálogo, y `restaurar-demo.ps1` guarda el catálogo antes de recrear la base de datos y lo vuelve a cargar, para no tener que importarlo otra vez. Pokémon Edición Roja estaba en Game Boy Color en los datos de prueba, y es de Game Boy: se corrigió.
- **Pruebas:** en la app de gestión, 14 nuevas (lectura de listas, reglas, nombres de archivo, enlaces simbólicos, reducción a 300 px); en la API, 5 (el buscador, un juego que no existe, que manda el juego elegido y la carátula que falta); en la app, 4 (elegir y quitar un juego en Vender y el buscador).

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Listas de No-Intro y Redump de libretro | Una API de juegos (IGDB, TheGamesDB) | Son gratuitas, sin clave, cubren cada lanzamiento por región y son la referencia de los coleccionistas |
| Importador en la app de gestión, aparte de la API | Importar al arrancar la API | Tarda horas y solo se hace una vez; el anteproyecto ya ponía en la app de gestión la importación del catálogo |
| Carátulas en la base de datos, en su propia tabla | En la carpeta de fotos del servidor | Se pidió así: el catálogo queda entero en la base de datos y se mueve con ella. En una tabla aparte, buscar nunca carga imágenes |
| JPG de 300 px | Guardar el PNG original | 30 KB en vez de 400 KB por carátula, y en las tarjetas se ve igual |
| Un juego por región | Un juego con varias regiones | Para un coleccionista una copia PAL y una NTSC-U son cosas distintas, y la región es parte de la ficha retro |
| El juego elegido manda sobre el título escrito | Guardar los dos tal cual | Así un anuncio nunca dice un juego y enlaza otro |
| Las carátulas se piden a la API al enseñarlas | Bajarlas todas al móvil | 600 MB no caben en un móvil, y Coil guarda en caché las que se ven |

### Problemas y cómo se resolvieron

- **El primer recuento casi no tenía juegos NTSC-U:** el patrón de regiones esperaba palabras con minúsculas y "USA" va en mayúsculas.
- **En la muestra de carátulas, la de Final Fantasy VII pesaba 0 KB:** era un enlace simbólico de libretro-thumbnails. El importador los reconoce (no empiezan como un PNG y son muy cortos) y descarga el destino.
- **La URL de JDBC de la app de gestión** lleva ahora `rewriteBatchedStatements=true`, para que MySQL guarde los 25.000 juegos en lotes y no de uno en uno.

### Portadas que suben los usuarios

**Rama:** `feature/portadas`.

- Libretro trae carátula para el 82 % del catálogo. Para el resto, cuando un usuario elige en un formulario (Vender, Mi biblioteca, lista de deseos o una reseña) un juego sin carátula, la app le dice que no hay y le ofrece subir una, de la galería o, en el móvil, con la cámara. Si no la sube, se queda sin ella.
- La portada se reduce a JPG de 300 px en la API y queda **pendiente**: el juego sigue sin carátula hasta que un administrador la revisa en la sección **Portadas** de la app de gestión, donde ve lado a lado la actual y la propuesta y puede aprobarla, rechazarla con un motivo o sustituirla por una imagen suya. Al usuario le llega un aviso, y la decisión queda en el registro de moderación. Al aprobar o sustituir, las demás pendientes de ese juego se rechazan solas.
- Para que nadie llene la cola: una pendiente por usuario y juego, y como mucho 5 al día.
- **Las reseñas se enlazan al catálogo** con el mismo buscador, y enseñan la carátula del juego. Los objetos de la biblioteca sin foto ya enseñaban la de su juego.
- `migraciones/1.4.1.sql` para el servidor real.
- **Pruebas:** 5 en la API (que queda pendiente y reducida, juego con carátula, una pendiente por juego, límite diario, archivo que no es una foto), 2 en la app de gestión y 3 en la app (envío, pendiente repetida y foto que no se puede leer).

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Las portadas las aportan los usuarios y las revisa un administrador | Otra fuente de carátulas (ScreenScraper, TheGamesDB, IGDB) | No depende de cuentas, claves ni condiciones de terceros, y cubre justo los juegos que la gente tiene; las otras fuentes quedan como líneas futuras |
| La propuesta no toca la carátula hasta aprobarla | Ponerla al momento y revisarla después | Nadie puede colar una imagen que no es en el catálogo de todos |
| El rechazo automático va como una marca (`ya_tiene_caratula`) | Escribir el texto en castellano | La app lo enseña en el idioma de cada usuario |
| El aviso y el registro van en la misma transacción que la decisión | Hacerlos después | O se hace todo o nada, como en el resto de la moderación |

---

## Arreglo · El panel de gestión se cerraba al cambiar la pantalla

**Rama:** `fix/panel-sin-d3d`.

- El panel se cerró de golpe después de dos horas y media abierto. El informe de Java (`hs_err_pid*.log`) mostraba un fallo dentro de `awt.dll` mientras Java recalculaba el tamaño de la pantalla (`Win32GraphicsDevice.displayChanged`, desde `D3DGraphicsDevice`): Windows había avisado de un cambio de pantalla (apagar o conectar un monitor, salir de la suspensión) y Java falló al atenderlo con Direct3D activado. Es un fallo conocido de Java en Windows, no del código del panel.
- **Solución:** el panel arranca con `-Dsun.java2d.d3d=false` (en el `.exe`, con `--java-options` de jpackage, y al lanzarlo con Gradle). Sin Direct3D, Java dibuja con GDI, que para un panel de tablas y botones no se nota.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Desactivar Direct3D | Cambiar de versión de Java | Es la solución habitual de este fallo y no cambia nada visible; cambiar de Java afectaría al resto del proyecto |

---

## Arreglo · Buscador del catálogo: orden y juegos que no debían estar

**Rama:** `fix/buscador-catalogo`.

- **Juegos que se colaban:** al buscar "zelda" salía un Zelda II de Super Nintendo. Era una conversión de aficionados: su nombre en la lista no lo decía, pero el de su archivo sí ("(NES Conversion) (Aftermarket) (Unl)"). Ahora el filtro mira también los nombres de los archivos, y las palabras clave valen en cualquier parte de la etiqueta ("(Namcot Collection)", "(Early Days Collection)"). Se añadieron etiquetas que aparecían a menudo en las listas: conversiones, versiones digitales, Sega Channel, LodgeNet, recopilatorios de concursos de aficionados, consolas plug and play...
- **Limpieza al reimportar:** al importar una plataforma entera, los juegos que ya no cumplen las reglas se borran del catálogo. Sus anuncios, objetos de biblioteca, deseos y reseñas no se pierden: solo se quedan sin enlace (`SET NULL`). Si la lista descargada tiene menos de la mitad de los juegos que ya había, no se borra nada, por si la descarga se cortó.
- **Orden del buscador:** primero los títulos con una palabra que empieza por lo escrito y después los que solo lo contienen; dentro de cada grupo, por título y con las ediciones españolas y PAL delante.
- **Pruebas:** 4 casos más en la prueba del filtro (conversión, recopilatorio, "(Aftermarket)" y etiquetas en el archivo).

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Mirar también los nombres de los archivos | Una lista de juegos prohibidos a mano | Es la información que ya traen las listas, y sirve para todos los casos parecidos |
| No borrar nada si la lista viene muy corta | Borrar siempre lo que sobra | Una descarga cortada no puede vaciar el catálogo |
| Agrupar por "una palabra empieza por lo escrito" | Puntuar cada resultado | Es una regla que se explica en una frase y se hace en la propia consulta |

---

## Bloque 2 · Ficha retro: región y completitud

**Rama:** `feature/ficha-retro`. **Fecha:** 19/11/2026.

- **Región** de cada copia en anuncios y objetos de biblioteca. Si se elige un juego del catálogo, es la suya y no se puede cambiar (la API también lo obliga); si el título se escribe a mano, se elige con unos chips y es opcional.
- **Completitud:** a la caja y el manual se añaden los **insertos** (folletos, pósteres, tarjetas). La etiqueta se calcula, no se guarda: **Precintado** si la conservación es "sin abrir", **Completo (CIB)** con caja y manual, **Con caja** con caja pero sin manual, y **Suelto** sin caja. La misma regla está en la API (para filtrar y en las respuestas) y en la app (para las tarjetas), con sus pruebas en los dos lados.
- **Dónde se ve:** en las tarjetas de anuncio y de biblioteca, una línea "Completo (CIB) · PAL España"; en el detalle del anuncio, la completitud (con "Con insertos" si los lleva) y la región.
- **Filtros nuevos** en Inicio: región y completitud, y en la API (`region` y `completitud` en `/api/anuncios`).
- **Base de datos:** `region` e `incluye_insertos` en `anuncio` y `elemento_biblioteca`. `migraciones/1.4.2.sql`, que además da su región a los que ya enlazaban un juego del catálogo. La demo toma la región del juego al enlazarse.
- **Pruebas:** en la API, 4 (la regla de completitud, la respuesta y que manda la región del juego del catálogo); en la app, 5 (la regla, los filtros, el envío de la región y los insertos).

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| "Precintado" es la conservación "sin abrir" | Una columna `precintado` | Ya existía ese valor: dos datos que dicen lo mismo acabarían contradiciéndose |
| La completitud se calcula | Guardarla en una columna | Sale de tres datos que ya están; guardada, habría que mantenerla al día en cada cambio |
| La región del juego del catálogo manda | Dejar que el vendedor la cambie | El juego del catálogo es una edición concreta de una región; si es otra, es otro juego del catálogo |
| "Con caja" para caja sin manual | Sin etiqueta | Se pidió así: cada copia tiene siempre una etiqueta |

---

## Bloque 3 · Lista de deseos con el catálogo

**Rama:** `feature/deseos-catalogo`. **Fecha:** 21/11/2026.

- **Condiciones opcionales en cada deseo:** región, completitud mínima ("como mínimo Con caja") y precio máximo. En el formulario son chips (pulsar otra vez el elegido lo quita) y un campo de precio; al elegir un juego del catálogo se propone su región, que se puede quitar si cualquiera vale. La tarjeta del deseo las enseña en una línea: "PAL · Al menos Completo (CIB) · Hasta 60 €".
- **La regla:** una copia cumple el deseo si su región es la pedida (quien pide PAL acepta también la PAL española), su completitud llega al mínimo (Suelto < Con caja < Completo < Precintado) y su precio no pasa del máximo. Está en la API (`Deseo.loCumple`) y en la app (`CondicionesDeseo`), con pruebas en los dos lados, para que la tarjeta cuente los mismos anuncios que luego enseña la lista.
- **Avisos:** el de "está a la venta" solo llega si el anuncio cumple las condiciones. Y uno nuevo, **"Alguien lo tiene"**: cuando alguien añade a su biblioteca algo que deseas y acepta ofertas, te llega un aviso que abre su biblioteca. El detalle del aviso lleva el id y el nombre del dueño (`3;Marcos`), igual que el de los favoritos lleva los dos precios.
- **Base de datos:** `region`, `completitud_minima` y `precio_maximo` en `deseo`, y el tipo de aviso `DESEO_EN_BIBLIOTECA`. `migraciones/1.4.3.sql`.
- **Pruebas:** en la API, 7 (la regla con sus casos límite y los avisos de venta y de biblioteca, también cuando el dueño no acepta ofertas); en la app, 5 (el envío de las condiciones, el precio mal escrito, el filtro de la lista y la región PAL).

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Condiciones opcionales en el mismo deseo | Un deseo por cada combinación de región y estado | Lo normal es querer un juego "en PAL y completo"; un deseo con condiciones lo dice tal cual |
| La completitud es un mínimo | Una completitud exacta | Quien busca "Con caja" también quiere uno Completo o Precintado |
| Comparar en código y no en la consulta | Una consulta JPQL con las condiciones | Hay pocos anuncios por juego, y la misma función sirve para anuncios, objetos de biblioteca y pruebas sin base de datos |
| El aviso de biblioteca solo si el dueño acepta ofertas | Avisar siempre | Si no acepta ofertas, el aviso llevaría a algo que no se puede comprar |
| Para cambiar las condiciones, se quita el deseo y se añade otra vez | Un formulario de edición | Ahorra una pantalla y un endpoint con la fecha encima; queda como línea futura |

---

## Gestor: tablas que se recargan solas

**Rama:** `feature/gestor-refresco`. **Fecha:** 21/11/2026.

- Las tablas de Usuarios, Anuncios, Reportes, Desbloqueos, Portadas y Registro se **recargan solas cada 30 segundos**, para ver lo nuevo sin pulsar Buscar. Borrar anuncios desde el gestor ya existía (Anuncios → elegir uno → Borrar, con motivo, aviso al vendedor y registro).
- **Solo cuando el administrador no está trabajando:** con el panel a la vista, sin ninguna fila elegida, sin otra ventana encima y sin estar escribiendo en un campo del panel. Una clase, `RecargaAutomatica`, con un `javax.swing.Timer` que se para solo al cerrar sesión.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| No recargar con una fila elegida | Recargar siempre y volver a elegir la fila | En Reportes, recargar con uno abierto borraba la respuesta a medio escribir |
| Un temporizador de Swing | Un hilo propio | Corre en el hilo de la interfaz, así que puede mirar la tabla y el foco sin sincronizar nada |

---

## Neumorfismo acotado

**Rama:** `feature/neumorfismo`. **Fecha:** 23/11/2026.

- **Tema:** el fondo, las tarjetas y los menús son del mismo tono (gris azulado claro, o gris pizarra en oscuro), y las cosas se distinguen por su relieve: una luz arriba a la izquierda y una sombra abajo a la derecha. El texto sigue casi negro (o blanco), y el gris de los textos secundarios se ha oscurecido para que pase el contraste mínimo de accesibilidad.
- **`Modifier.relieve`** (`ui/tema/Relieve.kt`): dos sombras exteriores y dos interiores con las sombras de Compose (`dropShadow` e `innerShadow`), todo en `commonMain`. Con el hundimiento a 1 las sombras pasan dentro y la pieza parece hundida. Se anima con un muelle y solo vuelve a pintar, sin recomponer.
- **Piezas comunes** (`componentes/PiezasRelieve.kt`): `TarjetaRelieve` (sustituye a la Card en anuncios, biblioteca, deseos, reseñas, amigos, conversaciones, buzón y buscador), `BotonRelieve` (sustituye a los 30 OutlinedButton, con los mismos parámetros), los chips (hundidos mientras están elegidos) y el botón principal (en relieve, se hunde al pulsarlo).
- **Animaciones:** se hunde lo que se pulsa, los chips al elegirlos y, en Inicio y Favoritos, las tarjetas entran escalonadas, subiendo con un fundido.
- **Pruebas:** `TemaTest` comprueba el contraste de los textos en los dos modos y que la luz y la sombra se distinguen del fondo. Revisado en capturas en claro y oscuro.
- **Fuera por la congelación** (a líneas futuras): el indicador deslizante del menú, los campos de texto hundidos y la opción de reducir animaciones.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Neumorfismo en el tema y las piezas comunes | Rehacer pantalla a pantalla | Cambia toda la app tocando pocas piezas, y daba tiempo a dejarlo estable antes del 23 |
| Texto casi negro y botón principal oscuro | Textos grises suaves, típicos del neumorfismo | El neumorfismo puro tiene poco contraste; así se lee bien y lo comprueba una prueba |
| `dropShadow` e `innerShadow` de Compose | Pintar las sombras a mano en cada plataforma | Vienen con Compose, funcionan igual en Android, iOS y escritorio y no hace falta `expect`/`actual` |

### Neumorfismo en toda la interfaz (23/11/2026)

Revisando la app se veía el relieve en las tarjetas pero no en los menús ni en el resto. Rama `fix/neumorfismo-todo`.

- **Menú lateral del ordenador:** un panel en relieve que flota separado del borde. Cada sección está a ras, se levanta al pasar el ratón y se queda hundida mientras está elegida (`Modifier.relieveDeMenu`).
- **Menú flotante del móvil:** la cápsula de cristal (librería Haze) pasa a una cápsula en relieve, y la sección activa a un hueco hundido que se desliza con un muelle. Haze se quita del proyecto.
- **Campos de texto:** un hueco hundido con la etiqueta dentro, y el error o la ayuda debajo.
- **Resto:** el botón de volver de las barras de arriba, las opciones de Ajustes, los separadores (un surco hundido), los botones tonales y los botones flotantes ("Añadir juego").

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Quitar el cristal del menú del móvil | Mezclar cristal y relieve | Dos estilos a la vez se ven como dos apps distintas; y es una librería menos |
| Elementos de menú planos hasta pasar el ratón | Todos en relieve | Con todo levantado no se distingue la sección elegida |

### Neumorfismo en el resto de la interfaz (23/11/2026)

Rama `fix/neumorfismo-completo`. El botón de enviar del chat se veía mal en claro (el gris de Material con una sombra oscura), y quedaban piezas de Material sin relieve.

- **Chat:** la caja de escribir es un hueco hundido y el botón de enviar, un círculo en relieve que se rellena del color principal cuando hay algo que enviar. Los bocadillos y las ofertas, en relieve.
- **Controles nuevos** (`componentes/ControlesRelieve.kt`), con los mismos parámetros que los de Material a los que sustituyen: `BotonTextoRelieve` (20 TextButton), `BotonRedondoRelieve` (12 IconButton), `BotonDestacadoRelieve` (4 Button), `DialogoRelieve` (9 AlertDialog), `PestanasRelieve` (las pestañas de Inicio y del Buzón y "Todos / Amigos" de las reseñas, con una píldora que se desliza) e `InterruptorRelieve`.
- **Más piezas:** los avisos son recuadros hundidos; el buscador de Inicio y los desplegables, huecos como los campos; las opciones del perfil, como las del menú; la fila de juegos favoritos, en relieve; y los menús emergentes y la hoja de filtros, del color del fondo.
- **Se quedan como estaban:** los botones de icono que van encima de una foto (favorito, flechas, girar, cerrar el visor) o dentro de un campo (ver la contraseña, emoticonos), porque el relieve sobre una foto no se entiende; y el aviso rojo de "sin conexión", que tiene que destacar.

### Campo propio para el juego del catálogo (23/11/2026)

Rama `fix/campo-juego-catalogo`. Al reseñar y al añadir a la biblioteca, el juego del catálogo se elige ahora en **su propio campo**, el primero del formulario, en vez de buscarse mientras se escribe el título.

- **`CampoJuegoCatalogo`:** un buscador hundido con lupa que busca en la plataforma elegida. Debajo salen los juegos con su carátula, plataforma, región y código; mientras busca lo dice, y si no encuentra nada avisa de que hay que escribir el título a mano. Con un juego elegido, una tarjeta con su carátula ("Se pondrá su carátula") o, si no tiene, la opción de subir una, como se acordó.
- **El título** ya no busca en el catálogo: se rellena al elegir el juego y, si se cambia a mano, el juego deja de estar enlazado. En la biblioteca, el campo solo sale para juegos.
- **`BuscadorCatalogo`** dice en qué punto está la búsqueda (sin buscar, buscando o hecha).
- **Pruebas:** 2 más (el título no busca y el campo sí, con la plataforma; la búsqueda queda hecha y vacía si no hay nada).

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| La carátula se sigue poniendo sola | Preguntar "¿Poner la carátula?" | Guardar la respuesta pedía una columna nueva el día de la congelación; se prefirió no tocar la base de datos |
| Un campo propio para el juego | Buscar mientras se escribe el título | Queda claro qué es elegir un juego del catálogo y qué es escribir un título a mano |

---

## Cierre de la versión 1.4.0 (23/11/2026)

Congelación de funcionalidades. Versión 1.4.0 en la app (Android, iOS y escritorio, que pasa a 1.4.<compilación>), la API y la app de gestión, con su entrada en el `CHANGELOG.md` y la etiqueta `v1.4.0`. Entran los bloques 0 a 3, el neumorfismo, el campo propio del juego del catálogo y la recarga automática del gestor; lo demás queda en líneas futuras (apartado 17 de las directrices).

---

## Entrega · generar-entrega.bat (23/11/2026)

**Rama:** `feature/generar-entrega`.

- **`generar-entrega.bat`** (doble clic) lanza `generar-entrega.ps1`, que comprueba que no hay cambios sin guardar en git y que pasan las pruebas de las tres partes, compila la API, la app de gestión, el APK firmado y el instalador de Windows, y monta `entrega\GameTrader-<versión>\` con seis carpetas (base de datos, API, gestión, app, código y documentación) y un `LEEME.txt` con el orden de montaje. Al final lo comprime en un `.zip` (unos 230 MB).
- **El catálogo** va como volcado sin carátulas (unos 5 MB), si se da la contraseña de MySQL al generarla; las carátulas (unos 800 MB) se vuelven a descargar con el importador.
- **Sin secretos:** busca en la entrega los archivos de configuración reales y los keystores, y que no aparezca en ningún texto ni en el código de git ninguna contraseña de este equipo (sin enseñarla nunca). Si encuentra algo, borra la entrega. Las contraseñas de menos de 8 caracteres no se pueden buscar (aparecen por casualidad dentro de los datos de prueba), así que solo avisa.
- **Revisión de la documentación:** los README decían 6 o 16 tablas (son 25), la versión 1.3.0 y el menú de cristal; ya dicen lo de la 1.4. Dos documentos de Word no tenían autor.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| La lógica en PowerShell y el `.bat` solo para el doble clic | Todo en un `.bat` | PowerShell se lee mucho mejor y maneja rutas con espacios, zips y errores sin trucos |
| El código desde `git archive` | Copiar la carpeta del proyecto | Solo entra lo que está en git: nada ignorado (configuraciones, keystores, compilados) |
| Comprobar las contraseñas reales del equipo | Buscar palabras como "password" | Las palabras dan falsos positivos en todos los ejemplos; la contraseña real es lo que no puede salir |

---

## Entrega · Memoria según la plantilla del centro (23/11/2026)

**Rama:** `docs/memoria`. `docs/memoria-plantilla.md` sigue los apartados de `docs/plantilla/Plantilla_Proyecto_DDAM_2025.docx` (Objetivo, Descripción, Alcance, Planificación, Medios, Presupuesto, un apartado propio de Diseño técnico y Ejecución), con los criterios de evaluación de cada uno. Parte de la memoria de la 1.3, puesta al día con la 1.4: fechas sacadas de las etiquetas de git, 25 tablas, 54 plataformas y 407 pruebas automáticas (180 de la API, 182 de la app y 45 de la app de gestión). Las horas, los equipos y las capturas nuevas quedan marcados como pendientes.

- **Capturas y Word (23/11/2026):** capturas nuevas de la 1.4 (9 pantallas, móvil y escritorio, claro y oscuro) hechas con la app de verdad y una API simulada con usuarios inventados, para no enseñar datos reales. `docs/generar-memoria.ps1` monta `docs/memoria.docx` sobre la plantilla del centro (portada, control de versiones, títulos de la plantilla, tablas, listas y figuras) a partir de `memoria-plantilla.md`, sin necesitar Word ni otros programas. El índice se actualiza al abrir el documento.

- **Carátulas más grandes (23/11/2026):** en las reseñas, los deseos y el juego elegido pasan de 42 × 56 dp a 96 × 128 dp, y en los resultados del buscador a 72 × 96 dp, con su relieve. Al tocar una carátula se abre a pantalla completa (salvo en los resultados, donde tocar elige el juego). Capturas y memoria actualizadas.

### El catálogo, hasta la generación de PS3 y Xbox 360 (23/11/2026)

Rama `feature/catalogo-mas-plataformas`. Se pidió llevar el catálogo hasta las consolas actuales. Mirando las fuentes: libretro-database tiene listas de juegos físicos hasta la generación de PS3 y Xbox 360, pero ninguna de Switch, PS4, PS5, Xbox One ni Series (de PS4 hay carátulas, pero no lista de juegos).

- **9 plataformas más**, solo con configuración (`catalogo/plataformas.txt`): PlayStation 2, PlayStation 3, PSP, GameCube, Wii, Xbox y Xbox 360 (Redump) y Nintendo DS y 3DS (No-Intro). Unos 32.000 juegos más, en una importación de prueba sin carátulas.
- **PS Vita, fuera:** su lista de No-Intro es casi toda contenido digital (12.653 DLC, temas, avatares y juegos de la tienda) y no hay forma de separar lo que salió en tarjeta.
- **Filtro:** fuera también el contenido descargable ("DS Broadcast", "DLC", "Theme", "Avatar", "Trial") y los títulos más largos que la columna (150 caracteres), que hacían fallar la importación de DS. Con sus pruebas.

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| Hasta PS3 y Xbox 360 | Las consolas actuales con IGDB u otro servicio | Exigen cuenta, clave y aceptar sus condiciones; queda como línea futura |
| Quitar PS Vita | Meterla filtrando lo que se pueda | Llenaría el catálogo de cosas que no se pueden vender en físico |
