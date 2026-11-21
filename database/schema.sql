-- Game Trader · Esquema de la base de datos
-- Se puede ejecutar varias veces: borra la base de datos y la vuelve a crear vacía
DROP DATABASE IF EXISTS game_trader;
CREATE DATABASE game_trader CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE game_trader;

-- Usuarios de la app y administradores. Un usuario con anuncios no se borra: se bloquea
CREATE TABLE usuario (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre           VARCHAR(100) NOT NULL,
    -- Nombre de usuario (@usuario): único, de 3 a 30 letras minúsculas, números, punto o guion bajo. La
    -- colación por defecto no distingue mayúsculas, así que el UNIQUE tampoco
    nombre_usuario   VARCHAR(30) NOT NULL UNIQUE,
    email            VARCHAR(150) NOT NULL UNIQUE,
    contrasena_hash  VARCHAR(255) NOT NULL,
    ciudad           VARCHAR(100),
    -- Foto de perfil (opcional): el nombre del archivo en la carpeta de fotos de la API
    foto             VARCHAR(255),
    rol              ENUM('USUARIO', 'ADMIN') NOT NULL DEFAULT 'USUARIO',
    bloqueado        BOOLEAN NOT NULL DEFAULT FALSE,
    -- Sanciones. Bloqueado: no puede entrar; sin publicar: entra, pero no puede publicar anuncios. Con fecha "hasta"
    -- la sanción es temporal y se acaba sola al pasar esa fecha (NULL: hasta que el administrador la quite). El
    -- motivo lo ve el usuario sancionado
    bloqueado_hasta       DATETIME,
    motivo_bloqueo        VARCHAR(500),
    sin_publicar          BOOLEAN NOT NULL DEFAULT FALSE,
    sin_publicar_hasta    DATETIME,
    motivo_sin_publicar   VARCHAR(500),
    -- Confirmación del email al registrarse: hasta que se escribe el código que llega por correo no se puede
    -- entrar. Del código solo se guarda su hash BCrypt, cuándo caduca y cuántas veces se ha fallado.
    -- Por defecto TRUE para las cuentas que ya existían antes de la confirmación
    email_confirmado      BOOLEAN NOT NULL DEFAULT TRUE,
    -- Email nuevo pedido al cambiarlo y aún sin confirmar: el código usa los mismos campos de abajo
    email_pendiente       VARCHAR(150),
    codigo_confirmacion   VARCHAR(255),
    codigo_caduca         DATETIME,
    intentos_codigo       TINYINT NOT NULL DEFAULT 0,
    -- Al cerrar sesión se guarda la hora: los tokens emitidos antes dejan de valer
    tokens_validos_desde  DATETIME,
    -- Si el usuario acepta recibir ofertas sobre los objetos de su biblioteca
    acepta_ofertas_biblioteca  BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_registro   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Consolas y sistemas: NES, Mega Drive, PlayStation...
CREATE TABLE plataforma (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre            VARCHAR(80) NOT NULL UNIQUE,
    fabricante        VARCHAR(80) NOT NULL,
    anio_lanzamiento  SMALLINT
);

-- Modelos o versiones de una consola (Fat, Slim, Lite...). Un anuncio de consola puede indicar el suyo
CREATE TABLE modelo (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    plataforma_id  BIGINT NOT NULL,
    nombre         VARCHAR(80) NOT NULL,
    UNIQUE (plataforma_id, nombre),
    FOREIGN KEY (plataforma_id) REFERENCES plataforma(id)
);

-- Catálogo de juegos físicos: los lanzamientos comerciales de cada plataforma, uno por región, importados de las
-- listas de No-Intro (cartuchos) y Redump (discos) que publica libretro. nombre_original es el nombre exacto en esa
-- lista, con el que se busca su carátula, y codigo_serie el código impreso en el disco (SLES-00972) si lo hay.
-- Lo rellena el importador de la app de gestión, que se puede repetir sin duplicar nada
CREATE TABLE juego_catalogo (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    plataforma_id    BIGINT NOT NULL,
    titulo           VARCHAR(150) NOT NULL,
    region           ENUM('PAL_ESP', 'PAL', 'NTSC_U', 'NTSC_J', 'OTRA') NOT NULL,
    codigo_serie     VARCHAR(60),
    nombre_original  VARCHAR(255) NOT NULL,
    tiene_caratula   BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (plataforma_id, titulo, region),
    INDEX idx_juego_titulo (titulo),
    INDEX idx_juego_serie (codigo_serie),
    FOREIGN KEY (plataforma_id) REFERENCES plataforma(id)
);

-- Carátula de cada juego del catálogo: un JPG de unos 300 px de ancho. Va en su propia tabla para que buscar en el
-- catálogo no cargue nunca las imágenes; la app las pide a la API una a una, cuando las va a enseñar
CREATE TABLE caratula_juego (
    juego_id  BIGINT PRIMARY KEY,
    imagen    MEDIUMBLOB NOT NULL,
    FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE CASCADE
);

-- Portadas que suben los usuarios para un juego del catálogo que no tiene. Quedan PENDIENTE hasta que un
-- administrador las revisa en la app de gestión: si la aprueba (o la sustituye por otra suya), pasa a caratula_juego;
-- si la rechaza, se apunta el motivo. En los dos casos al usuario le llega un aviso
CREATE TABLE caratula_propuesta (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    juego_id        BIGINT NOT NULL,
    usuario_id      BIGINT NOT NULL,
    imagen          MEDIUMBLOB NOT NULL,
    estado          ENUM('PENDIENTE', 'APROBADA', 'RECHAZADA', 'SUSTITUIDA') NOT NULL DEFAULT 'PENDIENTE',
    motivo          VARCHAR(500),
    fecha           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_revision  DATETIME,
    revisor_id      BIGINT,
    INDEX idx_propuesta_estado (estado, fecha),
    FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE CASCADE,
    FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE,
    FOREIGN KEY (revisor_id) REFERENCES usuario(id) ON DELETE SET NULL
);

-- Lo que se vende (un juego, una consola o un accesorio), independientemente de quién lo venda
CREATE TABLE producto (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    titulo         VARCHAR(150) NOT NULL,
    tipo           ENUM('CONSOLA', 'JUEGO', 'ACCESORIO') NOT NULL,
    plataforma_id  BIGINT NOT NULL,
    FOREIGN KEY (plataforma_id) REFERENCES plataforma(id)
);

-- Un usuario vende un producto concreto, con su precio, su conservación y su estado de venta
CREATE TABLE anuncio (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    vendedor_id        BIGINT NOT NULL,
    producto_id        BIGINT NOT NULL,
    modelo_id          BIGINT,
    -- Juego del catálogo al que corresponde, si se eligió al publicar (si no, solo cuenta el título escrito)
    juego_id           BIGINT,
    -- Región de la copia: la del juego del catálogo si se eligió uno; si no, la que indique el vendedor (opcional)
    region             ENUM('PAL_ESP', 'PAL', 'NTSC_U', 'NTSC_J', 'OTRA'),
    descripcion        TEXT,
    precio             DECIMAL(8,2) NOT NULL CHECK (precio > 0),
    conservacion       ENUM('SIN_ABRIR', 'COMO_NUEVO', 'MUY_BUENO', 'BUENO', 'ACEPTABLE', 'PARA_PIEZAS') NOT NULL,
    incluye_caja       BOOLEAN NOT NULL DEFAULT FALSE,
    incluye_manual     BOOLEAN NOT NULL DEFAULT FALSE,
    -- Folletos, pósteres, tarjetas... Con la caja y el manual dicen lo completa que está la copia
    incluye_insertos   BOOLEAN NOT NULL DEFAULT FALSE,
    estado             ENUM('DISPONIBLE', 'RESERVADO', 'VENDIDO', 'RETIRADO') NOT NULL DEFAULT 'DISPONIBLE',
    fecha_publicacion  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_venta        DATETIME,
    FOREIGN KEY (vendedor_id) REFERENCES usuario(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id),
    FOREIGN KEY (modelo_id) REFERENCES modelo(id),
    FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE SET NULL
);

-- Fotos de cada anuncio. El archivo está en el disco del servidor; aquí solo va su nombre.
-- Como máximo 5 por anuncio (lo controla la API)
CREATE TABLE foto (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    anuncio_id  BIGINT NOT NULL,
    archivo     VARCHAR(255) NOT NULL,
    posicion    TINYINT NOT NULL,
    UNIQUE (anuncio_id, posicion),
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE CASCADE
);

-- Biblioteca personal: los objetos que un usuario tiene en su colección, estén o no a la venta.
-- Reutiliza producto, igual que los anuncios. La foto (opcional, una por objeto) es un nombre de archivo
CREATE TABLE elemento_biblioteca (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id      BIGINT NOT NULL,
    producto_id     BIGINT NOT NULL,
    juego_id        BIGINT,
    region          ENUM('PAL_ESP', 'PAL', 'NTSC_U', 'NTSC_J', 'OTRA'),
    conservacion    ENUM('SIN_ABRIR', 'COMO_NUEVO', 'MUY_BUENO', 'BUENO', 'ACEPTABLE', 'PARA_PIEZAS') NOT NULL,
    incluye_caja    BOOLEAN NOT NULL DEFAULT FALSE,
    incluye_manual  BOOLEAN NOT NULL DEFAULT FALSE,
    incluye_insertos BOOLEAN NOT NULL DEFAULT FALSE,
    comentario      VARCHAR(500),
    foto            VARCHAR(255),
    -- Juegos favoritos: como mucho 4 objetos destacados por usuario, que salen arriba en su biblioteca
    destacado       BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_alta      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (usuario_id) REFERENCES usuario(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id),
    FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE SET NULL
);

-- Valoraciones de las bibliotecas: de 1 a 5 estrellas, con un comentario opcional.
-- Cada usuario valora una biblioteca una sola vez (y puede cambiar su valoración), y nunca la suya.
-- La valoración media no se guarda: se calcula con una consulta
CREATE TABLE valoracion_biblioteca (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    propietario_id  BIGINT NOT NULL,
    autor_id        BIGINT NOT NULL,
    puntuacion      TINYINT NOT NULL CHECK (puntuacion BETWEEN 1 AND 5),
    comentario      VARCHAR(500),
    fecha           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (propietario_id, autor_id),
    CHECK (propietario_id <> autor_id),
    FOREIGN KEY (propietario_id) REFERENCES usuario(id),
    FOREIGN KEY (autor_id) REFERENCES usuario(id)
);

-- Ofertas de compra. Una oferta va o a un anuncio o a un objeto de una biblioteca:
-- las dos columnas admiten nulos y el CHECK obliga a que haya exactamente una de las dos
CREATE TABLE oferta (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    anuncio_id              BIGINT,
    elemento_biblioteca_id  BIGINT,
    comprador_id            BIGINT NOT NULL,
    importe                 DECIMAL(8,2) NOT NULL CHECK (importe > 0),
    -- Precio que propone el vendedor en lugar del ofrecido. Mientras el comprador no responde, la oferta
    -- está en CONTRAOFERTA; si la acepta, este es el precio acordado
    contraoferta            DECIMAL(8,2) CHECK (contraoferta > 0),
    estado                  ENUM('PENDIENTE', 'CONTRAOFERTA', 'ACEPTADA', 'RECHAZADA', 'CANCELADA') NOT NULL DEFAULT 'PENDIENTE',
    -- Si una de las dos partes cancela la reserva después de aceptarla, el motivo (opcional)
    motivo_cancelacion      VARCHAR(300),
    fecha                   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK ((anuncio_id IS NULL) <> (elemento_biblioteca_id IS NULL)),
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE CASCADE,
    FOREIGN KEY (elemento_biblioteca_id) REFERENCES elemento_biblioteca(id) ON DELETE CASCADE,
    FOREIGN KEY (comprador_id) REFERENCES usuario(id)
);

-- Amistades entre usuarios. Una fila es una solicitud que uno envía a otro: mientras está PENDIENTE solo
-- la ve quien la recibe, y al aceptarla pasan a ser amigos los dos. Rechazar o dejar de ser amigos borra la fila
CREATE TABLE amistad (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    solicitante_id   BIGINT NOT NULL,
    destinatario_id  BIGINT NOT NULL,
    estado           ENUM('PENDIENTE', 'ACEPTADA') NOT NULL DEFAULT 'PENDIENTE',
    fecha            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (solicitante_id, destinatario_id),
    CHECK (solicitante_id <> destinatario_id),
    FOREIGN KEY (solicitante_id) REFERENCES usuario(id),
    FOREIGN KEY (destinatario_id) REFERENCES usuario(id)
);

-- Conversaciones del chat: una por cada pareja de usuarios. usuario1_id es siempre el id menor, así la
-- misma pareja no puede tener dos conversaciones (lo garantiza el UNIQUE)
CREATE TABLE conversacion (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario1_id            BIGINT NOT NULL,
    usuario2_id            BIGINT NOT NULL,
    fecha_ultimo_mensaje   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (usuario1_id, usuario2_id),
    CHECK (usuario1_id < usuario2_id),
    FOREIGN KEY (usuario1_id) REFERENCES usuario(id),
    FOREIGN KEY (usuario2_id) REFERENCES usuario(id)
);

-- Mensajes de cada conversación. leido indica si el destinatario ya lo ha visto.
-- Las ofertas también se gestionan en el chat: al hacer, contraofertar, aceptar o rechazar una oferta se añade
-- un mensaje de ese tipo con la oferta enlazada (en texto se guarda el importe de ese paso). Así nadie necesita el email del otro
CREATE TABLE mensaje (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversacion_id  BIGINT NOT NULL,
    autor_id         BIGINT NOT NULL,
    tipo             ENUM('TEXTO', 'OFERTA', 'CONTRAOFERTA', 'OFERTA_ACEPTADA', 'OFERTA_RECHAZADA', 'OFERTA_CANCELADA') NOT NULL DEFAULT 'TEXTO',
    oferta_id        BIGINT,
    texto            VARCHAR(1000) NOT NULL,
    fecha            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    leido            BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (conversacion_id) REFERENCES conversacion(id) ON DELETE CASCADE,
    FOREIGN KEY (autor_id) REFERENCES usuario(id),
    FOREIGN KEY (oferta_id) REFERENCES oferta(id) ON DELETE SET NULL
);

-- Reseñas de juegos: cada usuario puntúa un juego una sola vez (puede cambiar su reseña).
-- La puntuación va en medias estrellas, de 1 a 10 (de media estrella a 5 estrellas), y el texto es opcional
CREATE TABLE resena (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id   BIGINT NOT NULL,
    producto_id  BIGINT NOT NULL,
    -- Juego del catálogo, si se eligió en el buscador: la reseña enseña su carátula
    juego_id     BIGINT,
    puntuacion   TINYINT NOT NULL CHECK (puntuacion BETWEEN 1 AND 10),
    texto        VARCHAR(2000),
    fecha        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (usuario_id, producto_id),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id),
    FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE SET NULL
);

-- Lista de deseos: los juegos que un usuario busca. Cada juego, una sola vez. Las condiciones (región, completitud
-- mínima y precio máximo) son opcionales: solo se avisa de los anuncios y objetos que las cumplen
CREATE TABLE deseo (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id         BIGINT NOT NULL,
    producto_id        BIGINT NOT NULL,
    juego_id           BIGINT,
    region             ENUM('PAL_ESP', 'PAL', 'NTSC_U', 'NTSC_J', 'OTRA'),
    completitud_minima ENUM('SUELTO', 'CON_CAJA', 'COMPLETO', 'PRECINTADO'),
    precio_maximo      DECIMAL(10, 2),
    fecha              DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (usuario_id, producto_id),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id),
    FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE SET NULL
);

-- Favoritos: los anuncios que guarda cada usuario, en el servidor para verlos igual en el móvil y en el ordenador.
-- precio_guardado es el precio cuando se guardó, para enseñar "Bajó de 30 € a 25 €". Un anuncio está como mucho una vez
-- en los favoritos de cada usuario, y si se borra el anuncio (o el usuario), se borra el favorito
CREATE TABLE favorito (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id       BIGINT NOT NULL,
    anuncio_id       BIGINT NOT NULL,
    precio_guardado  DECIMAL(8,2) NOT NULL,
    fecha            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (usuario_id, anuncio_id),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE,
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE CASCADE
);

-- "Me gusta" de las reseñas: cada usuario da como mucho uno a cada reseña. Si se borra la reseña, se borran
CREATE TABLE me_gusta_resena (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id   BIGINT NOT NULL,
    resena_id    BIGINT NOT NULL,
    fecha        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (usuario_id, resena_id),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id),
    FOREIGN KEY (resena_id) REFERENCES resena(id) ON DELETE CASCADE
);

-- Comentarios de las reseñas, del más antiguo al más nuevo. Si se borra la reseña, se borran
CREATE TABLE comentario_resena (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    resena_id    BIGINT NOT NULL,
    usuario_id   BIGINT NOT NULL,
    texto        VARCHAR(500) NOT NULL,
    fecha        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_comentario_resena (resena_id, fecha),
    FOREIGN KEY (resena_id) REFERENCES resena(id) ON DELETE CASCADE,
    FOREIGN KEY (usuario_id) REFERENCES usuario(id)
);

-- Avisos para el usuario que no son mensajes ni cosas pendientes: una reserva que le han cancelado o un
-- anuncio nuevo de un juego de su lista de deseos. La app los enseña en "Avisos" y cuenta los no leídos.
-- titulo es lo que se nombra en el aviso (el juego) y detalle, un dato más (el motivo o el precio)
CREATE TABLE aviso (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id   BIGINT NOT NULL,
    tipo         ENUM('RESERVA_CANCELADA', 'DESEO_EN_VENTA', 'REPORTE_RESUELTO', 'REPORTE_DESCARTADO',
                      'ANUNCIO_RETIRADO', 'ANUNCIO_BORRADO', 'SIN_PUBLICAR', 'PRECIO_FAVORITO',
                      'CARATULA_APROBADA', 'CARATULA_RECHAZADA', 'DESEO_EN_BIBLIOTECA') NOT NULL,
    titulo       VARCHAR(150) NOT NULL,
    detalle      VARCHAR(1000),
    anuncio_id   BIGINT,
    leido        BOOLEAN NOT NULL DEFAULT FALSE,
    fecha        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_aviso_usuario (usuario_id, leido),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE,
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE SET NULL
);

-- Reportes de los usuarios sobre un anuncio, otro usuario o la app. Los revisa el administrador desde el panel
-- de escritorio: cambia el estado y puede apuntar una nota interna, que el usuario no ve
CREATE TABLE reporte (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    autor_id              BIGINT NOT NULL,
    tipo                  ENUM('ANUNCIO', 'USUARIO', 'APP') NOT NULL,
    anuncio_id            BIGINT,
    usuario_reportado_id  BIGINT,
    categoria             ENUM('ESTAFA', 'REPRODUCCION_NO_DECLARADA', 'INFORMACION_FALSA', 'ARTICULO_PROHIBIDO',
                               'CONTENIDO_INAPROPIADO', 'SPAM', 'ACOSO', 'SUPLANTACION_IDENTIDAD', 'ERROR',
                               'SUGERENCIA', 'OTRO') NOT NULL,
    asunto                VARCHAR(100) NOT NULL,
    descripcion           VARCHAR(1000),
    estado                ENUM('ABIERTO', 'EN_REVISION', 'RESUELTO', 'DESCARTADO') NOT NULL DEFAULT 'ABIERTO',
    nota_interna          VARCHAR(1000),
    -- Respuesta del soporte para quien lo reportó: la ve en "Mis reportes" y en el aviso al cerrarse
    respuesta             VARCHAR(1000),
    fecha                 DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_reporte_autor (autor_id, fecha),
    INDEX idx_reporte_estado (estado),
    FOREIGN KEY (autor_id) REFERENCES usuario(id) ON DELETE CASCADE,
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE SET NULL,
    FOREIGN KEY (usuario_reportado_id) REFERENCES usuario(id) ON DELETE SET NULL
);

-- Fotos de un reporte (como mucho 3): solo el nombre del archivo, que está en la carpeta de fotos
CREATE TABLE reporte_foto (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporte_id  BIGINT NOT NULL,
    archivo     VARCHAR(255) NOT NULL,
    FOREIGN KEY (reporte_id) REFERENCES reporte(id) ON DELETE CASCADE
);

-- Peticiones de desbloqueo: un usuario bloqueado pide que le desbloqueen, con un mensaje. El administrador la
-- acepta (y lo desbloquea) o la rechaza con una respuesta opcional, que el usuario ve al intentar entrar
CREATE TABLE peticion_desbloqueo (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id       BIGINT NOT NULL,
    mensaje          VARCHAR(1000) NOT NULL,
    estado           ENUM('PENDIENTE', 'ACEPTADA', 'RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
    respuesta        VARCHAR(500),
    fecha            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_respuesta  DATETIME,
    INDEX idx_peticion_usuario (usuario_id, fecha),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE
);

-- Registro de moderación: lo que hace el administrador desde el panel (bloquear o desbloquear a un usuario, retirar
-- o borrar un anuncio, cerrar un ticket), quién lo hizo, cuándo, sobre qué y por qué. "descripcion" guarda cómo se
-- llamaba lo afectado en ese momento ("@marcos", "Zelda (anuncio 10)"), porque el anuncio puede borrarse después
CREATE TABLE registro_moderacion (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_id     BIGINT,
    accion       ENUM('BLOQUEAR_USUARIO', 'DESBLOQUEAR_USUARIO', 'LIMITAR_PUBLICAR', 'PERMITIR_PUBLICAR', 'RETIRAR_ANUNCIO',
                      'BORRAR_ANUNCIO', 'CERRAR_TICKET', 'APROBAR_CARATULA', 'RECHAZAR_CARATULA', 'SUSTITUIR_CARATULA') NOT NULL,
    usuario_id   BIGINT,
    anuncio_id   BIGINT,
    descripcion  VARCHAR(300) NOT NULL,
    motivo       VARCHAR(500),
    fecha        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_registro_fecha (fecha),
    INDEX idx_registro_usuario (usuario_id),
    FOREIGN KEY (admin_id) REFERENCES usuario(id) ON DELETE SET NULL,
    FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE SET NULL
);
