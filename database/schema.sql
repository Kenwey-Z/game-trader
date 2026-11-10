-- Game Trader · Esquema de la base de datos
-- Se puede ejecutar varias veces: borra la base de datos y la vuelve a crear vacía
DROP DATABASE IF EXISTS game_trader;
CREATE DATABASE game_trader CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE game_trader;

-- Usuarios de la app y administradores. Un usuario con anuncios no se borra: se bloquea
CREATE TABLE usuario (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre           VARCHAR(100) NOT NULL,
    email            VARCHAR(150) NOT NULL UNIQUE,
    contrasena_hash  VARCHAR(255) NOT NULL,
    ciudad           VARCHAR(100),
    rol              ENUM('USUARIO', 'ADMIN') NOT NULL DEFAULT 'USUARIO',
    bloqueado        BOOLEAN NOT NULL DEFAULT FALSE,
    -- Si el usuario acepta recibir ofertas sobre los objetos de su biblioteca
    acepta_ofertas_biblioteca  BOOLEAN NOT NULL DEFAULT TRUE,
    -- Personalización del perfil: foto (nombre de archivo) y una biografía corta
    foto             VARCHAR(255),
    biografia        VARCHAR(300),
    fecha_registro   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Consolas y sistemas: NES, Mega Drive, PlayStation...
CREATE TABLE plataforma (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre            VARCHAR(80) NOT NULL UNIQUE,
    fabricante        VARCHAR(80) NOT NULL,
    anio_lanzamiento  SMALLINT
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
    descripcion        TEXT,
    precio             DECIMAL(8,2) NOT NULL CHECK (precio > 0),
    conservacion       ENUM('SIN_ABRIR', 'COMO_NUEVO', 'MUY_BUENO', 'BUENO', 'ACEPTABLE', 'PARA_PIEZAS') NOT NULL,
    incluye_caja       BOOLEAN NOT NULL DEFAULT FALSE,
    incluye_manual     BOOLEAN NOT NULL DEFAULT FALSE,
    estado             ENUM('DISPONIBLE', 'RESERVADO', 'VENDIDO', 'RETIRADO') NOT NULL DEFAULT 'DISPONIBLE',
    fecha_publicacion  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_venta        DATETIME,
    FOREIGN KEY (vendedor_id) REFERENCES usuario(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id)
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
    conservacion    ENUM('SIN_ABRIR', 'COMO_NUEVO', 'MUY_BUENO', 'BUENO', 'ACEPTABLE', 'PARA_PIEZAS') NOT NULL,
    incluye_caja    BOOLEAN NOT NULL DEFAULT FALSE,
    incluye_manual  BOOLEAN NOT NULL DEFAULT FALSE,
    comentario      VARCHAR(500),
    foto            VARCHAR(255),
    fecha_alta      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (usuario_id) REFERENCES usuario(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id)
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
    estado                  ENUM('PENDIENTE', 'ACEPTADA', 'RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
    fecha                   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK ((anuncio_id IS NULL) <> (elemento_biblioteca_id IS NULL)),
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE CASCADE,
    FOREIGN KEY (elemento_biblioteca_id) REFERENCES elemento_biblioteca(id) ON DELETE CASCADE,
    FOREIGN KEY (comprador_id) REFERENCES usuario(id)
);

-- Juegos favoritos del perfil: hasta 4, en el orden en que el usuario quiere mostrarlos
CREATE TABLE juego_favorito (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id   BIGINT NOT NULL,
    producto_id  BIGINT NOT NULL,
    posicion     TINYINT NOT NULL CHECK (posicion BETWEEN 1 AND 4),
    UNIQUE (usuario_id, posicion),
    UNIQUE (usuario_id, producto_id),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id)
);

-- Diario de juegos: reseñas con estrellas de 0,5 a 5 (se guardan en medias estrellas, de 1 a 10)
-- y un texto opcional. Una por usuario y juego, que se puede cambiar
CREATE TABLE resena (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id   BIGINT NOT NULL,
    producto_id  BIGINT NOT NULL,
    puntuacion   TINYINT NOT NULL CHECK (puntuacion BETWEEN 1 AND 10),
    texto        VARCHAR(2000),
    fecha        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (usuario_id, producto_id),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id)
);
