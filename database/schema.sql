-- Game Trader · Esquema de la base de datos
-- Game Trader · Esquema de la base de datos
DROP DATABASE IF EXISTS game_trader;
CREATE DATABASE game_trader CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE game_trader;

-- Usuarios de la app y administradores
CREATE TABLE usuario (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre          VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    ciudad          VARCHAR(100),
    rol             ENUM('USUARIO', 'ADMIN') NOT NULL DEFAULT 'USUARIO',
    bloqueado       BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_registro  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Consolas y sistemas: NES, Mega Drive, PlayStation...
CREATE TABLE plataforma (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre      VARCHAR(80) NOT NULL UNIQUE,
    fabricante  VARCHAR(80) NOT NULL,
    anio        SMALLINT
);

-- Lo que se vende, independientemente de quién lo venda
CREATE TABLE producto (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    titulo         VARCHAR(150) NOT NULL,
    tipo           ENUM('CONSOLA', 'JUEGO', 'ACCESORIO') NOT NULL,
    plataforma_id  BIGINT NOT NULL,
    FOREIGN KEY (plataforma_id) REFERENCES plataforma(id)
);

-- Un usuario vende un producto concreto, con su precio y su estado
CREATE TABLE anuncio (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    vendedor_id          BIGINT NOT NULL,
    producto_id          BIGINT NOT NULL,
    descripcion          TEXT,
    precio               DECIMAL(8,2) NOT NULL CHECK (precio > 0),
    estado_conservacion  ENUM('SIN_ABRIR', 'COMO_NUEVO', 'MUY_BUENO', 'BUENO', 'ACEPTABLE', 'PARA_PIEZAS') NOT NULL,
    incluye_caja         BOOLEAN NOT NULL DEFAULT FALSE,
    incluye_manual       BOOLEAN NOT NULL DEFAULT FALSE,
    estado               ENUM('DISPONIBLE', 'RESERVADO', 'VENDIDO', 'RETIRADO') NOT NULL DEFAULT 'DISPONIBLE',
    fecha_publicacion    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_venta          DATETIME,
    FOREIGN KEY (vendedor_id) REFERENCES usuario(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id)
);

-- Fotos de cada anuncio (máximo 5, controlado por la API)
CREATE TABLE imagen_anuncio (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    anuncio_id  BIGINT NOT NULL,
    ruta        VARCHAR(255) NOT NULL,
    orden       TINYINT NOT NULL,
    UNIQUE (anuncio_id, orden),
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE CASCADE
);

-- Ofertas de compra sobre un anuncio
CREATE TABLE oferta (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    anuncio_id    BIGINT NOT NULL,
    comprador_id  BIGINT NOT NULL,
    importe       DECIMAL(8,2) NOT NULL CHECK (importe > 0),
    estado        ENUM('PENDIENTE', 'ACEPTADA', 'RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
    fecha         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE CASCADE,
    FOREIGN KEY (comprador_id) REFERENCES usuario(id)
);