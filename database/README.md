# Game Trader · Base de datos

Base de datos MySQL de Game Trader. La usan la API (`api/`) y la app de gestión de escritorio. La app móvil no se conecta nunca a MySQL: todo pasa por la API.

## Archivos

| Archivo | Qué hace |
| --- | --- |
| `schema.sql` | Borra la base de datos `game_trader` si existe y la crea vacía con sus 16 tablas. Se puede ejecutar tantas veces como haga falta |
| `plataformas.sql` | Catálogo de plataformas (unas 50 consolas y ordenadores, más "Otra") y de sus modelos (Fat, Slim, Lite...). Se ejecuta después de `schema.sql` |
| `datos_prueba.sql` | Rellena la base de datos con usuarios, plataformas, productos, anuncios, bibliotecas, valoraciones y ofertas de prueba. Se ejecuta después de `schema.sql` |
| `restaurar-demo.ps1` | Deja la base de datos **y las fotos** en el estado inicial de la demo, en un solo paso |
| `exportar-datos.ps1` | Guarda en un solo `.zip` la base de datos entera y las fotos: para hacer una copia de seguridad o llevar el servidor a otro ordenador |
| `importar-datos.ps1` | Restaura en este ordenador un `.zip` hecho con `exportar-datos.ps1`. Sustituye la base de datos y las fotos, así que pide confirmación |
| `fotos-demo/` | Fotos de la demo, con un nombre que dice a qué anuncio u objeto pertenecen (ver su `README.md`) |

## Puesta en marcha

**Requisitos:** MySQL 8. En el entorno de desarrollo escucha en el **puerto 3307**.

Desde la carpeta `database`, en PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File restaurar-demo.ps1
```

El script pide la contraseña de MySQL (o la toma de la variable `DB_PASSWORD`) y hace tres cosas:

1. Crea la base de datos de cero con `schema.sql`, `plataformas.sql` y `datos_prueba.sql`, en `utf8mb4`.
2. Vacía la carpeta de fotos de la API (`api/uploads`) y copia en ella las de `fotos-demo/`.
3. Enlaza cada foto con su anuncio u objeto de biblioteca según el nombre del archivo.

Sirve también para **volver a dejar la demo como al principio** después de probar la app. Si MySQL no está en la ruta, el puerto o con el usuario por defecto, o la API guarda las fotos en otra carpeta, se indica así: `-Mysql "ruta\mysql.exe" -Puerto 3306 -Usuario root -FotosDir "C:\gametrader\fotos"`.

Si solo quieres la base de datos, sin fotos, ejecuta los tres archivos por separado (`mysql` no admite dos `source` en el mismo `-e`):

```powershell
$mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
& $mysql -u root -p -P 3307 --default-character-set=utf8mb4 -e "source schema.sql"
& $mysql -u root -p -P 3307 --default-character-set=utf8mb4 -e "source plataformas.sql"
& $mysql -u root -p -P 3307 --default-character-set=utf8mb4 -e "source datos_prueba.sql"
```

⚠️ Sin `--default-character-set=utf8mb4`, el cliente de MySQL de Windows lee los archivos con otra codificación y las tildes se guardan mal ("Laura P├®rez").

También se pueden abrir los dos archivos en MySQL Workbench y ejecutarlos en ese orden.

⚠️ `schema.sql` empieza con `DROP DATABASE IF EXISTS`: borra todos los datos que hubiera en `game_trader`.

## Usuarios de prueba

Todos tienen la contraseña `1234`.

| Email | Nombre | Rol |
| --- | --- | --- |
| `admin@gametrader.com` | Administrador | `ADMIN` |
| `laura@test.com` | Laura Pérez | `USUARIO` |
| `marcos@test.com` | Marcos Rey | `USUARIO` |
| `sara@test.com` | Sara Gómez | `USUARIO` (no acepta ofertas sobre su biblioteca) |

## Tablas

| Tabla | Qué guarda |
| --- | --- |
| `usuario` | Usuarios de la app y administradores, con su `nombre_usuario` (el @usuario, único) y su `foto`. La contraseña se guarda solo como hash BCrypt en `contrasena_hash`, igual que el `codigo_confirmacion` del email, que caduca en `codigo_caduca` y cuenta sus fallos en `intentos_codigo`. `email_pendiente` es el email nuevo mientras no se confirma. `acepta_ofertas_biblioteca` es el interruptor de las ofertas sobre su biblioteca, y `tokens_validos_desde`, la hora del último cierre de sesión (los tokens emitidos antes ya no valen) |
| `plataforma` | Consolas y sistemas (NES, Mega Drive, PlayStation...), con su fabricante y su `anio_lanzamiento` |
| `modelo` | Modelos o versiones de cada plataforma (Fat, Slim, Lite...). Un anuncio de consola puede indicar el suyo en `modelo_id` |
| `producto` | Lo que se vende (juego, consola o accesorio) de una plataforma, independientemente de quién lo venda |
| `anuncio` | Un usuario vende un producto concreto: precio, `conservacion`, si incluye caja y manual, y su `estado` de venta |
| `foto` | Fotos de cada anuncio: el nombre del `archivo` guardado en el servidor y su `posicion`. Máximo 5 por anuncio |
| `elemento_biblioteca` | Biblioteca personal: los objetos de la colección de cada usuario, estén o no a la venta, con una foto opcional. Hasta 4 pueden ser juegos favoritos (`destacado`) |
| `valoracion_biblioteca` | Valoraciones de las bibliotecas, de 1 a 5 estrellas. Una por usuario y biblioteca, y nunca la propia |
| `oferta` | Ofertas de compra sobre un anuncio o sobre un objeto de biblioteca (exactamente uno de los dos, lo obliga un `CHECK`), con su importe, la `contraoferta` del vendedor, su estado y el `motivo_cancelacion` si se cancela la reserva |
| `amistad` | Solicitudes de amistad entre usuarios, `PENDIENTE` o `ACEPTADA`. Rechazar o dejar de ser amigos borra la fila |
| `conversacion` | Una conversación del chat por cada pareja de usuarios. `usuario1_id` es siempre el id menor, para que la pareja no pueda tener dos |
| `mensaje` | Mensajes de cada conversación, con su autor, su fecha y si el otro usuario ya lo ha leído (`leido`). Su `tipo` dice si es un texto o el aviso de una oferta, enlazada en `oferta_id` |
| `resena` | Reseñas de juegos: una por usuario y juego, con la puntuación en medias estrellas (de 1 a 10) y un texto opcional |
| `deseo` | Lista de deseos: los juegos que busca cada usuario, sin repetir |
| `favorito` | Favoritos de cada usuario: los anuncios que ha guardado, sin repetir, con el precio que tenían al guardarlos (`precio_guardado`). Están en el servidor para verlos igual en el móvil y en el ordenador, y se borran con su anuncio |
| `juego_catalogo` | Catálogo de juegos físicos: un lanzamiento comercial por plataforma y región (`PAL_ESP`, `PAL`, `NTSC_U`, `NTSC_J`, `OTRA`), con su código de serie si lo tiene y su nombre en No-Intro o Redump. Lo rellena el importador de la app de gestión (ver `admin/README.md`). Anuncios, objetos de biblioteca y deseos pueden enlazar uno (`juego_id`, opcional) |
| `caratula_juego` | Carátula de cada juego del catálogo, en JPG de 300 px, en su propia tabla para que buscar en el catálogo no cargue imágenes |
| `caratula_propuesta` | Portadas que suben los usuarios para juegos sin carátula, pendientes hasta que un administrador las aprueba, rechaza o sustituye en la app de gestión |
| `me_gusta_resena` | "Me gusta" de las reseñas: uno como mucho por usuario y reseña |
| `comentario_resena` | Comentarios de las reseñas. Se borran con su reseña |
| `aviso` | Avisos para un usuario: reserva cancelada, juego de su lista de deseos a la venta o reporte suyo cerrado |
| `reporte` | Reportes de un anuncio, un usuario o la app, con su estado y la nota interna del administrador |
| `reporte_foto` | Fotos de cada reporte (máximo 3) |

## Convenciones

- Tablas en singular, en español y en `snake_case`. Clave primaria siempre `id`.
- Claves foráneas `<tabla>_id`, o el papel que cumplen cuando lo aclara: `vendedor_id`, `comprador_id`.
- Booleanos que se leen como una pregunta de sí o no (`bloqueado`, `incluye_caja`) y fechas con el prefijo `fecha_`.
- Sin abreviaturas ni la letra ñ: `anio_lanzamiento`, `contrasena_hash`.
- Los valores de los `ENUM` van en mayúsculas y son exactamente los mismos en la base de datos, la API y la app.

## Reglas que se cumplen en la propia base de datos

- El dinero se guarda en `DECIMAL(8,2)` con un `CHECK` que obliga a que sea mayor que 0.
- Al borrar un anuncio, MySQL borra también sus fotos y sus ofertas (`ON DELETE CASCADE`). Lo mismo con las ofertas de un objeto de biblioteca.
- Un usuario con anuncios no se puede borrar, porque las claves foráneas lo impiden: se bloquea con `bloqueado`.
- Juego de caracteres `utf8mb4`, para que se guarden bien las tildes, la ñ y cualquier otro carácter.

## Actualizar una base de datos de una versión anterior

Una base de datos nueva se crea siempre con `schema.sql`. Pero si un servidor ya tiene datos de una versión anterior, no se puede volver a crear sin perderlos: en `migraciones/` está, para cada versión que cambia la base de datos, el script que la pone al día sin borrar nada.

| Script | De qué versión a cuál | Qué cambia |
| --- | --- | --- |
| `migraciones/1.3.0.sql` | 1.2.0 → 1.3.0 | @usuario, foto y confirmación del email en `usuario` (a los usuarios que ya había les pone un @usuario a partir de su email), contraofertas y reservas canceladas en `oferta`, tipos de mensaje, y las tablas `aviso`, `reporte`, `reporte_foto`, `peticion_desbloqueo` y `registro_moderacion`; sanciones por tiempo en `usuario` y la respuesta del soporte en `reporte` |
| `migraciones/1.3.1.sql` | 1.3.0 → 1.3.1 | Tabla `favorito` (los favoritos pasan del móvil al servidor) y el tipo de aviso `PRECIO_FAVORITO` |
| `migraciones/1.4.0.sql` | 1.3.1 → 1.4.0 | Tablas `juego_catalogo` y `caratula_juego`, y el enlace opcional `juego_id` en `anuncio`, `elemento_biblioteca` y `deseo`. El catálogo se queda vacío: se rellena con el importador |
| `migraciones/1.4.1.sql` | 1.4.0 → 1.4.1 | Tabla `caratula_propuesta` (portadas que mandan los usuarios), `juego_id` en `resena`, los avisos `CARATULA_APROBADA` y `CARATULA_RECHAZADA` y las acciones de portada del registro de moderación |
| `migraciones/1.4.2.sql` | 1.4.1 → 1.4.2 | Ficha retro: `region` e `incluye_insertos` en `anuncio` y `elemento_biblioteca`. Los que ya enlazaban un juego del catálogo toman su región |
| `migraciones/1.4.3.sql` | 1.4.2 → 1.4.3 | Condiciones de la lista de deseos: `region`, `completitud_minima` y `precio_maximo` en `deseo`, y el aviso `DESEO_EN_BIBLIOTECA` |

Antes, una copia con `exportar-datos.ps1`. Luego, en la carpeta `database`, cada script que falte, en orden:

```powershell
Get-Content migraciones\1.3.0.sql -Encoding UTF8 | mysql -u root -p -P 3307 --default-character-set=utf8mb4
Get-Content migraciones\1.3.1.sql -Encoding UTF8 | mysql -u root -p -P 3307 --default-character-set=utf8mb4
Get-Content migraciones\1.4.0.sql -Encoding UTF8 | mysql -u root -p -P 3307 --default-character-set=utf8mb4
```

Se comprobó creando una base de datos de la 1.2.0 con sus datos de prueba, pasándole el script y comparándola columna a columna con una creada con el `schema.sql` actual: salen iguales.

## Copias de seguridad y cambiar de ordenador

```powershell
powershell -ExecutionPolicy Bypass -File database\exportar-datos.ps1
powershell -ExecutionPolicy Bypass -File database\importar-datos.ps1 -Archivo copia-gametrader-AAAAMMDD-HHMM.zip
```

El primero deja en la carpeta actual un `copia-gametrader-AAAAMMDD-HHMM.zip` con la base de datos (hecha con `mysqldump` en `utf8mb4`) y las fotos. El segundo lo restaura. Los dos admiten `-FotosDir`, `-Mysql` y `-Puerto` si algo no está en su sitio de siempre. Todos los pasos para mover el servidor están en [`docs/guia-mover-servidor.md`](../docs/guia-mover-servidor.md).
