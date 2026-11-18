-- Pasa una base de datos de la versión 1.3.1 a la 1.4.0 sin perder datos: el catálogo de juegos físicos.
-- Solo hace falta en un servidor que ya tenga datos de la 1.3.1; una base de datos nueva se crea con schema.sql.
-- El catálogo se queda vacío: lo rellena el importador de la app de gestión (ver admin/README.md).
-- Uso (PowerShell): Get-Content migraciones\1.4.0.sql -Encoding UTF8 | mysql -u root -p -P 3307 --default-character-set=utf8mb4
-- Antes, una copia de seguridad: exportar-datos.ps1
USE game_trader;

-- ---------- Catálogo de juegos y sus carátulas ----------
CREATE TABLE IF NOT EXISTS juego_catalogo (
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

CREATE TABLE IF NOT EXISTS caratula_juego (
    juego_id  BIGINT PRIMARY KEY,
    imagen    MEDIUMBLOB NOT NULL,
    FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE CASCADE
);

-- ---------- Anuncios, biblioteca y deseos pueden enlazar un juego del catálogo ----------
ALTER TABLE anuncio
    ADD COLUMN juego_id BIGINT AFTER modelo_id,
    ADD FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE SET NULL;

ALTER TABLE elemento_biblioteca
    ADD COLUMN juego_id BIGINT AFTER producto_id,
    ADD FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE SET NULL;

ALTER TABLE deseo
    ADD COLUMN juego_id BIGINT AFTER producto_id,
    ADD FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE SET NULL;
