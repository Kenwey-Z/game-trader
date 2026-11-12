# Game Trader 1.0 · Qué tiene que estar listo

La **versión 1.0** es la que se entrega y se defiende: una app completa, estable y presentable, con su backend. Este documento define qué tiene que cumplir para poder llamarla 1.0, cómo se comprueba y cómo se publica.

Complementa a `docs/especificacion-proyecto.md`: la especificación explica **cómo** se construye cada parte, y este documento dice **cuándo está terminado**. Solo cubre el backend (`api/`) y la app (`app/`). La base de datos entra en la medida en que la usan.

---

## 1. Funcionalidades de la 1.0

Cada funcionalidad está terminada cuando cumple **todo** lo de su columna "Terminado cuando…", en Android y preparada para iOS.

### Cuenta y perfil

| Funcionalidad | Terminado cuando… |
| --- | --- |
| Registro | Valida nombre, email y contraseña (mínimo 6 caracteres) en la app y en la API. Un email repetido muestra "Ya existe una cuenta con ese email" |
| Inicio de sesión | Con credenciales correctas entra. Con credenciales incorrectas muestra el mismo mensaje tanto si falla el email como si falla la contraseña. Un usuario bloqueado ve que su cuenta está bloqueada |
| Sesión persistente | Al cerrar y reabrir la app, sigue dentro. Si el token caduca o el usuario es bloqueado, vuelve al login con un aviso, sin cerrarse de golpe |
| Cerrar sesión | Borra el token y los datos de sesión locales y vuelve al login |
| Editar perfil | Cambia nombre y ciudad, con validación |

### Catálogo y anuncios

| Funcionalidad | Terminado cuando… |
| --- | --- |
| Catálogo | Muestra los anuncios disponibles y reservados, de más reciente a más antiguo, con su foto principal. Tiene pull-to-refresh |
| Búsqueda y filtros | Texto, plataforma, tipo, conservación y rango de precio, combinables entre sí. Un botón limpia los filtros. Sin resultados, se muestra un estado vacío con un mensaje |
| Detalle | Fotos deslizables, todos los datos, el vendedor (que lleva a su perfil público) y su estado. Un anuncio reservado se marca como tal y no admite ofertas |
| Favoritos | Se marcan y desmarcan desde el detalle y la tarjeta, se guardan en local y se mantienen al reiniciar la app. Si un favorito ya no existe en la API, desaparece de la lista sin errores |
| Publicar | Formulario validado, con hasta 5 fotos de la galería o la cámara. El título sugiere productos existentes. Al publicar, el anuncio aparece en el catálogo con sus fotos |
| Editar | Los mismos campos que al publicar. Permite añadir y quitar fotos. Un anuncio vendido no se puede editar |
| Mis anuncios | Lista de todos mis anuncios con su estado. Desde aquí se cambia el estado (disponible, reservado, vendido o retirado) y se borra con confirmación |

### Ofertas

| Funcionalidad | Terminado cuando… |
| --- | --- |
| Hacer oferta | Diálogo con el importe validado. Se bloquea en anuncios propios, no disponibles o con una oferta mía pendiente, con un mensaje claro |
| Buzón | Pestañas "Recibidas" y "Enviadas", con el estado de cada oferta y su origen (anuncio o biblioteca) |
| Aceptar y rechazar | Solo en ofertas recibidas pendientes. Al aceptar en un anuncio: el anuncio pasa a reservado, el resto de ofertas pendientes se rechazan, suena el sonido y se muestra el email del comprador |
| Contacto | En una oferta aceptada, los dos usuarios ven el email del otro y pueden copiarlo o abrir su app de correo |

### Biblioteca personal

| Funcionalidad | Terminado cuando… |
| --- | --- |
| Mi biblioteca | Añadir, editar y quitar objetos, con una foto cada uno. "Poner a la venta" abre Vender con los datos ya rellenados |
| Perfil público | Nombre, ciudad, valoración media con estrellas, biblioteca, anuncios activos y valoraciones recibidas |
| Valoraciones | De 1 a 5 estrellas con comentario opcional. Una por usuario y biblioteca, que se puede cambiar. No se puede valorar la biblioteca propia |
| Descubrir bibliotecas | Pestaña en Inicio con las bibliotecas mejor valoradas y un buscador por juego o plataforma |
| Ofertas de biblioteca | Se pueden hacer sobre cualquier objeto si el dueño las acepta. Si no, el botón no aparece y se ve un aviso |
| Interruptor | En Ajustes. Al desactivarlo, la siguiente oferta sobre la biblioteca se rechaza. Las pendientes se pueden seguir respondiendo |

### Ajustes

| Funcionalidad | Terminado cuando… |
| --- | --- |
| Idioma | Castellano o gallego, con efecto inmediato. **Ningún texto queda sin traducir** |
| Tema | Claro, oscuro o el del sistema, y se mantiene al reiniciar |
| Conexión | URL, usuario y contraseña, con valores por defecto. "Probar conexión" llama a `GET /api/version` y dice si responde y con qué versión |

Además, se cumplen **todos** los requisitos de la plantilla del centro (especificación, apartado 7.4).

---

## 2. Fuera de la 1.0

Pagos, envíos, chat, valoraciones de vendedores por cada venta, notificaciones push, inicio de sesión con Google, publicación en Google Play o en la App Store, y despliegue en internet. Si sobra tiempo, se apuntan como "posibles ampliaciones" en la memoria, pero **no se implementan**.

---

## 3. Calidad mínima

### Backend

- **Validación** de todos los datos que entran, con mensajes en español por campo.
- **Formato de error único** en todas las respuestas, y ningún error 500 en los flujos normales. Un 500 en las pruebas manuales es un fallo que hay que corregir.
- **Seguridad:** contraseñas con BCrypt, JWT con clave fuera del repositorio, permisos comprobados en el servidor (nunca solo en la app) y usuarios bloqueados sin acceso al momento.
- **Sin secretos en Git:** se comprueba con `git grep -i "password\|secret\|clave"` antes de etiquetar la versión.
- **Logs** útiles al arrancar (puerto, carpeta de fotos y base de datos sin contraseña) y en los errores inesperados.
- **Rendimiento:** con los datos de prueba, el catálogo responde en menos de 1 segundo, y las fotos se sirven con caché.
- **Endpoint de versión:** `GET /api/version` (público) devuelve `{"nombre": "Game Trader API", "version": "1.0.0"}`.

### App

- **Cada pantalla tiene sus estados de cargando, contenido, vacío y error.** El de error tiene un botón "Reintentar". Sin conexión, la app no se cierra nunca: muestra un aviso.
- **Rotar la pantalla** no pierde lo que se estaba escribiendo ni la posición de la lista.
- **Diseño adaptable**, comprobado en un móvil, en una tablet y en horizontal.
- **Modo claro y oscuro** revisados pantalla por pantalla, incluido el menú flotante de cristal sobre fotos claras y oscuras.
- **Accesibilidad básica:** `contentDescription` en los iconos con acción, zonas táctiles de al menos 48 dp y textos que respetan el tamaño de letra del sistema sin romper el diseño.
- **Rendimiento:** listas fluidas con 50 anuncios, imágenes con caché y sin pantallas en blanco al navegar.
- **Versiones mínimas:** Android 7.0 (API 24) y la versión mínima de iOS que admita Compose Multiplatform.

---

## 4. Datos de demostración

Para la defensa, la app tiene que verse viva:

- `database/datos_prueba.sql` incluye **fotos** para la mayoría de anuncios y objetos de biblioteca. Las imágenes van en `database/fotos-demo/`, y un paso documentado las copia a la carpeta de fotos de la API (`FOTOS_DIR`).
- Usa **fotos propias** de juegos y consolas reales, nunca imágenes descargadas de internet con derechos de autor.
- Al menos 4 usuarios, unos 15 anuncios repartidos entre plataformas y estados, bibliotecas con varios objetos, valoraciones y ofertas en todos los estados.
- Un script o comando documentado deja la base de datos y las fotos **en el estado inicial de la demo** en un solo paso.

---

## 5. Pruebas

### Automáticas

`./gradlew build` en `api/` y `./gradlew build` en `app/` pasan sin errores. Como mínimo:

- **API:** JWT, reglas de las ofertas (de anuncio y de biblioteca, incluido el interruptor), valoraciones y permisos de anuncios, fotos y biblioteca.
- **App:** ViewModels de catálogo, publicar, ofertas y biblioteca, y validaciones de formularios.

### Manuales (guion de la demo)

Se hacen en el emulador con dos usuarios de prueba, y en ese orden sirven como **guion para la defensa**:

| # | Prueba | Resultado esperado |
| --- | --- | --- |
| 1 | Registrar un usuario nuevo | Entra en la app con la sesión iniciada |
| 2 | Cerrar la app y volver a abrirla | Sigue dentro |
| 3 | Buscar "Mario" y filtrar por Super Nintendo | Solo salen los anuncios que coinciden |
| 4 | Abrir un anuncio y marcarlo como favorito | Aparece en Favoritos, también tras reiniciar |
| 5 | Publicar un anuncio con 3 fotos | Aparece en el catálogo con sus fotos |
| 6 | Intentar publicar con precio 0 | Error en el campo de precio, sin enviar nada |
| 7 | Con otro usuario, hacer una oferta en ese anuncio | Aparece en Enviadas como pendiente |
| 8 | Con el vendedor, aceptarla en el Buzón | Suena el sonido, el anuncio pasa a reservado y se ve el email del comprador |
| 9 | Añadir un objeto a la biblioteca y verla desde otro usuario | Sale en su perfil público |
| 10 | Valorar esa biblioteca con 4 estrellas | La media del perfil se actualiza |
| 11 | Desactivar las ofertas de biblioteca e intentar ofertar | El botón desaparece y la API rechaza la oferta |
| 12 | Cambiar a gallego y a modo oscuro | Toda la app cambia, sin textos sin traducir |
| 13 | Apagar la API y tirar del catálogo | Mensaje de error con "Reintentar", sin cierres |
| 14 | Girar la pantalla en el formulario de Vender | No se pierde lo escrito |
| 15 | Abrir la app en una tablet o en horizontal | El catálogo se ve en cuadrícula |

---

## 6. Preparar el backend para el servidor

El despliegue en el portátil se hará más adelante, pero la 1.0 tiene que dejarlo **a un paso**:

- `./gradlew bootJar` genera `api/build/libs/gametrader-api-1.0.0.jar`, que arranca con `java -jar`.
- Toda la configuración se puede dar por variables de entorno o con un `config/application.yml` al lado del `.jar`: `DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` y `FOTOS_DIR`.
- La API escucha en todas las interfaces de red, no solo en `localhost`, para que el móvil la encuentre en la red local.
- `api/README.md` tiene una sección "Ejecutar en el servidor" con estos pasos.

---

## 7. Versión y publicación

1. **Número de versión 1.0.0 en todas partes:**
   - Android: `versionName = "1.0.0"`, `versionCode = 1`.
   - iOS: `CFBundleShortVersionString = 1.0.0`.
   - API: `version = "1.0.0"` en `build.gradle.kts`, que también devuelve `GET /api/version`.
2. **`CHANGELOG.md`** en la raíz, con la lista de funcionalidades de la 1.0.
3. **Git:** todas las ramas de fase fusionadas en `main`, y `main` compila y pasa las pruebas. Después, etiqueta `v1.0.0` y una *release* en GitHub con las notas del changelog y el APK adjunto.
4. **Android:** compilación *release* firmada con un keystore propio. **El keystore y sus contraseñas nunca van al repositorio** (van en `keystore.properties`, ignorado por Git). Para la 1.0 se genera un **APK** para instalarlo directamente en el móvil, no un AAB para Google Play. Activa la ofuscación (R8) solo si la compilación *release* se ha probado entera con ella. Si no, déjala desactivada.
5. **iOS:** en el Mac, abrir `app/iosApp` en Xcode, compilar en *Release* e instalar en el iPhone con un Apple ID gratuito. La app caduca a los 7 días y se reinstala desde Xcode. Los pasos van en `app/README.md`.
6. **API:** el `.jar` de la versión 1.0.0, generado desde la etiqueta `v1.0.0`.

---

## 8. Documentación de la 1.0

- **`README.md` en la raíz:** qué es Game Trader, estructura del repositorio y cómo arrancar todo desde cero en pocos pasos (base de datos, API y app).
- **`README.md` en `database/`, `api/` y `app/`**, actualizados.
- **`docs/diario-desarrollo.md`** con todas las fases.
- **`docs/capturas/`:** todas las pantallas principales en modo claro y oscuro, en castellano y en gallego, y en móvil y tablet. Servirán para la memoria y para demostrar el diseño adaptable.
- **`CHANGELOG.md`**.

---

## 9. Lista final antes de etiquetar la 1.0

- [ ] Todas las funcionalidades del apartado 1 cumplen su "Terminado cuando…"
- [ ] Todos los requisitos de la plantilla (especificación, apartado 7.4) se cumplen
- [ ] `./gradlew build` pasa en `api/` y en `app/`
- [ ] Las 15 pruebas manuales del apartado 5 pasan en el emulador de Android
- [ ] La app compila y arranca en iOS (simulador o iPhone)
- [ ] Ningún texto sin traducir al gallego
- [ ] Ninguna contraseña, clave ni keystore en el repositorio
- [ ] Datos de demostración con fotos, que se restauran en un paso
- [ ] El `.jar` de la API arranca solo con variables de entorno
- [ ] Versión 1.0.0 en la app, en iOS y en la API, y `GET /api/version` la devuelve
- [ ] READMEs, `CHANGELOG.md`, diario y capturas al día
- [ ] Ramas fusionadas en `main`, etiqueta `v1.0.0` y *release* en GitHub con el APK
