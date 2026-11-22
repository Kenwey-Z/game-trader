# Game Trader · Directrices de diseño y evolución después de la 1.0

Este documento recoge **cómo tiene que verse y comportarse la app** (sistema de diseño) y **qué se añade después de la versión 1.0**: servidor portátil, nuevo Inicio, ubicación y recomendaciones, y las funcionalidades que diferencian a Game Trader de las apps de compraventa generalistas (ficha retro, precio orientativo, lista de deseos, intercambios...).

**La idea que guía todas las mejoras:** las apps generalistas no sirven bien para lo retro porque no distinguen región, autenticidad ni precio justo, y no conectan lo que uno busca con lo que otros tienen. Game Trader sí. Cada funcionalidad nueva tiene que reforzar esa idea; no se compite en lo que los grandes ya hacen bien (envíos y pagos).

Se lee junto a `docs/especificacion-proyecto.md`, `docs/version-1.0.md` y `docs/diario-desarrollo.md`. Si algo de aquí choca con lo que ya está construido y funciona, **no se rompe para cumplirlo**: se anota el conflicto en el diario y cómo se encaja.

---

## 0. Reglas de trabajo

- **Lo de este documento se empieza después de cerrar la 1.0** (apartado 9 de `docs/version-1.0.md`), para tener siempre una versión entregable.
- Una fase cada vez, en su propia rama. **Antes de escribir código, se planifica la fase**: qué tablas, endpoints y pantallas cambian, y en qué orden.
- Nivel profesional, pero defendible por un alumno de DAM: arquitectura sencilla, nombres en español y comentarios breves que expliquen para qué sirve cada cosa.
- Ningún texto visible escrito en el código (todo en los recursos, en castellano y gallego). Ninguna contraseña ni clave en el repositorio.
- Al terminar cada fase: compila, pasa las pruebas, commits pequeños en español, push de la rama y su entrada en `docs/diario-desarrollo.md`. Solo se fusiona con `main` cuando todo funciona.

---

## 1. Principios de diseño

1. **La foto manda.** En un mercado de segunda mano se compra con los ojos: la imagen es siempre el elemento más grande de una tarjeta, y el precio el segundo más visible.
2. **Sobrio y minimalista.** Blanco, negro y grises. El color no decora: solo se usa para comunicar (errores, estados).
3. **El contenido primero.** Poca interfaz alrededor de los anuncios: nada de barras pesadas, bordes gruesos ni fondos de colores.
4. **Coherencia.** Un mismo tipo de elemento se ve y se comporta igual en toda la app. Antes de crear un componente nuevo, se reutiliza uno existente.
5. **Accesible por defecto.** Contraste suficiente, zonas táctiles grandes y textos que crecen con el tamaño de letra del sistema.
6. **Nunca una pantalla muda.** Siempre hay algo que ver: un esqueleto mientras carga, un mensaje cuando no hay nada o un error con salida.

---

## 2. Sistema visual

Los valores concretos (colores, tipografía, espaciado) **se definen una sola vez** en `ui/tema` y el resto de la app los usa por su rol (`MaterialTheme.colorScheme.primary`, etc.), nunca con valores escritos a mano. Si ya existen, se mantienen.

### 2.1 Color

| Rol | Modo claro | Modo oscuro | Uso |
| --- | --- | --- | --- |
| Fondo | `#FAFAFA` | `#0F0F0F` | Fondo de las pantallas |
| Superficie | `#F0F0F0` | `#1A1A1A` | Tarjetas, campos de texto, chips sin seleccionar |
| Superficie elevada | `#E4E4E4` | `#2A2A2A` | Chips seleccionados, píldora del menú, separadores marcados |
| Texto principal | `#111111` | `#FFFFFF` | Títulos, precios, texto principal |
| Texto secundario | `#6B6B6B` | `#A0A0A0` | Plataforma, ciudad, distancia, fechas, ayudas |
| Acción principal | Negro sobre blanco | Blanco sobre negro | Botón principal ("Publicar", "Hacer oferta") |
| Error | Rojo apagado | Rojo apagado claro | Solo errores y acciones destructivas |

- **Ningún otro color de acento.** Los estados (reservado, vendido, aceptada...) se distinguen con texto e iconos, no solo con color.
- Contraste mínimo **4,5:1** en texto normal y **3:1** en texto grande e iconos, en los dos modos.

### 2.2 Tipografía

- **Nunito**, una letra redondeada y cercana con licencia libre (SIL OFL), incluida en la app en cinco pesos, con la escala de Material 3. Titulares en negrita o extranegrita, y textos en normal.
- **Precio**: el texto más destacado de la tarjeta (seminegrita, `titleMedium` o mayor).
- **Título del anuncio**: `bodyMedium` o `bodyLarge`, máximo 2 líneas con puntos suspensivos.
- **Datos secundarios** (plataforma, distancia, fecha): `bodySmall` o `labelMedium`, en texto secundario.
- **Títulos de pantalla y de sección**: `titleLarge` y `titleMedium`.
- Formatos según el idioma: precio "45,00 €", distancia "a 3 km", fechas relativas ("hace 2 días").

### 2.3 Espaciado, formas y elevación

- Espaciado en múltiplos de **4 dp**. Margen lateral de las pantallas: **16 dp**. Separación entre tarjetas: **8 a 12 dp**.
- Esquinas **muy redondeadas**, para un aspecto amable: tarjetas **22 dp**, fotos dentro de la tarjeta **18 dp**, campos y menús **22 dp**; botones, chips, buscador y menú flotante en **cápsula** (redondeo completo).
- **El efecto cristal** (translucidez con desenfoque) **solo en el menú flotante.** El resto de superficies son planas, sin fondos en degradado ni bordes de luz, y se separan del fondo con una sombra suave.
- **Sombra suave (3 dp)** en todas las tarjetas y en el buscador, que son blancas (gris oscuro en modo oscuro) sobre un fondo algo más gris. Así se separan del fondo sin bordes. Los elementos que flotan (menú, botón flotante y diálogos) llevan una sombra algo mayor.

### 2.4 Iconos e imágenes

- Iconos de Material en **contorno**, y **rellenos** solo para el estado activo (sección seleccionada, favorito marcado).
- Fotos en tarjetas: **cuadradas (1:1)**, recortadas al centro. En el detalle, carrusel a ancho completo.
- Mientras carga una foto, un fondo de superficie; al cargar, aparece con un fundido corto. Sin foto: marcador neutro con un icono.

### 2.5 Movimiento

- Animaciones cortas, de **150 a 300 ms**. Muelles (`spring`) para lo que se desliza o cambia de tamaño (menú, píldora, buscador).
- Las animaciones acompañan, nunca hacen esperar. Si el sistema tiene activado "quitar animaciones", se respeta en lo posible.

---

## 3. Componentes

| Componente | Cómo es |
| --- | --- |
| **Menú flotante** | El que ya existe (apartado 7.5 de la especificación): cápsula de cristal con desenfoque, 5 secciones, píldora deslizante. No se cambia |
| **Buscador** | Cápsula rellena (blanca en modo claro y gris oscuro en el oscuro) con la misma sombra suave que las tarjetas, con icono de lupa y texto de ayuda ("Buscar juegos, consolas..."). Al tocarlo se abre la pantalla de búsqueda con el historial reciente |
| **Chips** | Cápsulas en fila horizontal deslizable. Sin seleccionar: superficie. Seleccionado: superficie elevada y texto en seminegrita |
| **Tarjeta compacta** (cuadrículas y carruseles) | Foto cuadrada arriba con el corazón de favorito en la esquina (sobre un círculo translúcido para que se vea sobre cualquier foto). Debajo: precio, título (2 líneas), distancia o ciudad. Etiqueta "Reservado" sobre la foto si lo está. Si viene de una recomendación, una línea pequeña con el motivo |
| **Tarjeta de objeto de biblioteca** | Igual que la compacta, sin precio; con la conservación y "caja y manual". Desde la versión 1.5, portada vertical 3:4 (apartado 11) |
| **Botones** | Principal: relleno (negro en claro, blanco en oscuro). Secundario: contorno. Destructivo: texto en rojo apagado y siempre con confirmación |
| **Estados** | **Cargando**: esqueletos con la forma del contenido (no un círculo girando en medio de la pantalla). **Vacío**: icono, frase que explica por qué está vacío y una acción ("Publicar mi primer anuncio"). **Error**: qué ha pasado, en lenguaje normal, y "Reintentar" |
| **Avisos** | Confirmaciones breves ("Anuncio publicado") en un aviso inferior que no tape el menú flotante, con "Deshacer" cuando tenga sentido |
| **Diálogos** | Solo para decisiones (borrar, hacer oferta). Título claro, una frase y dos botones |

---

## 4. Textos y tono

- **Tuteo**, cercano y claro: "Publica tu primer anuncio", no "El usuario puede publicar".
- **Frases cortas.** Un mensaje de error dice **qué ha pasado y qué hacer**: "No hay conexión con el servidor. Revisa la dirección en Ajustes" y no "Error 503".
- Mismos términos en toda la app: anuncio, oferta, biblioteca, objeto, conservación, buzón.
- Todo existe en castellano y en gallego, con la misma longitud aproximada para que el diseño aguante en los dos.

---

## 5. Accesibilidad y diseño adaptable

- Zonas táctiles de al menos **48 × 48 dp**. `contentDescription` en todo icono que haga algo.
- Con el tamaño de letra del sistema al **200 %**, nada se corta ni se solapa (los textos bajan de línea).
- La información nunca depende solo del color.
- Tamaños de ventana (`WindowSizeClass`):

| Ancho | Columnas de la cuadrícula | Otros cambios |
| --- | --- | --- |
| Compacto (móvil vertical) | 2 | — |
| Medio (móvil horizontal, tablet pequeña) | 3 | Menú flotante centrado, máximo 420 dp |
| Expandido (tablet) | 4 | Detalle de anuncio a dos columnas (fotos a un lado, datos al otro) |

---

## 6. Fase 9 · Servidor portátil con Docker

**Rama:** `feature/fase-9-servidor-docker`. **Objetivo:** que el servidor (MySQL + API) se monte en cualquier ordenador con Docker en pocos minutos. Un portátil hará de servidor de momento, pero no debe depender de ninguna máquina concreta.

- `docker-compose.yml` en la raíz con dos servicios:
  - `mysql` (MySQL 8), que la primera vez ejecuta `database/schema.sql` y `database/datos_prueba.sql`;
  - `api`, construida con un `Dockerfile` de varias etapas en `api/` (compila con Gradle y ejecuta el `.jar` con un JRE).
- **Volúmenes** para los datos de MySQL y para las fotos subidas, para que no se pierdan al reiniciar. Las fotos de `database/fotos-demo` se copian a la carpeta de fotos la primera vez.
- Contraseñas y clave JWT en un **`.env` ignorado por Git**, con un `.env.example` de plantilla. La API sigue funcionando también sin Docker, para desarrollar.
- Carpeta `servidor/` con **scripts `.bat`**: iniciar, parar, ver logs, restablecer los datos de demo, y **hacer y restaurar una copia de seguridad** (base de datos y fotos en un `.zip`) para mover los datos entre ordenadores.
- Al arrancar, la API escribe en el log **las direcciones de red local** en las que se la encuentra (por ejemplo `http://192.168.1.34:8080`), para ponerlas en los Ajustes de la app.
- `servidor/README.md`: cómo montar el servidor en un Windows nuevo (Docker Desktop con WSL 2, `.env`, abrir el puerto 8080 en el firewall, arrancar y conectar el móvil por la red local), y qué hacer si el móvil no lo encuentra (por ejemplo, una wifi que aísla los dispositivos: usar los datos compartidos del móvil).
- En el diario, una explicación sencilla de qué es un contenedor, un volumen y Docker Compose, para la defensa.

**Terminado cuando:** en un ordenador con Docker, tras clonar el repositorio y crear el `.env`, `servidor\iniciar.bat` deja la API respondiendo en `GET /api/version` y la app del emulador se conecta a ella; y una copia de seguridad hecha en un ordenador se restaura en otro.

---

## 7. Fase 10 · Nuevo Inicio, ubicación y recomendaciones

**Rama:** `feature/fase-10-inicio-recomendaciones`.

### 7.1 Pantalla de Inicio

Estructura inspirada en las apps de compraventa de segunda mano (tipo Wallapop), pero **con el diseño propio de Game Trader**: no se copian logos, colores, nombres ni pantallas de ninguna marca.

De arriba abajo:

1. **Buscador fijo**, la cápsula rellena del apartado 3. Se queda arriba al hacer scroll.
2. **Chips de plataformas** deslizables en horizontal, con "Todas" la primera, y un botón de filtros al final.
3. **Línea de ubicación**: "Cerca de A Coruña · 25 km". Al tocarla se elige el radio (5, 10, 25, 50 km o sin límite). Si no hay ubicación: "Activa la ubicación para ver lo que tienes cerca".
4. **"Recomendado para ti"**: carrusel horizontal de tarjetas compactas, cada una con su motivo.
5. **"Cerca de ti"**: carrusel horizontal ordenado por distancia.
6. **"Novedades"**: cuadrícula (2, 3 o 4 columnas según el ancho) con **scroll infinito**.

Además: pull-to-refresh, esqueletos mientras carga, y la pestaña **"Bibliotecas"** que ya existe se mantiene accesible desde Inicio.

La **pantalla de búsqueda** (al tocar el buscador) muestra el historial reciente, con opción de borrar cada búsqueda o todas, y los resultados con los mismos filtros que el catálogo.

### 7.2 Paginación

El catálogo de la API pasa a devolver resultados **por páginas** (`pagina`, `tamano`, con un máximo de 50), con el total y si hay más páginas. La app carga la siguiente página al acercarse al final de la lista.

### 7.3 Ubicación

- Columnas `latitud` y `longitud` en `anuncio` (y en `elemento_biblioteca` si hace falta para "cerca de ti"), **redondeadas a 2 decimales (~1 km)** por privacidad. Se guardan desde el móvil al publicar.
- Permiso de ubicación con `expect`/`actual` (Android e iOS), pedido **en el momento en que se necesita** y con una explicación previa. Si se deniega, todo funciona usando la ciudad del usuario, sin distancias.
- El catálogo de la API acepta `lat`, `lon` y `radioKm`, calcula la distancia con la **fórmula de Haversine** y devuelve `distanciaKm` redondeada. **Nunca devuelve coordenadas de otros usuarios.**
- `datos_prueba.sql` con coordenadas de ciudades gallegas (A Coruña, Santiago, Vigo, Ferrol, Lugo, Ourense...).

### 7.4 Recomendaciones

- Tabla `busqueda` (`id`, `usuario_id`, `texto`, `plataforma_id`, `tipo`, `fecha`). La app guarda las búsquedas del usuario conectado; se conservan las **últimas 50** por usuario.
- `GET /api/anuncios/recomendados?lat=&lon=` con un **sistema de puntuación sencillo y documentado**, nunca *machine learning*. Por ejemplo:

| Criterio | Puntos |
| --- | --- |
| La plataforma coincide con una búsqueda reciente | +3 |
| Cada palabra de una búsqueda reciente que aparece en el título | +2 |
| La plataforma coincide con anuncios a los que ha hecho ofertas | +2 |
| A menos de 5 km / 20 km / 50 km | +3 / +2 / +1 |
| Publicado hace menos de 7 días | +1 |

- Se excluyen los anuncios propios y los no disponibles. Empates: el más reciente primero. **Sin historial**, se recomienda lo más cercano y reciente.
- Cada recomendación trae su **motivo** ("Porque buscaste Zelda", "Cerca de ti", "Novedad") y la tarjeta lo muestra.
- En Ajustes: **"Borrar historial de búsquedas"**, que borra también el historial en la API.
- Pruebas unitarias del sistema de puntuación (cada criterio por separado y casos sin historial).

**Terminado cuando:** con los datos de prueba, un usuario que busca "Zelda" ve juegos de Zelda y de Nintendo 64 primero en "Recomendado para ti", con su motivo; cambiar el radio cambia "Cerca de ti"; la cuadrícula de Novedades carga más al bajar; y con la ubicación denegada todo sigue funcionando. Se añaden estas pruebas al guion de `docs/version-1.0.md`.

---

## 8. Fase 11 · Ficha retro, precio orientativo y bajadas de precio (versión 1.4)

**Rama:** `feature/fase-11-ficha-retro-precios`. Son las tres mejoras más baratas y las que mejor explican por qué Game Trader es distinta.

### 8.1 Ficha retro completa

En `anuncio` y en `elemento_biblioteca`, tres datos nuevos que en el mercado retro importan tanto como el precio:

| Columna | Tipo | Valores |
| --- | --- | --- |
| `region` | `ENUM` | `PAL_ESPANA`, `PAL_EUROPA`, `NTSC_U` (América), `NTSC_J` (Japón), `OTRA` |
| `probado` | `BOOLEAN` | Se ha comprobado que funciona |
| `es_reproduccion` | `BOOLEAN` | Copia no oficial (*repro*). Por defecto `FALSE` |

- **Formulario:** los tres campos al publicar y al editar. Si se marca "Reproducción", un aviso explica que se mostrará claramente a los compradores.
- **Tarjetas y detalle:** etiquetas pequeñas ("PAL ES", "Probado"). Una reproducción lleva la etiqueta **"Reproducción" siempre visible**, sobre la foto, para que nadie se lleve un engaño.
- **Filtros del catálogo:** región, "solo probados" y "ocultar reproducciones".
- **Fotos guiadas:** al publicar, una lista de comprobación con las fotos recomendadas según el tipo. Se marcan solas a medida que se añaden fotos. Son sugerencias: no bloquean la publicación y el máximo sigue siendo 5.
  - Juego: portada, contraportada, cartucho o disco y etiqueta.
  - Consola: frontal, trasera, pegatina con el número de serie y accesorios incluidos.
  - Accesorio: frontal y conectores.
- `datos_prueba.sql` con regiones variadas, algunos probados y una reproducción.

### 8.2 Precio orientativo

- **Cálculo:** la **mediana** (no la media, para que un precio disparatado no la distorsione) de los anuncios **vendidos** del mismo producto en los últimos 12 meses. Si hay al menos 3 ventas con la misma conservación, solo esas; si no, todas las del producto. **Con menos de 3 ventas no se muestra** ("Aún no hay datos suficientes"). MySQL no tiene función de mediana: se calcula en Kotlin y se explica en el diario.
- `GET /api/productos/{id}/precio-orientativo?conservacion=` → `{ mediana, minimo, maximo, numeroVentas }`.
- **Detalle del anuncio:** "Precio habitual en Game Trader: 42 € (8 ventas)". Si el anuncio está al **90 % de la mediana o por debajo**, etiqueta **"Buen precio"** en la tarjeta y en el detalle.
- **Al publicar:** en cuanto se elige el producto, se muestra el precio habitual como orientación.
- `datos_prueba.sql` con un historial de ventas (unos 20 anuncios vendidos en distintas fechas) para que se vea en la demo.

### 8.3 Bajadas de precio

- Tabla `historial_precio` (`id`, `anuncio_id`, `precio_anterior`, `precio_nuevo`, `fecha`). Se escribe sola cada vez que el vendedor cambia el precio.
- Si el precio ha bajado en los últimos 14 días, el anuncio incluye `precioAnterior` y la tarjeta muestra **"Ha bajado 5 €"** con el precio anterior tachado.
- En Favoritos, los que han bajado de precio salen primero, y en Inicio aparece una fila **"Han bajado de precio"** con los favoritos rebajados (solo si hay alguno).

**Terminado cuando:** se puede filtrar el catálogo por región, una reproducción se distingue a simple vista, el detalle de un juego con ventas muestra su precio habitual y la etiqueta "Buen precio" cuando corresponde, y al bajar el precio de un anuncio guardado en favoritos se ve la rebaja. Se añaden estas pruebas al guion de `docs/version-1.0.md`.

---

## 9. Fase 12 · Lista de deseos e intercambios (versión 1.5)

> **Nota:** la lista de deseos básica (sin coincidencias aproximadas, precio máximo ni región) se adelantó a la versión 1.1. Ver el apartado 14.

**Rama:** `feature/fase-12-deseos-intercambios`. Convierte la biblioteca en algo útil: conectar lo que uno busca con lo que otros tienen, aunque no lo vendan.

### 9.1 Lista de deseos con coincidencias

- Tabla `deseo` (`id`, `usuario_id`, `texto`, `plataforma_id`, `precio_maximo` opcional, `region` opcional, `fecha`).
- Endpoints: `GET`, `POST` y `DELETE` en `/api/usuarios/me/deseos`, y `GET /api/usuarios/me/deseos/coincidencias`. Este último devuelve, para cada deseo:
  - los **anuncios disponibles** que coinciden (título que contiene el texto, misma plataforma, precio y región dentro de lo pedido);
  - los **objetos de biblioteca** que coinciden, solo de usuarios que aceptan ofertas sobre su biblioteca.
- **En la app:**
  - Pantalla "Lista de deseos", desde el Perfil.
  - Cuando una búsqueda no da resultados, un botón **"Avísame cuando aparezca"** que la convierte en deseo.
  - Pantalla de coincidencias con dos bloques, "En venta" y "En bibliotecas" ("Laura tiene *Ocarina of Time* en su biblioteca"), con acceso directo a ver el anuncio o a hacer una oferta.
  - **Aviso dentro de la app**: un contador en el Perfil con las coincidencias nuevas desde la última visita (la fecha de la última visita se guarda en local). Las notificaciones push quedan fuera.

### 9.2 Intercambios

- En `anuncio`, columna `acepta_intercambios` (`BOOLEAN`, por defecto `FALSE`), que el vendedor marca al publicar. La tarjeta muestra la etiqueta **"Acepta cambios"**, y hay un filtro para ver solo esos.
- En `oferta`, columna `elemento_ofrecido_id`: un objeto **de la biblioteca de quien hace la oferta** que ofrece a cambio. El `CHECK` del importe pasa a "importe mayor que 0 **o** hay un objeto ofrecido" (se puede ofrecer solo el objeto, o objeto más dinero).
- La API rechaza un intercambio si el anuncio no acepta cambios o si el objeto no es de quien hace la oferta.
- **Diálogo de oferta:** si el anuncio acepta cambios, permite elegir un objeto de mi biblioteca, además del importe. En el Buzón se ve como "*Super Mario 64* + 10 €".
- **Al aceptar:** funciona igual que una oferta normal (anuncio reservado y aviso en el chat). El intercambio físico se acuerda por el chat, y la app sugiere a cada uno actualizar su biblioteca con un botón "Quitar de mi biblioteca".

**Terminado cuando:** un usuario añade un deseo, otro publica un anuncio que coincide y el primero lo ve en sus coincidencias con el contador; también aparecen los objetos de biblioteca que coinciden; y se puede ofrecer un objeto de la biblioteca a cambio de un anuncio que acepta cambios, aceptarlo y verlo bien en el Buzón de los dos.

---

## 10. Fase 13 · Extras pequeños (solo si sobra tiempo)

Por orden de prioridad, y cada uno solo si los anteriores están terminados y probados:

1. **Vistos recientemente**: los últimos 20 anuncios abiertos, guardados en local con Room, en una fila en Inicio.
2. **Compartir anuncio**: botón en el detalle que abre el menú de compartir del sistema (`expect`/`actual`).
3. **Visitas**: contador de visitas de cada anuncio, visible solo para su vendedor en "Mis anuncios".
4. **Reportar anuncio**: el usuario indica un motivo y queda pendiente para que el administrador lo revise desde la app de gestión.

---

## 11. Fase 14 · Perfil de coleccionista (versión 1.6)

> **Nota:** las reseñas con medias estrellas y los 4 juegos favoritos se adelantaron a la versión 1.1, más sencillos que aquí: los favoritos son una marca en la biblioteca (`elemento_biblioteca.destacado`) en lugar de la tabla `juego_favorito`. De esta fase queda la foto y la biografía del perfil. Ver el apartado 14.

**Rama:** `feature/perfil-coleccionista` (ya existe y está en pausa). **Objetivo:** que el perfil cuente qué tipo de jugador y coleccionista es cada uno, no solo lo que vende. Lo empecé durante la fase 8 y lo aparqué para no retrasar la 1.0.

**Ya hecho en la rama:**

- **Base de datos:** `usuario.foto` y `usuario.biografia` (máximo 300 caracteres); tabla `juego_favorito` (hasta 4 por usuario, en las posiciones 1 a 4, sin repetir); tabla `resena` (`puntuacion` de 1 a 10 en medias estrellas, `texto` de hasta 2000 caracteres, una por usuario y juego).
- **API:** subir y ver la foto de perfil, ver y guardar los favoritos (se sustituye la lista entera), y ver, crear o cambiar y borrar reseñas (solo su autor). Con pruebas en `PerfilServiceTest`.
- **App:** modelos, `PerfilRepository`, el selector de medias estrellas y las tarjetas compacta y de portada. Todavía sin pantallas.

**Lo que falta:**

- **Editar perfil:** foto (de la galería o la cámara, como en Vender) y biografía, con validación.
- **Perfil y perfil público:** foto, biografía, los **4 juegos favoritos** en portadas y el **diario de reseñas** (juego, estrellas, texto y fecha), al estilo de las apps de reseñas de cine.
- **Reseñar un juego:** título, tipo, plataforma, estrellas y texto. Se crea, se edita y se borra con confirmación.
- **Biblioteca en portadas:** "Mi biblioteca" y la biblioteca del perfil público en una cuadrícula de **portadas verticales 3:4**, como en las tiendas de juegos de PC. Al tocar una se abre la **ficha del objeto**: foto grande, datos, nota del dueño y fecha en que se añadió. El dueño puede editarlo, ponerlo a la venta o quitarlo; los demás, hacer una oferta si el dueño las acepta.
- Pruebas de los nuevos ViewModels y del formulario de reseña, y estas pruebas añadidas al guion de `docs/version-1.0.md`.

**Conflictos con este documento y cómo se resuelven:**

- La rama tiene un **fondo en degradado y bordes de luz** en toda la app, que van contra el apartado 2.3. Al retomarla se quitan `FondoCristal` y `bordeCristal`, y el cristal se queda solo en el menú flotante.
- La rama cambia también el **Inicio** (categorías con icono y tarjetas compactas). Eso es de la fase 10: al retomarla se deja el Inicio que haya entonces en `main`.
- La **portada vertical** sustituye a la tarjeta cuadrada solo en la biblioteca. En el catálogo las fotos siguen siendo cuadradas.

**Terminado cuando:** un usuario pone su foto, su biografía y sus 4 juegos favoritos y reseña un juego con 3,5 estrellas, y otro usuario lo ve todo en su perfil público; y al tocar una portada de la biblioteca se abre su ficha.

---

## 12. Hoja de ruta para la versión 2.0 (solo ideas)

Ideas con mucho potencial, pero grandes. **Solo se documentan**: antes de empezar cualquiera, hay que estimar su coste y decidir si compensa.

- **Completitud de colección y logros:** "Tienes 12 de los 700 juegos de NES", con logros de coleccionista. Necesita un catálogo completo de juegos, importado desde una API externa por la app de gestión, como planteaba el anteproyecto. Antes hay que revisar las condiciones de uso de esa API.
- **Reputación del vendedor:** ventas completadas, antigüedad y tiempo de respuesta, y valoraciones del comprador tras cada venta. Hasta ahora las valoraciones de vendedores estaban fuera del alcance: habría que reabrir esa decisión.
- **Seguir a usuarios:** seguir bibliotecas y ver en Inicio las novedades de la gente que sigues.
- **Compartir la biblioteca como imagen** para redes sociales (Instagram, TikTok). Generar imágenes en Compose Multiplatform tiene su complejidad.

**Fuera del alcance, también en el futuro:** envíos y pago protegido. Es lo que mejor resuelven las apps grandes y lo más caro de construir y mantener. El chat entre usuarios estaba en esta lista, pero se decidió incluirlo en la versión 1.1, junto con el sistema de amigos (ver el diario de desarrollo).

---

## 13. Orden

| Paso | Qué | Versión |
| --- | --- | --- |
| 1 | Cerrar la 1.0 (apartado 9 de `docs/version-1.0.md`), fusionarla con `main` y etiquetar `v1.0.0` (hecho) | 1.0.0 |
| 2 | Versión 1.1: catálogo completo de plataformas con sus modelos, filtros desplegables, estilo redondeado con la letra Nunito, amigos, chat, reseñas con feed, lista de deseos y juegos favoritos (hecho) | 1.1.0 |
| 3 | App de gestión de escritorio (Java Swing, JDBC y JasperReports), que pedía el anteproyecto, y scripts y guía para mover el servidor a otro ordenador (hecho) | 1.2.0 |
| 3b | Versión 1.3: lo que pidió el uso real con amigos (confirmar y cambiar el email, @usuario, contraofertas, notificaciones, reservas canceladas, reportes y panel del servidor). Se adelanta a las fases 10 a 14, que pasan una versión hacia delante (hecho) | 1.3.0 |
| 4 | Revisar que toda la app cumple los apartados 1 a 5 de este documento y corregir lo que no (rama `feature/ajustes-diseno`) | — |
| 5 | Fase 9: servidor portátil con Docker (mientras tanto, los scripts de la 1.2 ya permiten moverlo) | — |
| 6 | Fase 10: nuevo Inicio, ubicación y recomendaciones | 1.4.0 |
| 7 | Fase 11: ficha retro, precio orientativo y bajadas de precio | 1.5.0 |
| 8 | Fase 12: coincidencias de la lista de deseos e intercambios (la lista básica ya está en la 1.1) | 1.6.0 |
| 9 | Fase 14: foto y biografía del perfil (las reseñas y los favoritos ya están en la 1.1) | 1.7.0 |
| 10 | Fase 13: extras pequeños, solo si sobra tiempo | — |
| 11 | Hoja de ruta 2.0: solo si se pide expresamente | 2.0.0 |

Al cerrar cada versión: se actualiza el número en la app, en iOS y en la API, se añade al `CHANGELOG.md`, se fusiona con `main` y se etiqueta (`v1.1.0`, `v1.2.0`...). **Cada versión tiene que quedar estable y entregable por sí sola**: si el tiempo se acaba a mitad de camino, se entrega la última versión cerrada.

---

## 14. Cambios en la versión 1.1 respecto a lo planificado

Al cerrar la 1.0 y usar la app con los datos de demostración, vi que algunas cosas de este documento no encajaban con lo que necesita un coleccionista. Estos son los cambios que hice en la versión 1.1, qué decía el plan y por qué lo cambié. Las reseñas, la lista de deseos y los favoritos los añadí al final de la versión, adelantándolos de las fases 12 y 14. Los detalles técnicos están en la entrada de la versión 1.1 del diario.

| Tema | Lo planificado | Lo que se hizo | Por qué |
| --- | --- | --- | --- |
| **Tipografía** | La fuente del sistema, con los titulares en serif | **Nunito**, incluida en la app en cinco pesos | La serif daba un aire serio y frío para una app de ocio, y la fuente del sistema cambia de un móvil a otro. Nunito es redondeada y amigable, se lee bien y se ve igual en Android e iOS. Tiene licencia libre (SIL OFL) |
| **Tarjetas y sombras** | Tarjetas planas sin sombra, de una columna en el móvil, con esquinas de 12 dp | Tarjetas compactas (dos por fila en el móvil), esquinas de 22 dp y sombra suave de 3 dp | Con una tarjeta por fila se veían muy pocos anuncios a la vez; con dos, de un vistazo se ven el doble. Sin sombra, las tarjetas blancas sobre fondo casi blanco no se distinguían; la sombra suave las separa sin añadir bordes ni colores |
| **Buscador** | Cápsula de cristal, como el menú | Cápsula rellena con la misma sombra que las tarjetas | El cristal solo luce si hay contenido detrás moviéndose. En el buscador, fijo arriba, no aportaba nada y se leía peor. Así el cristal queda como seña del menú flotante |
| **Plataformas** | Las 6 plataformas de los datos de prueba, en chips | 54 plataformas en un archivo propio (`plataformas.sql`), con sus **modelos** (Fat, Slim, Lite...), la opción **"Otra"** y desplegables en los filtros y formularios | En el mercado retro el modelo cambia el precio (una PS2 Fat no vale lo mismo que una Slim), y con solo 6 plataformas no se podía anunciar casi nada. Con tantas opciones, los chips no cabían: un desplegable con el fabricante al lado es más claro |
| **Chat** | Fuera del alcance, también en el futuro | Chat entre usuarios, que se abre desde un anuncio, un perfil o un amigo | Para preguntar algo antes de ofertar (si un juego guarda partidas, si la consola tiene mandos...) había que hacer una oferta para ver el email del otro. El chat quita ese paso, y hacerlo sencillo (consultando los mensajes nuevos cada pocos segundos) lo dejaba al alcance del proyecto |
| **Amigos** | No estaba previsto | Solicitudes de amistad y lista de amigos | Refuerza la parte social, que es lo que diferencia a Game Trader: seguir la colección de la gente con tus mismos gustos y escribirle con un toque |
| **Conexión con el servidor** | En Ajustes, con "Probar conexión" | En **Ajustes > Avanzado**, sin "Probar conexión" y escondida: aparece al tocar 7 veces el número de versión, al final de Ajustes | Es un requisito de la plantilla y hace falta al conectar el móvil al servidor, pero confundía a quien solo quiere usar la app. "Probar conexión" era una herramienta de desarrollo |
| **Reseñas de juegos** | Fase 14 (versión 1.5), dentro del perfil de coleccionista | Reseñas de media a 5 estrellas con texto, en una pantalla que se abre desde el perfil, y un **feed** en Inicio (de todos o de mis amigos) | Sin reseñas, la parte social se quedaba en mirar colecciones. Con el feed y los amigos de esta versión, la app tiene algo nuevo que ver cada día, y la base (tabla `resena` con puntuación de 1 a 10) es la misma que pedía el plan |
| **Juegos favoritos** | Tabla `juego_favorito` con 4 posiciones, en el perfil | Hasta 4 objetos de la biblioteca marcados como favoritos (`destacado`), que salen arriba de la biblioteca en carátulas | Un favorito tiene que estar en mi colección: marcarlo en la biblioteca evita otra tabla y es más fácil de explicar |
| **Lista de deseos** | Fase 12 (versión 1.4), con coincidencias por texto, precio máximo y región | Lista de juegos buscados, con cuántos anuncios de cada uno hay a la venta y un botón para verlos | Es la mitad útil de la fase 12 y cuesta poco. Las coincidencias aproximadas y los intercambios siguen en la fase 12 |
| **Biblioteca** | Dentro del perfil público | En su propia pantalla. El perfil tiene botones para la biblioteca, las reseñas y la lista de deseos, con cuántos hay de cada una | Con reseñas y deseos, el perfil se hacía larguísimo. Así cada cosa tiene su pantalla y el perfil queda como resumen |
| **Descubrir bibliotecas** | Pestaña "Bibliotecas" en Inicio, con buscador | Se quita. Las bibliotecas se ven desde el perfil de cada usuario | Con el feed de reseñas, Inicio ya tiene la parte social, y dos pestañas se entienden mejor que tres |
| **"Me gusta" y comentarios** | No estaban previstos | En las reseñas: un corazón y comentarios, que puede borrar quien los escribe o el autor de la reseña | Las reseñas sin respuesta se quedaban en un monólogo; así la comunidad conversa sobre ellas |
| **Actualizaciones** | Instalar cada APK a mano | La app se actualiza sola con lo que hay en `main`: una acción de GitHub publica el APK y la API se lo pasa al móvil | Así cualquier mejora llega a los móviles de prueba sin cables ni pasos manuales, y el repositorio sigue siendo privado |
| **R8** | Desactivado en la 1.0 | Activado en la release | El APK ocupa un tercio y la app va más rápida; ya se ha probado entera con él |
| **Numeración de versiones** | Fase 10 como versión 1.1 | La 1.1 son estos cambios, y las fases siguientes pasan a ser las versiones 1.2 a 1.5 | Cada versión tiene que quedar cerrada y entregable por sí sola, así que la 1.1 recoge lo que ya está hecho y probado |

## 15. Versión 1.2: la app de gestión de escritorio

El anteproyecto incluía una **app de gestión de escritorio** para el administrador (Java Swing, JDBC y JasperReports), y en la 1.1 seguía sin hacer. La añadí como versión 1.2, antes de las fases nuevas, porque es parte de lo obligatorio: según el alcance, lo nuevo solo se añade cuando lo obligatorio está terminado. Por eso las fases 10 a 14 pasan a ser las versiones 1.3 a 1.6.

En la misma versión añadí dos scripts para llevar la base de datos y las fotos de un ordenador a otro en un solo `.zip`, con una guía paso a paso. Cubren lo más urgente de la fase 9 (mover el servidor) sin necesitar Docker, que sigue planificado.

Lo demás del documento (los principios de diseño, el color sin acento, la foto como protagonista, la accesibilidad y las fases siguientes) se mantiene.

## 16. Versión 1.3: cambios pedidos al usar la app con amigos

Al publicar la app en internet con ngrok y pasarla a amigos, salieron necesidades que no estaban en el plan. Se hicieron antes que las fases 10 a 14, porque las pedía el uso real. Cada una tiene su entrada en el diario.

| Tema | Lo planificado | Lo que se hizo | Por qué |
| --- | --- | --- | --- |
| **Contacto tras una oferta** | Al aceptar, los dos ven el email del otro | Nadie ve nunca el email de otro. Las ofertas se gestionan en el chat, como tarjetas, y con **contraofertas** | El email es un dato personal que no hace falta para cerrar un trato, y en el chat queda todo el historial |
| **Notificaciones** | Fuera del alcance (push en la versión 2.0) | Contadores dentro de la app y, en Android, avisos del sistema cada 15 minutos (WorkManager), también de bajadas de precio de los favoritos | Sin avisos, nadie se enteraba de un mensaje o una oferta hasta abrir la app. WorkManager evita montar Firebase |
| **Bajadas de precio** | Fase 11, con historial en el servidor | El móvil guarda el precio anterior de cada favorito y enseña "Bajó de 30 € a 25 €" | Resuelve lo que pedía el uso real sin tabla nueva en el servidor; el historial completo sigue en la fase 11 |
| **Perfil** | Inicial del nombre | Foto de perfil, con visor ampliado | Con gente real, la foto ayuda a saber con quién se habla |
| **Cuenta** | Solo registro e inicio de sesión | Cambiar la contraseña y **confirmar el email** con un código al registrarse | Con la app abierta en internet, hace falta comprobar que el email es de quien se registra |
| **Servidor** | Red local, o Docker (fase 9) | Publicado con ngrok y dirección por defecto en la app | Para que los amigos la usen desde cualquier red sin configurar nada |
| **Nombre de usuario** | Solo nombre visible | `@usuario` único, pedido al registrarse | Con gente real hay nombres repetidos, y hace falta una forma única de reconocer a cada uno |
| **Uso diario** | No estaba detallado | Contador de caracteres, búsquedas recientes, desplegables con buscador, visor de fotos con zoom y aviso de servidor caído | Son las pegas que salieron al usar la app a diario |
| **Lista de deseos** | Coincidencias con contador en el Perfil (fase 12) | Aviso cuando alguien publica un anuncio de un juego de la lista, en la pantalla "Avisos" y como notificación | Es la parte útil de la fase 12, y comparte los avisos con las reservas canceladas |
| **Reservas** | Solo aceptar o rechazar | También cancelar una reserva aceptada, con motivo | Con gente real, a veces el trato no sale |
| **Correo** | Una cuenta de Gmail en la configuración | Servidor SMTP en el `.env`, con Mailpit para probar | Se cambia de buzón sin tocar código, y en las pruebas no sale ningún correo de verdad |
| **Cambiar el email** | No se podía | Con la contraseña y un código al email nuevo, y aviso al antiguo | Es el email con el que se entra: tiene que ser de quien lo pone |
| **Reportes** | No había forma de avisar de un problema | Reportar anuncios, usuarios y fallos de la app, con fotos, correo al soporte y estado visible para quien reporta | Con gente real hace falta un canal para estafas, acoso y fallos |
| **Desbloqueos** | Para volver, contactar con el administrador fuera de la app | Pedir el desbloqueo desde el login, con un mensaje, y responderlo desde el panel | Un usuario bloqueado no puede entrar, así que el único camino que tiene es el login |
| **Ordenador** | Solo Android e iOS | La misma app en Windows, con instalador | Es la mejor muestra de Kotlin Multiplatform: el mismo código en tres sistemas, con solo lo propio de cada uno aparte |
| **App de gestión** | Pestañas de usuarios, anuncios e informes | Panel con menú lateral: Servidor (arrancar, parar, piloto y log), Tickets (reportes) y Administración | Con la app en uso real, el administrador necesita encender el servidor y atender los reportes desde un solo sitio |

## 17. Cambio de alcance para la entrega: "el Discogs de los videojuegos retro"

**Fechas:** congelación de funcionalidades el **23 de noviembre de 2026**, entrega el **29 de noviembre** y defensa el **1 de diciembre** (10 minutos). Lo que no esté terminado y estable el día 23 se queda fuera y pasa a "líneas futuras" en la memoria.

**Posicionamiento:** Game Trader es el Discogs de los videojuegos retro: un **catálogo** de juegos físicos de verdad, la **colección** de cada usuario sobre ese catálogo y un **mercado** con precios reales. Es la idea del principio del documento (región, autenticidad y precio justo, y conectar lo que uno busca con lo que otros tienen) llevada a un catálogo común, en lugar de que cada anuncio escriba el juego a su manera.

**Bloques, en este orden.** Cada uno en su rama, con su plan antes de empezar, pruebas, commits pequeños y su entrada en el diario. Solo se fusiona con `main` lo estable.

| # | Bloque | Qué | Sustituye a |
| --- | --- | --- | --- |
| 0 | Puesta a punto | GitHub Actions en verde, ramas sin fusionar revisadas, versión 1.3.1 cerrada | — |
| 1 | Catálogo de juegos físicos | Tabla de juegos importada de las listas de No-Intro (cartuchos) y Redump (discos) de libretro, con su carátula (libretro-thumbnails). Anuncios, biblioteca y lista de deseos pueden enlazar un juego del catálogo, o seguir con texto libre. Buscador con autocompletado, carátula y región; en discos, también por código de serie | La base de la idea "completitud de colección" de la hoja de ruta 2.0 (apartado 12) |
| 2 | Ficha retro | Región y completitud (caja, manual, insertos, precintado) en anuncio y biblioteca, con la etiqueta Suelto / Completo (CIB) / Precintado y filtros | Fase 11 (apartado 8.1), sin "probado" ni "reproducción" |
| 3 | Lista de deseos con el catálogo | Deseos enlazados a un juego, con región, completitud y precio máximo opcionales; aviso cuando aparece en venta o en una biblioteca que acepta ofertas | Fase 12 (apartado 9.1) |
| 4 | Precio orientativo | Mediana de las ventas cerradas del mismo juego (con 3 o más) y "Tu colección vale aprox. X €" en el perfil | Fase 11 (apartado 8.2) |
| 5 | Easter egg | El código Konami en "Acerca de" abre un corredor infinito en el que la mascota salta cartuchos, dibujado con el Canvas de Compose en `commonMain`, con la lógica separada y probada | — |
| 6 | Tiendas | Cuentas de tienda verificadas desde la app de gestión, con dirección, horario, posición y sus anuncios; "Cómo llegar" y tiendas cercanas en Inicio | Parte de la fase 10 (ubicación). **Es el primero que pasa a líneas futuras si no da tiempo** |
| 7 | Guía anti-réplicas | Fotos guiadas al anunciar un cartucho y consejos por plataforma | Fotos guiadas de la fase 11 |

**Fuera de esta tanda:** intercambios, lectura de código de barras, reconocimiento por foto y mapa dentro de la app.

**Desde el 23 de noviembre:** script de entrega (`servidor/generar-entrega.bat`), memoria según la plantilla del centro, guía de estudio para la defensa y guion del vídeo de la demo.

**Qué pasa con el resto del documento:** los principios de diseño (apartados 1 a 5) siguen igual. Las fases 9, 10, 13 y 14 que no entran en los bloques, y la hoja de ruta 2.0 salvo el catálogo, pasan a líneas futuras.

**Cambio de plan del 21 de noviembre:** después del bloque 3 entra un **rediseño acotado de la interfaz con estilo neumórfico** (el tema y los componentes comunes, con animaciones y textos con buen contraste, en el móvil y el ordenador, en modo claro y oscuro) y después el bloque 4. Para que quepa antes del 23, los bloques **5 (easter egg), 6 (tiendas) y 7 (guía anti-réplicas) pasan a líneas futuras**. También entra que las tablas de la app de gestión se recarguen solas.

**Cierre en la congelación (23 de noviembre):** entran los bloques 0 a 3, la recarga automática del gestor y el neumorfismo acotado. **Pasan a líneas futuras:** el bloque 4 (precio orientativo y valor de la colección), que no llegó a empezarse; los bloques 5, 6 y 7; editar las condiciones de un deseo; y, del neumorfismo, el indicador deslizante del menú, los campos de texto hundidos y la opción de reducir animaciones.

**Cambios hechos el 18 de noviembre, antes de los bloques:** los favoritos se guardan en el servidor (antes en cada dispositivo), para ver los mismos en el móvil y en el ordenador; y el instalador de Windows propone Archivos de programa. El detalle está en el diario.
