# Especificación del proyecto · Game Trader

Este documento describe **qué es Game Trader y cómo está construido**: la base de datos, el backend y la app móvil. Lo escribí al empezar el desarrollo de la versión 1.0, a partir del anteproyecto, y es la referencia de cada fase. Los cambios posteriores a la 1.0 están en `docs/directrices-diseno-y-evolucion.md` (apartados 14 a 16) y en el diario de desarrollo. El alcance final de la entrega (el catálogo de juegos y los bloques hasta el 23 de noviembre de 2026) está en el apartado 17 de ese documento.

---

## 1. Qué es Game Trader

App de compraventa de consolas, videojuegos y accesorios retro entre particulares. Cada anuncio indica la plataforma, el estado de conservación y si incluye caja y manual, que es lo que más se valora en el mercado retro.

Los usuarios pueden:

- Registrarse e iniciar sesión.
- Buscar anuncios por texto, plataforma, tipo, estado de conservación y precio.
- Ver el detalle de un anuncio con sus fotos.
- Publicar anuncios con hasta 5 fotos, editarlos, marcarlos como reservados o vendidos y borrarlos.
- Guardar anuncios en favoritos.
- Hacer ofertas. El vendedor las acepta o las rechaza. Al aceptar una, el anuncio queda reservado, el resto de ofertas pendientes se rechazan y los dos usuarios ven el email del otro para ponerse de acuerdo.
- **Tener una biblioteca personal**: el registro de lo que el usuario tiene en su colección, esté o no a la venta. Es la parte social de la app:
  - Cualquier usuario puede ver la biblioteca de otro desde su perfil público.
  - Las bibliotecas reciben **valoraciones** de otros usuarios, de 1 a 5 estrellas y con un comentario opcional.
  - Se pueden hacer **ofertas sobre los objetos de una biblioteca**, aunque no estén a la venta, por si el dueño se anima a venderlos.
  - Cada usuario puede **desactivar las ofertas sobre su biblioteca**, y entonces deja de recibir ofertas nuevas.

**Fuera del alcance de la 1.0:** pagos reales, envíos, chat entre usuarios y valoraciones de vendedores por cada venta. Las únicas valoraciones que existen son las de las bibliotecas. (En la versión 1.1 se añadieron el chat y los amigos; los motivos están en el diario.)

---

## 2. Partes del proyecto

Esta especificación cubre tres partes:

1. **Base de datos:** revisada y con nombres simples y autoexplicativos (apartado 5).
2. **Backend:** la API REST en Spring Boot con Kotlin (apartado 6).
3. **Frontend:** la app móvil en Kotlin Multiplatform y Compose Multiplatform, para Android e iOS (apartado 7).

Quedan aparte:

- La app de gestión de escritorio (Java Swing y JasperReports), el instalador y la memoria.
- El despliegue. Más adelante un portátil hará de servidor, con MySQL y la API, y el móvil se conectará por la red local. Por eso **ninguna dirección, puerto, usuario ni contraseña va fija en el código**: todo sale de la configuración (backend) o de la pantalla de ajustes (app).
- La compilación de iOS. Desarrollo en Windows y la parte de iOS se compila después en un Mac con Xcode. El proyecto queda preparado para ello, pero el desarrollo no depende de poder compilar iOS.

---

## 3. Criterios de calidad: profesional, pero defendible

Tengo que poder explicar cualquier parte del código ante el tribunal de DAM. Eso marca el estilo de todo el proyecto:

- **Sencillo antes que ingenioso.** Arquitectura en capas clara y nada que no se pueda explicar en dos frases. Sin Clean Architecture con cinco capas, sin frameworks de inyección de dependencias (las dependencias se crean a mano en un contenedor sencillo) y sin abstracciones "por si acaso".
- **Calidad profesional en lo que se ve:** validación de todos los datos, mensajes de error claros para el usuario, estados de carga, vacío y error en cada pantalla, y confirmación antes de borrar.
- **Nombres en español, simples y autoexplicativos**, en todo el proyecto: tablas, columnas, clases, funciones y variables. Que un nombre diga qué es sin tener que leer el código. Las palabras técnicas habituales se quedan en inglés (`ViewModel`, `Repository`, `Response`, `id`).
  - Bien: `precio`, `incluyeCaja`, `ofertasRecibidas`, `cargarCatalogo()`, `fechaPublicacion`.
  - Mal: `p`, `flag`, `data2`, `tmp`, `handleIt()`, abreviaturas como `prc` o `usr`.
- **Comentarios en español**, breves, encima de cada clase y de cada función importante: para qué sirve, no qué hace cada línea.
- **Ningún texto visible para el usuario escrito en el código.** Todos van en los recursos de idioma, en castellano y en gallego.
- **Sin contraseñas ni claves en el repositorio.**
- **Sin código muerto ni comentado.**

---

## 4. Punto de partida

Al empezar la versión 1.0, el repositorio tenía esto:

```
game_trader/
├── android/     Primer prototipo Android (Compose): tema, navegación y catálogo con datos de prueba
├── api/         API Spring Boot en Kotlin, escrita pero sin compilar todavía
├── database/    schema.sql y datos_prueba.sql (MySQL)
├── docs/        Documentación
```

- **`android/`**: prototipo con Jetpack Compose. Tema minimalista en blanco, negro y grises con modo oscuro, una barra inferior con 5 secciones (Inicio, Favoritos, Vender, Buzón y Perfil), el modelo `Anuncio` con el enum `EstadoConservacion`, una `TarjetaAnuncio` y el catálogo en Inicio con datos de prueba. **Se reutiliza en la migración a Multiplatform** (apartado 7.6).
- **`api/`**: el backend, con su `README.md`. Lo primero era compilarlo, arreglar lo que fallara y probarlo contra MySQL.
- **`database/`**: 6 tablas y datos de prueba. Todos los usuarios de prueba tienen la contraseña `1234`. En desarrollo, MySQL escucha en el **puerto 3307**.

---

## 5. Base de datos (MySQL)

### 5.1 Convenciones de nombres

- Tablas en **singular**, en español y en `snake_case`: `usuario`, `anuncio`, `foto`.
- Clave primaria siempre `id`.
- Claves foráneas: `<tabla>_id`, o el papel que cumplen cuando lo aclara: `vendedor_id`, `comprador_id`.
- Booleanos que se lean como una pregunta de sí o no: `bloqueado`, `incluye_caja`, `incluye_manual`.
- Fechas con el prefijo `fecha_`: `fecha_registro`, `fecha_publicacion`, `fecha_venta`.
- Sin abreviaturas ni la letra ñ: `anio_lanzamiento`, `contrasena_hash`.
- Valores de los `ENUM` en MAYÚSCULAS. Son **exactamente los mismos** en la base de datos, la API y la app.

### 5.2 Cambios sobre el esquema inicial

Revisé el esquema del prototipo y apliqué, como mínimo, estos cambios. Cualquier otro nombre confuso se cambia con el mismo criterio y se apunta en el diario.

| Tabla | Antes | Pasa a | Por qué |
| --- | --- | --- | --- |
| `usuario` | `password_hash` | `contrasena_hash` | Todo el esquema en español |
| `plataforma` | `anio` | `anio_lanzamiento` | `anio` a secas no dice de qué año se trata |
| `anuncio` | `estado_conservacion` | `conservacion` | Así no se confunde con `estado` |
| `anuncio` | `estado` | `estado` (se mantiene) | Disponible, reservado, vendido o retirado |
| `imagen_anuncio` | (tabla) | `foto` | Más corto y claro |
| `foto` | `ruta` | `archivo` | Guarda el nombre del archivo, no una ruta |
| `foto` | `orden` | `posicion` | Posición de la foto dentro del anuncio |

### 5.3 Esquema de la 1.0

- **`usuario`**: `id`, `nombre`, `email` (único), `contrasena_hash`, `ciudad`, `rol` (`USUARIO`, `ADMIN`), `bloqueado`, `fecha_registro`.
- **`plataforma`**: `id`, `nombre` (único), `fabricante`, `anio_lanzamiento`.
- **`producto`**: `id`, `titulo`, `tipo` (`CONSOLA`, `JUEGO`, `ACCESORIO`), `plataforma_id`.
- **`anuncio`**: `id`, `vendedor_id`, `producto_id`, `descripcion`, `precio`, `conservacion` (`SIN_ABRIR`, `COMO_NUEVO`, `MUY_BUENO`, `BUENO`, `ACEPTABLE`, `PARA_PIEZAS`), `incluye_caja`, `incluye_manual`, `estado` (`DISPONIBLE`, `RESERVADO`, `VENDIDO`, `RETIRADO`), `fecha_publicacion`, `fecha_venta`.
- **`foto`**: `id`, `anuncio_id`, `archivo`, `posicion`. Único por (`anuncio_id`, `posicion`).
- **`oferta`**: `id`, `anuncio_id`, `elemento_biblioteca_id`, `comprador_id`, `importe`, `estado` (`PENDIENTE`, `ACEPTADA`, `RECHAZADA`), `fecha`. Una oferta va **o** a un anuncio **o** a un objeto de una biblioteca: las dos columnas admiten nulos y un `CHECK` obliga a que haya exactamente una de las dos.

Tablas y columnas de la biblioteca:

- **`usuario`**: columna `acepta_ofertas_biblioteca` (`BOOLEAN`, por defecto `TRUE`).
- **`elemento_biblioteca`**: cada objeto que un usuario tiene en su colección. Columnas: `id`, `usuario_id`, `producto_id`, `conservacion`, `incluye_caja`, `incluye_manual`, `comentario` (nota personal del dueño, opcional), `foto` (nombre de archivo, opcional, una sola foto por objeto) y `fecha_alta`. Reutiliza `producto`, igual que los anuncios.
- **`valoracion_biblioteca`**: `id`, `propietario_id` (dueño de la biblioteca), `autor_id` (quien valora), `puntuacion` (`TINYINT`, con `CHECK` entre 1 y 5), `comentario` (opcional) y `fecha`. Único por (`propietario_id`, `autor_id`): cada usuario valora una biblioteca una sola vez y puede cambiar su valoración.

Los datos de prueba incluyen objetos en las bibliotecas de los usuarios de prueba, algunas valoraciones, alguna oferta sobre un objeto de biblioteca y un usuario con las ofertas de biblioteca desactivadas.

Reglas que se mantienen del esquema inicial:

- Dinero en `DECIMAL(8,2)` con `CHECK` mayor que 0.
- `ON DELETE CASCADE` de `foto` y `oferta` hacia `anuncio`, y de `oferta` hacia `elemento_biblioteca`.
- Un usuario con anuncios no se puede borrar: se bloquea.
- Juego de caracteres `utf8mb4`.

### 5.4 Resultado

- `database/schema.sql`, que se puede ejecutar varias veces y deja la base de datos limpia (`DROP DATABASE IF EXISTS`).
- `database/datos_prueba.sql` adaptado a los nuevos nombres.
- Las entidades JPA de la API con los nuevos nombres.
- Un comentario breve en `schema.sql` encima de cada tabla explicando qué guarda.

---

## 6. Backend (`api/`)

### 6.1 Tecnología

Spring Boot 3.5 con Kotlin, Gradle con Kotlin DSL, Spring Web, Spring Data JPA, Bean Validation, Spring Security con JWT (jjwt) y BCrypt, y el driver de MySQL. JDK 17 o superior.

### 6.2 Arquitectura

Capas: `controller` → `service` → `repository` → MySQL, más los paquetes `model` (entidades), `dto` (lo que entra y sale de la API), `security`, `config` y `exception`.

- Los controladores nunca devuelven entidades, solo DTO.
- Cada método de servicio es una transacción.
- `ddl-auto: none`: el esquema lo crea `schema.sql`.
- La configuración sale de `application.yml` y se sobrescribe con `api/config/application.yml` (ignorado por Git) o con variables de entorno: `DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` y `FOTOS_DIR`. Así funciona igual en el PC de desarrollo y en el portátil servidor.

### 6.3 Contrato de la API

El JSON va en `camelCase` y las fechas en ISO 8601. Todo está documentado en `api/README.md`.

| Método | Ruta | Acceso | Para qué |
| --- | --- | --- | --- |
| POST | `/api/auth/registro` | Pública | Crear una cuenta. Devuelve token y usuario |
| POST | `/api/auth/login` | Pública | Iniciar sesión. Devuelve token y usuario |
| GET / PUT | `/api/usuarios/me` | Token | Ver y editar el perfil (nombre y ciudad) |
| GET | `/api/usuarios/me/anuncios` | Token | Mis anuncios, en todos sus estados |
| GET | `/api/plataformas` | Pública | Lista de plataformas |
| GET | `/api/productos?plataformaId=&texto=` | Pública | Sugerir títulos al publicar |
| GET | `/api/anuncios?plataformaId=&tipo=&conservacion=&precioMin=&precioMax=&texto=` | Pública | Catálogo: anuncios disponibles y reservados |
| GET | `/api/anuncios/{id}` | Pública | Detalle de un anuncio |
| POST | `/api/anuncios` | Token | Publicar un anuncio |
| PUT | `/api/anuncios/{id}` | Vendedor | Editar un anuncio |
| PATCH | `/api/anuncios/{id}/estado` | Vendedor | Cambiar el estado del anuncio |
| DELETE | `/api/anuncios/{id}` | Vendedor o admin | Borrar un anuncio con sus fotos y ofertas |
| POST | `/api/anuncios/{id}/fotos` | Vendedor | Subir una foto (multipart, campo `archivo`) |
| GET | `/api/fotos/{id}` | Pública | Descargar una foto |
| DELETE | `/api/fotos/{id}` | Vendedor o admin | Borrar una foto |
| POST | `/api/anuncios/{id}/ofertas` | Token | Hacer una oferta |
| GET | `/api/ofertas/enviadas` | Token | Ofertas que he hecho |
| GET | `/api/ofertas/recibidas` | Token | Ofertas recibidas en mis anuncios |
| POST | `/api/ofertas/{id}/aceptar` | Vendedor | Aceptar una oferta |
| POST | `/api/ofertas/{id}/rechazar` | Vendedor | Rechazar una oferta |

**Endpoints de la biblioteca:**

| Método | Ruta | Acceso | Para qué |
| --- | --- | --- | --- |
| GET | `/api/usuarios/{id}` | Pública | Perfil público: nombre, ciudad, número de objetos de su biblioteca, valoración media, número de valoraciones y si acepta ofertas de biblioteca |
| GET | `/api/usuarios/{id}/biblioteca` | Pública | Biblioteca de un usuario |
| GET | `/api/usuarios/{id}/valoraciones` | Pública | Valoraciones de su biblioteca, de la más reciente a la más antigua |
| PUT | `/api/usuarios/{id}/valoraciones` | Token | Crear o cambiar mi valoración de esa biblioteca |
| GET | `/api/bibliotecas?texto=&plataformaId=` | Pública | Descubrir bibliotecas: usuarios con objetos, ordenados por valoración media. El filtro busca por los objetos que contienen |
| GET / POST | `/api/usuarios/me/biblioteca` | Token | Ver mi biblioteca y añadir un objeto |
| PUT / DELETE | `/api/usuarios/me/biblioteca/{id}` | Dueño | Editar o quitar un objeto |
| POST | `/api/usuarios/me/biblioteca/{id}/foto` | Dueño | Subir o cambiar la foto del objeto (multipart, campo `archivo`) |
| GET | `/api/biblioteca/{id}/foto` | Pública | Descargar la foto del objeto |
| POST | `/api/biblioteca/{id}/ofertas` | Token | Hacer una oferta sobre un objeto de una biblioteca |

`PUT /api/usuarios/me` acepta también `aceptaOfertasBiblioteca`, el interruptor para recibir o no ofertas sobre la biblioteca. Las ofertas de `/api/ofertas/enviadas` y `/recibidas` incluyen un campo `origen` (`ANUNCIO` o `BIBLIOTECA`), con el título del objeto y el id del anuncio o del objeto de biblioteca, según corresponda.

Con el cambio de nombres de la base de datos, en la API **`imagenes` pasa a `fotos`** (rutas, DTO y clases) y **`estadoConservacion` pasa a `conservacion`**.

### 6.4 Reglas de negocio

- Contraseñas guardadas solo con BCrypt. El login falla con el mismo mensaje tanto si el email no existe como si la contraseña es incorrecta.
- El token JWT caduca a las 72 horas. Un usuario bloqueado deja de poder usar la API al momento, aunque tenga un token válido.
- Solo el vendedor puede editar su anuncio, cambiarle el estado o gestionar sus fotos. Borrar lo pueden hacer el vendedor o un administrador. Un anuncio vendido no se puede editar.
- Fotos: JPG, PNG o WEBP, hasta 5 MB y como máximo 5 por anuncio. Se guardan en disco con un nombre aleatorio y en la base de datos solo se guarda ese nombre. Se suben y se descargan como flujos de bytes, sin cargarlas enteras en memoria. Los archivos solo se borran cuando la transacción se confirma.
- Al publicar, si ya existe un producto con ese título en esa plataforma, se reutiliza. Si no, se crea.
- Ofertas:
  - No se puede ofertar en un anuncio propio ni en uno que no esté disponible.
  - Cada comprador puede tener una sola oferta pendiente por anuncio.
  - Al aceptar una: la oferta pasa a aceptada, el anuncio a reservado y el resto de ofertas pendientes de ese anuncio a rechazadas.
  - Las respuestas no incluyen nunca el email de comprador ni de vendedor. Cada oferta hecha, aceptada o rechazada se añade como mensaje (tipo `OFERTA`, `OFERTA_ACEPTADA` u `OFERTA_RECHAZADA`) en la conversación entre los dos.
- Biblioteca:
  - Solo el dueño añade, edita o quita objetos de su biblioteca.
  - Las ofertas sobre un objeto de biblioteca siguen las mismas reglas que las de anuncio, con dos diferencias. Si el dueño tiene desactivadas las ofertas de biblioteca, se rechazan con 409 y el mensaje "Este usuario no acepta ofertas sobre su biblioteca". Y aceptarla no cambia el estado de nada: solo se avisa por el chat para que se pongan de acuerdo.
  - Desactivar las ofertas de biblioteca bloquea solo las nuevas. Las pendientes se pueden seguir aceptando o rechazando.
  - Un usuario no puede valorar su propia biblioteca. La valoración media se calcula con una consulta y no se guarda en ninguna columna.
- Errores siempre con el mismo formato JSON y mensajes en español que la app pueda mostrar tal cual: `{"estado": 400, "mensaje": "...", "errores": {"campo": "..."}}`. Códigos: 400 datos no válidos, 401 sin token o login incorrecto, 403 sin permiso o cuenta bloqueada, 404 no existe, 409 conflicto de estado, 413 foto demasiado grande.

### 6.5 Pruebas

Pruebas unitarias de JWT, de las reglas de las ofertas (incluidas las de biblioteca y el interruptor para desactivarlas), de las valoraciones y de los permisos de anuncios, fotos y biblioteca. `./gradlew build` pasa sin errores.

---

## 7. Frontend: app móvil con Kotlin Multiplatform

### 7.1 Tecnología

| Necesidad | Librería |
| --- | --- |
| Interfaz compartida Android e iOS | **Compose Multiplatform** (Material 3) |
| Peticiones a la API | **Ktor Client** con `ContentNegotiation` (kotlinx.serialization) y la cabecera `Authorization: Bearer` |
| JSON | **kotlinx.serialization** |
| Datos locales (SQLite) | **Room KMP** con el driver SQLite incluido |
| Imágenes desde URL | **Coil 3** con soporte de red de Ktor |
| Navegación | **Navigation Compose** multiplataforma, con rutas tipadas |
| ViewModels | **lifecycle-viewmodel-compose** multiplataforma, con `StateFlow` |
| Fechas | **kotlinx-datetime** |
| Textos e idiomas | **Recursos de Compose Multiplatform** (`composeResources/values` y `values-gl`) |
| Elegir fotos | **FileKit**, selector de imágenes multiplataforma |
| Desenfoque del fondo (efecto cristal) | **Haze** (`dev.chrisbanes.haze`), compatible con Android e iOS |

Se usan versiones estables y compatibles entre sí, gestionadas con un catálogo de versiones (`gradle/libs.versions.toml`).

### 7.2 Estructura del proyecto

El proyecto sigue la estructura estándar de Kotlin Multiplatform para Android e iOS con la interfaz compartida, en la carpeta **`app/`**:

```
app/
├── composeApp/
│   └── src/
│       ├── commonMain/     Casi todo el código: pantallas, ViewModels, datos y modelo
│       ├── androidMain/    Solo lo específico de Android
│       └── iosMain/        Solo lo específico de iOS
└── iosApp/                 Proyecto de Xcode que arranca la app en iOS
```

Dentro de `commonMain`, los paquetes se organizan así:

```
com.alejandro.gametrader
├── modelo/       Anuncio, Usuario, Oferta, Plataforma y sus enums (los mismos valores que la API)
├── datos/
│   ├── remoto/   Cliente Ktor, DTO y una función por endpoint
│   ├── local/    Base de datos Room: favoritos y preferencias
│   └── *Repository.kt   Juntan lo remoto y lo local. Las pantallas solo hablan con ellos
├── ui/
│   ├── tema/       Colores, tipografía y tema claro/oscuro
│   ├── componentes/  TarjetaAnuncio, campos de formulario, diálogos, estados vacío/error/cargando
│   ├── navegacion/   Rutas y barra inferior
│   └── pantallas/    Una carpeta por pantalla, cada una con su ViewModel
└── ContenedorApp.kt  Crea el cliente, la base de datos y los repositorios (sin framework de DI)
```

- El código específico de una plataforma (reproducir un sonido, crear la base de datos Room, el motor HTTP) va en `androidMain` y `iosMain` con `expect`/`actual`, y es el mínimo posible.
- Cada pantalla expone un único estado (`StateFlow<...UiState>`) con sus casos de cargando, contenido, vacío y error. La pantalla solo pinta ese estado y envía eventos al ViewModel.

### 7.3 Pantallas

Menú flotante inferior con efecto cristal (apartado 7.5) con **5 secciones: Inicio, Favoritos, Vender, Buzón y Perfil.** Si no hay sesión iniciada, se muestra primero el login.

| Pantalla | Qué hace |
| --- | --- |
| **Login y registro** | Formularios validados. Al entrar, el token se guarda en local y la sesión se mantiene al cerrar la app |
| **Inicio (catálogo)** | Lista de anuncios con buscador y filtros (plataforma, tipo, conservación y rango de precio). Pull-to-refresh. Al tocar un anuncio se abre su detalle |
| **Detalle de anuncio** | Fotos deslizables, datos completos, vendedor y ciudad, botón de favorito y botón "Hacer oferta", que abre un diálogo con el importe. Si el anuncio es mío: editar, cambiar el estado y borrar con confirmación |
| **Favoritos** | Anuncios guardados en local con Room. Se pueden quitar |
| **Vender** | Formulario para publicar o editar: título (con sugerencias de `/api/productos`), tipo, plataforma, precio, conservación, caja, manual, descripción y hasta 5 fotos de la galería o la cámara. Valida antes de enviar |
| **Buzón** | Tres pestañas: mensajes, ofertas recibidas (con aceptar y rechazar) y ofertas enviadas. Cada oferta indica si es sobre un anuncio o sobre un objeto de biblioteca, y tiene un botón para ir al chat con la otra persona. En el chat, las ofertas se ven como tarjetas y el vendedor las puede aceptar o rechazar desde ahí. No se muestra nunca el email de nadie. Suena un sonido cuando se acepta una oferta |
| **Perfil** | Mis datos, editar perfil, mis anuncios con su estado, **mi biblioteca**, mi valoración media, acceso a ajustes y cerrar sesión |
| **Mi biblioteca** | Cuadrícula con los objetos de mi colección. Añadir, editar y quitar objetos, con una foto cada uno. Desde un objeto, botón "Poner a la venta", que abre Vender con los datos ya rellenados |
| **Perfil público** | Se abre al tocar el vendedor de un anuncio o una biblioteca. Muestra nombre, ciudad, valoración media con estrellas, su biblioteca, sus anuncios activos, las valoraciones recibidas y el botón "Valorar biblioteca". En cada objeto de la biblioteca, "Hacer oferta" si el dueño las acepta; si no, un aviso de que no acepta ofertas |
| **Descubrir bibliotecas** | En Inicio, una pestaña "Bibliotecas" al lado de "Anuncios", con las bibliotecas mejor valoradas y un buscador por juego o plataforma |
| **Ajustes** | Interruptor "Aceptar ofertas sobre mi biblioteca" (se guarda en la API), idioma (castellano o gallego), tema (claro, oscuro o el del sistema) y conexión con el servidor (URL, usuario y contraseña), con valores por defecto. Todo se guarda en local |

URL del servidor por defecto: `http://10.0.2.2:8080` en el emulador de Android y `http://localhost:8080` en el simulador de iOS. Las URL de las fotos que devuelve la API son relativas (`/api/fotos/3`): la app les pone delante la URL del servidor configurada.

### 7.4 Requisitos de la plantilla del centro

Son obligatorios, y la 1.0 no se da por terminada hasta que se cumplen todos:

| Requisito | Cómo se cumple |
| --- | --- |
| Autenticación | Login y registro contra la API, con token en cada petición |
| Preferencias en SQLite | Idioma, tema, filtros por defecto, sesión y favoritos guardados con Room |
| Preferencias de conexión | Pantalla de ajustes con URL, usuario y contraseña, con valores por defecto |
| Visualización | Catálogo con filtros, detalle, mis anuncios y ofertas |
| Formularios | Publicar y editar anuncio, hacer oferta y editar perfil |
| Multimedia | Fotos de los anuncios, sonido al aceptarse una oferta y animaciones de carga |
| Diseño adaptable | En tablet o en horizontal, el catálogo pasa a cuadrícula y el detalle a dos columnas (`WindowSizeClass`) |
| Imágenes por streams | Las fotos se suben y se descargan como flujo de bytes |
| Multi-idioma | Castellano y gallego, con todos los textos en recursos |
| Usabilidad | Menú flotante inferior, mensajes de error claros y confirmación antes de borrar |
| Validación | Campos obligatorios, precio mayor que 0, email válido y máximo 5 fotos, en la app y en la API |
| Personalización | Tema propio claro y oscuro |
| Navegación | Menú flotante inferior y diálogos modales para ofertas y confirmaciones |

### 7.5 Diseño visual

- **Minimalista y sobrio:** blanco, negro y grises, sin color de acento. En modo oscuro, fondo casi negro y texto blanco. Se mantienen los colores del prototipo.
- **La foto es la protagonista** de la tarjeta: imagen grande arriba y, debajo, título, plataforma, conservación, caja y manual, y el precio destacado. Si un anuncio no tiene fotos, se muestra un marcador neutro con un icono.
- Material 3, espaciado generoso y tipografía limpia.
- Estados de carga con indicadores o placeholders animados, nunca pantallas en blanco.

#### Menú inferior flotante, estilo "liquid glass"

La navegación principal no es la barra de Material pegada al borde, sino una **cápsula flotante de cristal translúcido**, al estilo del Liquid Glass de iOS. Es el elemento más reconocible de la app, así que tiene que quedar pulido.

**Forma y posición**

- Cápsula con las esquinas completamente redondeadas, separada **16 dp** de los laterales y **12 dp** por encima de la barra de navegación del sistema (respetando los `WindowInsets`, para que no se monte sobre los gestos de Android ni sobre la barra de inicio del iPhone).
- Altura de unos **64 dp**, con los 5 iconos repartidos por igual. Zona táctil de cada botón de al menos 48 × 48 dp.
- En tablet y en horizontal, el menú no ocupa todo el ancho: se centra con un ancho máximo de unos **420 dp**.

**Efecto cristal**

- El contenido **pasa por detrás del menú** al hacer scroll y se ve **desenfocado** a través de él. Se consigue con Haze: la pantalla es la fuente del desenfoque y el menú lo aplica, con un radio de unos 20–24 dp.
- Encima del desenfoque, un **tinte translúcido** del tema: en modo claro, blanco al 60–70 % de opacidad; en modo oscuro, casi negro al 50–60 %. Así los iconos se leen bien sobre cualquier foto.
- **Borde fino de luz**: 1 dp de blanco semitransparente (en torno al 30 % en claro y al 15 % en oscuro). Le da el aspecto de vidrio.
- **Sombra suave y difusa** debajo de la cápsula para separarla del contenido. Nada de sombras duras.
- Coherente con el estilo sobrio de la app: sin colores de acento, solo blancos, negros y grises.

**Estado seleccionado y animación**

- Debajo del icono activo hay una **píldora interior** algo más opaca que el resto del cristal. Al cambiar de sección, la píldora **se desliza** hasta el nuevo icono con una animación de muelle (`spring`), sin saltos.
- El icono activo se dibuja relleno, y los demás en contorno con el texto en gris.
- La etiqueta de texto **solo se muestra en la sección activa**. Las demás muestran solo el icono, con su `contentDescription` para la accesibilidad.
- Al pulsar, un pequeño efecto de escala (encoger un poco y volver) da sensación de respuesta física.

**Comportamiento**

- Al hacer scroll hacia abajo en listas largas, el menú se **encoge ligeramente** (menos alto y sin etiqueta) y recupera su tamaño al subir. Es sutil: nunca desaparece.
- Todas las listas reservan **espacio al final** (`contentPadding` inferior igual a la altura del menú más su margen), para que el último elemento no quede tapado.
- El menú se oculta en las pantallas secundarias que ocupan toda la vista (detalle de anuncio, formularios, ajustes), con una animación de deslizamiento hacia abajo.

**Compatibilidad**

- Haze desenfoca de verdad en **Android 12 o superior** y en **iOS**. En Android 7 a 11 no hay desenfoque: el menú usa el mismo tinte pero **más opaco** (en torno al 90 %), y sigue viéndose bien.
- El menú es **un solo componente** (`MenuFlotante`) en `ui/navegacion`, con los parámetros del efecto (radio de desenfoque, opacidad del tinte y del borde) como constantes con nombre al principio del archivo, para poder ajustarlos sin tocar la lógica.
- Se comprueba el contraste de iconos y textos sobre fondos claros, oscuros y sobre fotos con mucho color.

### 7.6 Migración desde el prototipo `android/`

- El tema, las secciones de navegación, el modelo y `TarjetaAnuncio` pasan a `commonMain`, adaptados a Compose Multiplatform.
- Los textos de `res/values/strings.xml` pasan a los recursos de Compose Multiplatform, con su traducción al gallego.
- Cuando la app nueva funciona en Android, se borra la carpeta `android/`.
- Paquete: `com.alejandro.gametrader`.

### 7.7 Preparación para iOS

- El proyecto `iosApp` se abre en Xcode y compila sin cambios en el código común.
- En el `Info.plist` se permiten las conexiones HTTP a la red local (`NSAllowsLocalNetworking`) y se describen los permisos de red local (`NSLocalNetworkUsageDescription`), fotos y cámara. En Android se permite el tráfico HTTP sin cifrar con una configuración de seguridad de red, porque el servidor está en la red local.
- Los pasos para compilar en el Mac están en `app/README.md`.

### 7.8 Pruebas

Pruebas en `commonTest` de los ViewModels principales (catálogo, publicar y ofertas) y de las validaciones de formularios.

---

## 8. Orden de trabajo

El trabajo se organiza por fases, y no se empieza una sin haber terminado la anterior. Al final de cada fase, todo compila y las pruebas pasan.

| Fase | Trabajo | Terminado cuando… |
| --- | --- | --- |
| 1 | Base de datos renombrada y API adaptada, compilada y probada | `schema.sql` y `datos_prueba.sql` se ejecutan sin errores y `GET /api/anuncios` devuelve los anuncios de prueba |
| 2 | Proyecto Kotlin Multiplatform creado, app migrada y menú flotante de cristal | La app arranca en el emulador de Android con el tema, el menú flotante con sus 5 secciones y la tarjeta |
| 3 | Login, registro, sesión y ajustes de conexión | Se puede registrar un usuario, iniciar sesión y la sesión se mantiene al reabrir |
| 4 | Catálogo real, filtros, detalle y favoritos | El catálogo muestra los anuncios de la API con sus fotos y filtra bien |
| 5 | Publicar, editar y borrar anuncios con fotos. Mis anuncios | Se publica un anuncio con 3 fotos y aparece en el catálogo |
| 6 | Ofertas: hacer, aceptar, rechazar y buzón | El flujo completo funciona entre dos usuarios de prueba |
| 7 | Biblioteca personal: base de datos, endpoints, Mi biblioteca, perfil público, valoraciones, descubrir bibliotecas, ofertas sobre la biblioteca y el interruptor para desactivarlas | Un usuario añade objetos a su biblioteca; otro la ve, la valora y le hace una oferta; al desactivar el interruptor, la siguiente oferta se rechaza |
| 8 | Gallego, diseño adaptable, sonido y pulido | Se cumplen todos los requisitos del apartado 7.4 |

La biblioteca va **después** de la compraventa a propósito: es lo que diferencia a Game Trader, pero lo obligatorio de la plantilla tiene que estar terminado antes.

---

## 9. Git

- `main` siempre funciona. Cada fase va en su propia rama (`feature/fase-1-base-datos`, `feature/fase-2-app-multiplatform`...) y se fusiona cuando está terminada.
- Commits pequeños, en español y en imperativo: "Añade...", "Corrige...", "Renombra...".
- Nunca se suben `build/`, `.gradle/`, `.idea/`, `local.properties`, `api/config/` ni `api/uploads/`.

---

## 10. Documentación

- **`README.md` en cada parte** (`database/`, `api/`, `app/`), con cómo ponerla en marcha.
- Al terminar cada fase, una entrada en el diario de desarrollo: qué se ha hecho, qué decisiones se han tomado y por qué, y qué problemas han salido y cómo se han resuelto. Sirve para la memoria y para preparar la defensa.
- Si algo de esta especificación no se puede hacer o conviene hacerlo de otra forma, se anota en el diario el motivo y la alternativa elegida.
