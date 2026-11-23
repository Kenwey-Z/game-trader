# Game Trader · Memoria del proyecto

Memoria según la plantilla del centro (`Plantilla_Proyecto_DDAM_2025.docx`). Sigue sus apartados en el mismo orden. Lo que todavía tengo que completar está marcado como **[PENDIENTE: …]**.

## Portada

**Centro educativo**

| Código | Centro | Concello | Ano académico |
| --- | --- | --- | --- |
| 15005397 | I.E.S. Fernando Wirtz Suárez | A Coruña | 2025-2026 |

**Ciclo formativo**

| Código da familia profesional | Familia profesional | Código do ciclo formativo | Ciclo formativo | Grao | Réxime |
| --- | --- | --- | --- | --- | --- |
| FP16 | Informática e comunicacións | CSIFC01 | Desenvolvemento Aplicacións Multiplataforma | Superior | Distancia |

**Módulo profesional**

| Código MP/UF | Nome |
| --- | --- |
| MP0374 | Proxecto de Desenvolvemento Aplicacións Multiplataforma. Equivalencia en créditos ECTS: 5 |

**Profesorado responsable:** Alba Primo - Rubén Leis

**Alumno:** Alejandro López Domínguez

**Título:** Game Trader: compraventa y colección de videojuegos retro

**Fecha:** 29/11/26

**Control de versiones**

| Versión | Fecha | Observaciones |
| --- | --- | --- |
| 0.1 | 12/11/26 | Primera memoria, con la versión 1.0.0 de la aplicación |
| 0.2 | 13/11/26 | Añado las versiones 1.1.0 (amigos, chat, reseñas y lista de deseos) y 1.2.0 (app de gestión) |
| 0.3 | 15/11/26 | Añado la versión 1.3.0 (correo, contraofertas, notificaciones, reportes y panel del servidor) |
| 1.0 | 29/11/26 | Memoria según la plantilla del centro, con la versión 1.4.0 (catálogo de juegos, ficha retro, lista de deseos con condiciones e interfaz en relieve) |

---

## 1. Objetivo

**Objetivo general:** desarrollar una aplicación multiplataforma completa, con su API, su base de datos y una app de gestión para el administrador, que permita comprar, vender y catalogar colecciones de videojuegos retro con los datos que de verdad importan en ese mercado: plataforma, región y si la copia está suelta, con caja, completa o precintada.

Para poder decir si el proyecto ha salido bien o no, cada objetivo concreto tiene una forma de comprobarlo:

| # | Objetivo | Cómo se comprueba | ¿Cumplido? |
| --- | --- | --- | --- |
| O1 | Base de datos relacional normalizada con los datos del mercado retro (plataforma, modelo, región, completitud) | `schema.sql` crea las 25 tablas con sus claves, `CHECK` y `UNIQUE`, y los datos de la demo cargan sin errores | Sí |
| O2 | API REST segura: JWT, permisos en el servidor y validación de todos los datos | 180 pruebas automáticas de la API, incluidas las de JWT, permisos y reglas de las ofertas | Sí |
| O3 | Una sola app para Android, iOS y Windows con Kotlin Multiplatform y Compose Multiplatform | El mismo código común compila para las tres; el APK y el instalador de Windows se publican solos en cada cambio | Sí (iOS se compila en un Mac) |
| O4 | El ciclo completo de una compraventa: publicar, buscar, ofertar, contraofertar, aceptar y reservar | Prueba manual de una compraventa entre dos usuarios, de principio a fin | Sí |
| O5 | Un catálogo común de juegos físicos con su región y su carátula, enlazable desde anuncios, biblioteca, reseñas y deseos | Unos 57.000 juegos de 19 plataformas (de NES a PS3 y Xbox 360) importados; buscar "zelda" devuelve las ediciones de cada región con su carátula | Sí |
| O6 | La parte social: bibliotecas, valoraciones, reseñas, lista de deseos, amigos y chat | Pruebas automáticas de cada ViewModel y prueba manual con varios usuarios | Sí |
| O7 | App de gestión para el administrador: moderación, informes en PDF y control del servidor | 45 pruebas automáticas y prueba contra la base de datos real | Sí |
| O8 | Requisitos de la plantilla: autenticación, preferencias en SQLite, multimedia, diseño adaptable, dos idiomas, validación y personalización | Cada requisito se ve en la app (apartado 9) | Sí |
| O9 | Calidad profesional en lo que se ve: estados de carga, vacío y error en cada pantalla, textos en castellano y gallego, y contraste de accesibilidad | Prueba automática del contraste (4,5:1) y revisión de cada pantalla en claro y oscuro | Sí |

---

## 2. Descripción

### 2.1. Qué es Game Trader

Game Trader es "el Discogs de los videojuegos retro": un **catálogo** común de juegos físicos, la **colección** de cada usuario sobre ese catálogo y un **mercado** entre particulares en el que cada copia dice su región y lo completa que está.

Tiene cuatro partes:

- **App** para Android, iOS y Windows, hecha con Kotlin Multiplatform y Compose Multiplatform. Casi todo el código es común a las tres.
- **API REST** con Spring Boot y Kotlin. Es la única que habla con la base de datos y la que comprueba los permisos.
- **Base de datos** MySQL 8, con 25 tablas.
- **App de gestión** de escritorio, en Java Swing con JDBC y JasperReports, para el administrador.

```text
App (Android / iOS / Windows)  ──HTTP + JWT──▶  API REST (Spring Boot)  ──JPA──▶  MySQL
                                                                                  ▲
App de gestión (escritorio)  ───────────────────JDBC──────────────────────────────┘
```

### 2.2. Motivación

Colecciono videojuegos retro y compro y vendo en las apps de segunda mano de siempre. Sirven para vender casi cualquier cosa, pero no para esto: en el retro importa mucho más que el precio. Un mismo juego vale el doble si es la versión PAL española, si conserva la caja y el manual o si sigue precintado, y esos datos se quedan escondidos en la descripción de cada anuncio, escritos de mil formas y sin poder filtrarlos.

Además, a los coleccionistas nos gusta enseñar lo que tenemos y saber quién tiene lo que buscamos. Por eso la app no es solo una tienda: cada uno tiene su biblioteca, su lista de deseos y sus reseñas, y la app avisa cuando alguien pone a la venta, o tiene en su colección, algo que buscas.

### 2.3. Necesidades del sector

Antes de empezar revisé cómo se compra y se vende hoy el retro:

| Alternativa | Ventajas | Lo que le falta para el retro |
| --- | --- | --- |
| Apps de segunda mano generalistas | Muchos usuarios, chat y envíos integrados | No distinguen plataforma, modelo, región ni completitud; los filtros son genéricos |
| Webs de subastas internacionales | Mucha oferta de artículos raros | Comisiones altas, envíos caros y lentos desde otros países |
| Grupos en redes sociales y foros | Comunidad muy activa y entendida | Sin buscador ni filtros; los anuncios se pierden y no queda registro de lo que tiene cada uno |
| Webs de catálogo para coleccionistas | Fichas muy completas de cada juego | No son un mercado entre particulares |

De ahí salen las necesidades que cubre Game Trader:

1. **Identificar la copia exacta:** juego, plataforma, región y edición, sin escribirlo a mano. Lo resuelve el catálogo.
2. **Saber lo completa que está:** suelta, con caja, completa (CIB) o precintada. Lo resuelve la ficha retro.
3. **Encontrar lo que se busca** sin mirar anuncios a diario. Lo resuelve la lista de deseos con condiciones y sus avisos.
4. **Comprar con confianza** sin dar el email ni el teléfono. Lo resuelven las ofertas dentro del chat, los perfiles con valoraciones y los reportes.
5. **Enseñar la colección.** Lo resuelven la biblioteca, los juegos favoritos y las reseñas.

### 2.4. La solución

La app se organiza en cinco secciones: **Inicio** (el catálogo de anuncios y el feed de reseñas), **Favoritos**, **Vender**, **Buzón** (conversaciones y ofertas) y **Perfil** (biblioteca, reseñas, deseos, amigos y ajustes).

**Catálogo de juegos.** La app de gestión importa las listas de No-Intro (cartuchos) y Redump (discos) que publica el proyecto libretro, filtra lo que no es un lanzamiento comercial en caja (prototipos, demos, copias sin licencia, reediciones digitales) y guarda unos 57.000 juegos de 19 plataformas, de la NES a la PS3 y la Xbox 360, cada uno con su región, su código de serie y su carátula. Al vender, reseñar, añadir a la biblioteca o desear un juego, se elige del catálogo y se rellenan solos el título, la plataforma y la región. Si un juego no tiene carátula, cualquier usuario puede subir una, que revisa el administrador.

**Ficha retro.** Cada anuncio y cada objeto de biblioteca dice su región y si incluye caja, manual e insertos. Con eso la app calcula una etiqueta de completitud que se ve en todas las tarjetas, y en Inicio se puede filtrar por región y completitud.

**Lista de deseos con condiciones.** Un deseo puede pedir una región, una completitud mínima y un precio máximo. Solo avisa de los anuncios que las cumplen, y también cuando alguien añade ese juego a su biblioteca y acepta ofertas.

**Compraventa.** Las ofertas (y las contraofertas) se hacen dentro del chat entre comprador y vendedor, sin mostrar nunca el email de nadie. Al aceptar una, el anuncio pasa a reservado y las demás ofertas se rechazan, todo en una sola transacción.

**Interfaz en relieve.** La interfaz usa un estilo neumórfico: el fondo, las tarjetas y los menús son del mismo tono, y las cosas se distinguen por su luz y su sombra. Lo que se pulsa se hunde con una animación de muelle. Los textos mantienen el contraste mínimo de accesibilidad, que comprueba una prueba automática.

### 2.5. Código destacado

**La etiqueta de completitud.** No se guarda en la base de datos: se calcula a partir de tres datos que ya existen. Así nunca puede quedar desactualizada. La misma regla está en la API (para filtrar) y en la app (para las tarjetas), con sus pruebas en los dos lados.

```kotlin
enum class Completitud { SUELTO, CON_CAJA, COMPLETO, PRECINTADO }

fun completitud(conservacion: EstadoConservacion, incluyeCaja: Boolean, incluyeManual: Boolean): Completitud = when {
    conservacion == EstadoConservacion.SIN_ABRIR -> Completitud.PRECINTADO
    incluyeCaja && incluyeManual -> Completitud.COMPLETO
    incluyeCaja -> Completitud.CON_CAJA
    else -> Completitud.SUELTO
}
```

**Las condiciones de un deseo.** Una sola función decide si una copia cumple lo que pide el deseo, y la usan los avisos de los anuncios, los de las bibliotecas y el contador de la tarjeta. Como el enum va ordenado de menos a más completo, la completitud mínima se compara con `>=`.

```kotlin
fun loCumple(regionCopia: RegionJuego?, completitudCopia: Completitud, precio: BigDecimal?): Boolean {
    val pedida = region
    val minima = completitudMinima
    val maximo = precioMaximo
    val regionValida = pedida == null || regionCopia == pedida || (pedida == RegionJuego.PAL && regionCopia == RegionJuego.PAL_ESP)
    val completitudValida = minima == null || completitudCopia >= minima
    val precioValido = maximo == null || precio == null || precio <= maximo
    return regionValida && completitudValida && precioValido
}
```

**Cerrar sesión de verdad.** Un JWT no se puede "borrar": vale hasta que caduca. Para que cerrar sesión (o un bloqueo) invalide los tokens al momento, guardo en el usuario desde cuándo son válidos y rechazo cualquier token emitido antes.

```kotlin
// Un token deja de valer si se emitió antes del último cierre de sesión del usuario
fun TokenLeido.revocadoPara(usuario: Usuario): Boolean {
    val desde = usuario.tokensValidosDesde ?: return false
    return emitido.isBefore(desde.atZone(ZoneId.systemDefault()).toInstant())
}
```

**Filtrar el catálogo.** Las listas de No-Intro y Redump traen de todo. Una expresión regular busca, en cualquier etiqueta entre paréntesis del nombre (y en los nombres de sus archivos), las palabras que delatan algo que no se vendió en una tienda: prototipos, copias sin licencia, reediciones en recopilatorios o en consolas mini.

```java
private static final Pattern NO_COMERCIAL = Pattern.compile(
        "\\([^)]*\\b(Proto|Beta|Demo|Sample|Unl|Pirate|Hack|Aftermarket|Program|Kiosk|Debug|Promo|Test|Pre-Production"
                + "|Homebrew|Competition|Virtual Console|Switch|Arcade|Mini|Evercade|Retro-Bit|Steam|Wii|GameCube"
                + "|Collection|Limited Run|e-Reader|Rental|Alt|Otameshi|Taikenban|Tentou|Conversion|Digital"
                + "|Sega Channel|LodgeNet|Byte-Off|Extract|Atari Flashback|Mega Drive \\d|Animal Crossing|GBA Jam"
                + "|NESDev|Kaiser)\\b[^)]*\\)");
```

**El relieve.** Todo el estilo neumórfico sale de un solo modificador de Compose, en código común, con las sombras que trae el propio Compose. Con `hundimiento` a 1 las sombras pasan dentro y la pieza parece hundida. Como el valor se lee al pintar, la animación no vuelve a componer la pantalla en cada fotograma.

```kotlin
@Composable
fun Modifier.relieve(forma: Shape, distancia: Dp = DISTANCIA_RELIEVE, levantado: () -> Float = { 1f }, hundimiento: () -> Float = { 0f }): Modifier {
    val colores = LocalRelieve.current
    val d = with(LocalDensity.current) { distancia.toPx() }
    return this
        .dropShadow(forma) { radius = d * 2; offset = Offset(-d, -d); color = colores.luz; alpha = levantado() * (1f - hundimiento()) }
        .dropShadow(forma) { radius = d * 2; offset = Offset(d, d); color = colores.sombra; alpha = levantado() * (1f - hundimiento()) }
        .background(colores.fondo, forma)
        .innerShadow(forma) { radius = d * 1.5f; offset = Offset(d * 0.8f, d * 0.8f); color = colores.sombra; alpha = hundimiento() }
        .innerShadow(forma) { radius = d * 1.5f; offset = Offset(-d * 0.8f, -d * 0.8f); color = colores.luz; alpha = hundimiento() }
}
```

---

## 3. Alcance

### 3.1. Fases

El proyecto se ha hecho en versiones cerradas: cada una funciona y se puede entregar por sí sola.

| Versión | Qué incluye |
| --- | --- |
| 1.0 (fases 1 a 8) | Base de datos y API; app Kotlin Multiplatform; registro y sesión; catálogo con filtros y favoritos; publicar anuncios con fotos; ofertas y Buzón; biblioteca personal con valoraciones; gallego, diseño adaptable y accesibilidad |
| 1.1 | Plataformas con sus modelos (Fat, Slim...), amigos, chat, reseñas de juegos con su feed, lista de deseos, juegos favoritos, "me gusta" y comentarios, y actualizaciones automáticas de la app |
| 1.2 | App de gestión de escritorio con informes en PDF, y scripts y una guía para mover el servidor a otro ordenador |
| 1.3 | Lo que pidió el uso real con amigos: confirmación y cambio del email, @usuario, foto de perfil, contraofertas, notificaciones, reportes, sanciones y el panel del servidor; versión para Windows con su instalador |
| 1.4 | Catálogo de juegos con carátulas, portadas subidas por los usuarios, ficha retro, lista de deseos con condiciones, favoritos guardados en la cuenta e interfaz en relieve |

### 3.2. Qué queda fuera y por qué

| Fuera del alcance | Por qué | Impacto |
| --- | --- | --- |
| Pagos dentro de la app | Es lo más costoso de construir y de hacer seguro, y exige cumplir normativa de pagos | La compraventa se cierra entre comprador y vendedor, como en los grupos de coleccionistas |
| Envíos | Requiere acuerdos con empresas de transporte | Igual que los pagos: lo acuerdan las dos partes |
| Valoración del vendedor en cada venta | La app no sabe si la venta se completó fuera de ella | Se valora la biblioteca de cada usuario y se puede reportar a quien no cumple |
| Notificaciones push desde un servidor | Necesita Firebase y cuentas de desarrollador | En Android, el móvil comprueba los avisos cada 15 minutos; en la app abierta llegan en segundos |
| Precio orientativo y "tu colección vale…" | No dio tiempo antes de la congelación del 23 de noviembre | El precio lo pone cada vendedor; se puede ampliar (apartado 8.3) |
| Tiendas verificadas, minijuego oculto y guía anti-réplicas | Mismo motivo | Son extras: no cambian lo que la app hace |
| Editar las condiciones de un deseo | Para no añadir una pantalla y un endpoint en el último momento | Se quita el deseo y se añade otra vez con las condiciones nuevas |

Ninguna de estas limitaciones impide el objetivo del proyecto: la app permite catalogar, buscar, comprar y vender videojuegos retro con sus datos propios, de principio a fin.

---

## 4. Planificación

### 4.1. Cómo trabajé

Trabajé por fases y versiones. Cada funcionalidad iba en su propia rama de Git (`feature/...` o `fix/...`) y solo se fusionaba con `main` cuando compilaba, pasaban sus pruebas y la había probado a mano, de forma que `main` siempre funcionaba. Cada versión cerrada lleva su etiqueta en Git (`v1.0.0`, `v1.1.0`...) y su entrada en el `CHANGELOG.md`.

Al terminar cada fase escribía su entrada en el diario de desarrollo (`docs/diario-desarrollo.md`): qué hice, qué decidí y qué alternativa descarté, y qué problemas salieron. En GitHub, una acción comprueba que todo compila y pasa las pruebas en cada cambio, y otra publica el APK y el instalador de Windows.

### 4.2. Tareas y tiempos

Las fechas salen del historial de Git. Las horas las completaré yo.

| # | Tarea | Fechas | Horas |
| --- | --- | --- | --- |
| 1 | Anteproyecto, especificación y primer prototipo solo para Android | 12/10/26 – 15/10/26 | [PENDIENTE] |
| 2 | Fases 1 a 8: base de datos, API, app Kotlin Multiplatform, compraventa y biblioteca. Cierre de la 1.0.0 | 10/11/26 – 11/11/26 | [PENDIENTE] |
| 3 | Versión 1.1: plataformas y modelos, amigos, chat, reseñas, deseos, comentarios y actualizaciones | 12/11/26 – 13/11/26 | [PENDIENTE] |
| 4 | Versión 1.2: app de gestión y guía para mover el servidor | 13/11/26 | [PENDIENTE] |
| 5 | Versión 1.3: publicación con ngrok, uso real con amigos, correo, contraofertas, notificaciones, reportes, sanciones, panel del servidor y versión para Windows | 14/11/26 – 18/11/26 | [PENDIENTE] |
| 6 | Versión 1.4: catálogo de juegos y portadas, ficha retro, deseos con condiciones e interfaz en relieve. Congelación de funcionalidades | 18/11/26 – 23/11/26 | [PENDIENTE] |
| 7 | Entrega: script de entrega, memoria, manuales, guía de estudio y vídeo | 23/11/26 – 29/11/26 | [PENDIENTE] |
| 8 | Defensa | 01/12/26 | — |
| | **Total** | | **[PENDIENTE]** |

### 4.3. Por qué planifiqué así

- **Lo obligatorio primero.** La app de gestión la pedía el anteproyecto, así que entró en la 1.2, antes que las fases nuevas.
- **Versiones pequeñas y cerradas.** Si el tiempo se acababa a mitad de camino, siempre había una versión entregable.
- **El uso real manda.** Publicar la app para unos amigos en la 1.3 cambió las prioridades: confirmar el email hacía falta en cuanto la app estuvo abierta a cualquiera, y los reportes y el panel del servidor, en cuanto hubo usuarios de verdad. Esas tareas pasaron por delante de las planificadas.
- **Una fecha de congelación.** El 23 de noviembre dejé de añadir funcionalidades para dedicar la última semana a la entrega. Lo que no estaba estable ese día pasó a líneas futuras.

### 4.4. Recursos de cada actividad

| Actividad | Recursos |
| --- | --- |
| Desarrollo de la app | Ordenador con Windows, Android Studio, emulador y móvil Android; un Mac con Xcode para compilar iOS |
| API y base de datos | IntelliJ IDEA, MySQL 8 y MySQL Workbench |
| App de gestión | IntelliJ IDEA, con las plantillas de los informes (`.jrxml`) escritas a mano |
| Pruebas con usuarios | La API publicada en internet con ngrok y unos amigos con la app instalada |
| Publicación de versiones | GitHub Actions, que compila y firma el APK y el instalador de Windows |

### 4.5. Permisos y autorizaciones

- **Datos del catálogo.** Los nombres, regiones y códigos de los juegos vienen de las listas de No-Intro y Redump que publica el proyecto libretro (libretro-database), y las carátulas, de libretro-thumbnails. Los uso con fines educativos y sin ánimo de lucro, citando la fuente. Las carátulas son imágenes de las cajas originales, con derechos de sus editores: para un uso comercial habría que revisar esas condiciones y, sobre todo, apoyarse en las portadas que suben los propios usuarios, que es el flujo que ya tiene la app.
- **Protección de datos (RGPD).** La app guarda lo mínimo: nombre, @usuario, email, ciudad opcional y foto opcional. Las contraseñas y los códigos de confirmación se guardan solo como hash BCrypt, y nadie ve el email de otro. Para lanzarla al público harían falta una política de privacidad, el consentimiento al registrarse y una forma de borrar la cuenta (ahora los usuarios se bloquean, no se borran).
- **Publicación en las tiendas.** Durante el proyecto la app se instala directamente (APK en Android e instalador en Windows) y en iOS con un Apple ID gratuito. Publicarla en Google Play y en la App Store exige una cuenta de desarrollador en cada una (apartado 6).
- **Servicios de terceros.** ngrok con una cuenta gratuita y su dirección fija, y el correo con una contraseña de aplicación de Gmail que nunca está en el repositorio.
- **Licencias del software.** Todas las librerías son de código abierto (Apache 2.0, MIT, LGPL en JasperReports) y la letra Nunito tiene licencia SIL Open Font License.

### 4.6. Procedimientos

- **Una rama por funcionalidad** y `main` siempre estable; commits pequeños con mensajes en español.
- **Antes de fusionar:** compilación completa de las tres partes, pruebas automáticas y prueba manual.
- **Cambios en la base de datos:** cada versión trae su script de migración (`database/migraciones/`), que pasa una base de datos de la versión anterior a la nueva sin perder datos. Antes, una copia de seguridad con `exportar-datos.ps1`.
- **Nada de secretos en el repositorio:** contraseñas y claves en archivos ignorados por Git o en variables de entorno.
- **La entrega se genera con un script** (`generar-entrega.bat`) que comprueba las pruebas y que no se cuela ningún secreto.

---

## 5. Medios a utilizar

### 5.1. Equipos

| Equipo | Uso | Características |
| --- | --- | --- |
| Ordenador principal (Windows 11) | Desarrollo, servidor de la API y MySQL | [PENDIENTE: procesador, RAM y disco] |
| Móvil Android | Pruebas de la app en un dispositivo real | [PENDIENTE: modelo y versión de Android] |
| Mac | Compilar y probar la versión de iOS | [PENDIENTE: modelo] |

### 5.2. Software

| Herramienta | Para qué |
| --- | --- |
| Kotlin 2.4, Compose Multiplatform 1.12 | La app (Android, iOS y Windows) |
| Ktor Client, Room, Coil, FileKit, Navigation Compose | Llamadas a la API, preferencias locales, imágenes, galería y cámara, y navegación |
| Spring Boot 3.5 (Kotlin), Spring Data JPA, Spring Security, jjwt | La API REST |
| MySQL 8 y MySQL Workbench | Base de datos |
| Java Swing con FlatLaf, JDBC y JasperReports | App de gestión e informes en PDF |
| JUnit 5, Mockito, kotlin.test y Ktor MockEngine | Pruebas automáticas |
| Android Studio, IntelliJ IDEA y Xcode | Entornos de desarrollo |
| Git, GitHub y GitHub Actions | Control de versiones, compilación y publicación automáticas |
| ngrok | Publicar la API en internet durante las pruebas con usuarios |
| jpackage y WiX | El `.exe` de la app de gestión y el instalador de Windows de la app |

### 5.3. Recursos humanos

Un único desarrollador (yo), con el seguimiento de los tutores del módulo. Unos amigos usaron la app durante la versión 1.3 y sus comentarios marcaron qué hacer después.

---

## 6. Presupuesto

Es una estimación de lo que costaría el proyecto en una empresa.

| Concepto | Cálculo | Importe |
| --- | --- | --- |
| Trabajo de desarrollo | [PENDIENTE: horas] h × 20 €/h (precio orientativo de un programador junior) | [PENDIENTE] |
| Equipos | Amortización del ordenador, el móvil y el Mac durante el proyecto | [PENDIENTE] |
| Software | Herramientas gratuitas o de código abierto (versiones Community) | 0 € |
| Cuenta de desarrollador de Google Play | Pago único | 25 € |
| Cuenta de desarrollador de Apple | Al año | 99 € |
| Servidor para producción | Un servidor virtual pequeño (estimación) | [PENDIENTE: €/mes] |
| **Total** | | **[PENDIENTE]** |

Durante el proyecto no he tenido gastos: el servidor es mi propio ordenador, publicado con la cuenta gratuita de ngrok, y la app se instala sin pasar por las tiendas.

---

## 7. Diseño técnico

### 7.1. Arquitectura

La app sigue una arquitectura en capas sencilla:

```text
Pantalla (Compose)  -->  ViewModel  -->  Repositorio  -->  ClienteApi (Ktor) / preferencias (Room)
```

- **Pantalla:** dibuja el estado y avisa al ViewModel de lo que hace el usuario. No tiene lógica.
- **ViewModel:** guarda el estado (cargando, contenido o error), valida los formularios y llama a los repositorios.
- **Repositorio:** una clase por tema (anuncios, ofertas, catálogo, biblioteca, chat...).
- **ClienteApi y Room:** el acceso a la API y a las preferencias guardadas en el dispositivo.

Casi todo el código está en `commonMain`. Lo que depende de cada sistema (el motor HTTP, el almacén cifrado, el sonido, la cámara) va en `androidMain`, `iosMain` y `escritorioMain` con `expect`/`actual`, y es lo mínimo posible.

La API sigue la estructura típica de Spring: `Controller → Service → Repository → MySQL`. Los controladores validan la entrada, los servicios tienen las reglas y los permisos, y nunca se devuelven las entidades, sino DTO propios.

| Parte | Líneas de código (sin pruebas) |
| --- | --- |
| App (código común) | unas 17.700 |
| API | unas 6.300 |
| App de gestión | unas 5.400 |

### 7.2. Base de datos

25 tablas, con nombres en español, en singular y en `snake_case`, y el juego de caracteres `utf8mb4`. Las más importantes:

| Tabla | Qué guarda |
| --- | --- |
| `usuario` | Usuarios y administradores: @usuario único, contraseña en BCrypt, sanciones y desde cuándo valen sus tokens |
| `plataforma`, `modelo` | Las 54 plataformas (con "Otra") y sus modelos (Fat, Slim, Lite...) |
| `juego_catalogo` | Los juegos del catálogo: título, plataforma, región y código de serie |
| `caratula_juego`, `caratula_propuesta` | Las carátulas del catálogo y las que suben los usuarios, pendientes de revisar |
| `producto` | Lo que se vende (juego, consola o accesorio) de una plataforma |
| `anuncio`, `foto` | Los anuncios con su precio, conservación, caja, manual, insertos, región y estado, y sus fotos (hasta 5) |
| `elemento_biblioteca`, `valoracion_biblioteca` | La colección de cada usuario y sus valoraciones |
| `oferta` | Ofertas sobre un anuncio o un objeto de biblioteca (exactamente uno de los dos, con un `CHECK`) |
| `conversacion`, `mensaje` | El chat, incluidos los mensajes de oferta |
| `deseo` | La lista de deseos, con sus condiciones opcionales |
| `resena`, `me_gusta_resena`, `comentario_resena` | Reseñas de juegos y lo que se dice de ellas |
| `aviso`, `reporte`, `registro_moderacion` | Avisos a los usuarios, reportes y lo que hace el administrador |

Algunas reglas se cumplen en la propia base de datos, para no depender solo de la API: importes con `CHECK > 0`, una sola valoración, amistad o conversación por pareja (`UNIQUE`), y al borrar un anuncio se borran sus fotos y sus ofertas (`ON DELETE CASCADE`).

### 7.3. Seguridad

- **Contraseñas** con BCrypt; mínimo 8 caracteres, con letras y números.
- **JWT** que caduca a las 72 horas y deja de valer al cerrar sesión o al ser bloqueado (apartado 2.5).
- **Permisos en el servidor:** cada servicio comprueba que el usuario puede hacer lo que pide; si no, 403.
- **Límite de intentos:** 5 contraseñas incorrectas seguidas bloquean el login 15 minutos.
- **Fotos comprobadas por su firma** (los primeros bytes), no por lo que dice quien las sube.
- **Datos cifrados en el dispositivo:** el token, en el Android Keystore, el llavero de iOS o la protección de datos de Windows.
- **Sin secretos en el repositorio**, comprobado también al generar la entrega.

### 7.4. Pruebas

| Parte | Pruebas automáticas | Qué comprueban |
| --- | --- | --- |
| API | 180 (JUnit 5 y Mockito, sin base de datos) | JWT y su revocación, límite de intentos, reglas de las ofertas, permisos, catálogo, ficha retro, condiciones de los deseos y avisos |
| App | 182 (kotlin.test con un servidor simulado) | ViewModels, validaciones de los formularios, buscador del catálogo, condiciones de los deseos y contraste de los colores del tema |
| App de gestión | 45 (JUnit 5) | Acceso solo para administradores, filtro del catálogo, portadas, informes, configuración y recarga de las tablas |

Además seguí un guion de pruebas manuales en el emulador, en un móvil real y en Windows, que es también el guion de la demostración.

---

## 8. Ejecución

### 8.1. Cómo se monta

La entrega (`GameTrader-1.4.0.zip`) trae un `LEEME.txt` con el orden:

1. **MySQL 8** en el puerto 3307.
2. **Base de datos:** `schema.sql`, `plataformas.sql` y `datos_prueba.sql` y, si se quiere, el catálogo (`catalogo-sin-caratulas.sql`).
3. **API:** se rellena `arrancar-api.bat` con la contraseña de MySQL y la clave JWT y se lanza (Java 17 o más nuevo). Escucha en el puerto 8080.
4. **App de gestión:** se rellena su `config.properties` y se abre `Game Trader Gestion.exe`. Desde ella también se arranca y se para la API.
5. **App:** el `.apk` en Android o el instalador en Windows.

Con los datos de prueba se entra, por ejemplo, con `laura@test.com`, y en la app de gestión con `admin@gametrader.com` (las contraseñas están en el README de la base de datos).

### 8.2. Funcionamiento

Las capturas están hechas con la app de verdad y datos de demostración (usuarios inventados), para no enseñar datos de usuarios reales.

![Figura 1. Inicio en el móvil, en modo claro y en modo oscuro](capturas/inicio-claro-movil.jpg|capturas/inicio-oscuro-movil.jpg)

![Figura 2. Detalle de un anuncio en el ordenador, con la ficha retro](capturas/detalle-claro-escritorio.jpg)

![Figura 3. Una oferta en el Buzón y dentro del chat](capturas/buzon-claro-movil.jpg|capturas/chat-claro-movil.jpg)

![Figura 4. La biblioteca con los juegos favoritos y la lista de deseos con sus condiciones](capturas/biblioteca-claro-movil.jpg|capturas/deseos-claro-movil.jpg)

![Figura 5. Los avisos y las reseñas, en modo oscuro](capturas/avisos-oscuro-movil.jpg|capturas/resenas-oscuro-movil.jpg)

![Figura 6. La versión de escritorio en modo oscuro, con el menú lateral](capturas/inicio-oscuro-escritorio.jpg)

![Figura 7. La app de gestión: la sección Servidor](capturas/admin-servidor.png)

Un recorrido por lo principal:

1. **Inicio:** el catálogo de anuncios con su buscador y sus filtros (plataforma, modelo, región, completitud, precio), y el feed de reseñas.
2. **Detalle de un anuncio:** fotos, precio, ficha retro (completitud, insertos, región) y el vendedor.
3. **Vender:** el formulario con el juego del catálogo, las fotos, la región y lo que incluye.
4. **Buzón:** las conversaciones y las ofertas recibidas y enviadas.
5. **Chat con una oferta:** aceptar, rechazar o contraofertar desde la conversación.
6. **Biblioteca:** la colección con sus carátulas y los juegos favoritos destacados.
7. **Reseñar un juego:** el campo "Juego del catálogo" con sus resultados y su carátula.
8. **Lista de deseos:** un deseo con sus condiciones y los anuncios que las cumplen.
9. **Avisos:** un juego deseado a la venta y "alguien lo tiene en su biblioteca".
10. **App de gestión:** la revisión de portadas, los tickets y un informe en PDF.

### 8.3. Conclusiones y líneas futuras

He cumplido los objetivos del apartado 1: la app permite catalogar, comprar, vender y compartir colecciones de videojuegos retro con sus datos propios, funciona en Android, iOS y Windows con el mismo código, el administrador tiene su app de gestión y la lógica importante está cubierta por más de 400 pruebas automáticas. Además la han usado personas reales, y la versión 1.3 recoge lo que pidieron.

Lo que más me ha costado y más he aprendido:

- **Kotlin Multiplatform:** separar lo común de lo específico con `expect`/`actual`, y compilar el código de iOS desde Windows para encontrar errores sin tener el Mac a mano (Kotlin/Native no admite comas en los nombres de las pruebas).
- **Usuarios de verdad:** al pasar la app a unos amigos salieron cosas que no se ven probando solo, como que los correos tardaban 18 segundos o que un registro cortado no se podía repetir. Aprendí a buscar la causa con datos antes de cambiar nada.
- **Datos de terceros:** importar 57.000 juegos me obligó a filtrar bien (la primera versión dejaba pasar conversiones de aficionados) y a que una descarga cortada no pudiera vaciar el catálogo.

**Líneas futuras:**

- Precio orientativo de cada juego, con la mediana de las ventas cerradas, y "tu colección vale aprox. X €".
- Tiendas verificadas con su ubicación y "Cómo llegar".
- Guía para detectar réplicas al anunciar un cartucho.
- Editar las condiciones de un deseo, e intercambios: ofrecer un objeto de la biblioteca a cambio de un anuncio.
- Notificaciones push desde un servidor, para que lleguen al momento también en iOS.
- Borrar la cuenta desde la app, para cumplir del todo el RGPD.

### 8.4. Bibliografía y recursos

- Documentación de Kotlin y Kotlin Multiplatform: kotlinlang.org/docs
- Documentación de Compose Multiplatform: jetbrains.com/compose-multiplatform
- Documentación de Android para desarrolladores: developer.android.com
- Documentación de Ktor Client: ktor.io/docs
- Documentación de Spring Boot, Spring Data JPA y Spring Security: docs.spring.io
- Manual de referencia de MySQL 8: dev.mysql.com/doc
- Listas de juegos de No-Intro y Redump, de libretro-database: github.com/libretro/libretro-database
- Carátulas de libretro-thumbnails: github.com/libretro-thumbnails
- Letra Nunito (SIL Open Font License): github.com/googlefonts/nunito
- Apuntes de los módulos del ciclo de Desarrollo de Aplicaciones Multiplataforma.
