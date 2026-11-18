-- Pasa una base de datos de la versión 1.4.1 a la 1.4.2 sin perder datos: la ficha retro (región e insertos) en
-- anuncios y objetos de biblioteca.
-- Uso (PowerShell): Get-Content migraciones\1.4.2.sql -Encoding UTF8 | mysql -u root -p -P 3307 --default-character-set=utf8mb4
-- Antes, una copia de seguridad: exportar-datos.ps1
USE game_trader;

ALTER TABLE anuncio
    ADD COLUMN region ENUM('PAL_ESP', 'PAL', 'NTSC_U', 'NTSC_J', 'OTRA') AFTER juego_id,
    ADD COLUMN incluye_insertos BOOLEAN NOT NULL DEFAULT FALSE AFTER incluye_manual;

ALTER TABLE elemento_biblioteca
    ADD COLUMN region ENUM('PAL_ESP', 'PAL', 'NTSC_U', 'NTSC_J', 'OTRA') AFTER juego_id,
    ADD COLUMN incluye_insertos BOOLEAN NOT NULL DEFAULT FALSE AFTER incluye_manual;

-- Los anuncios y objetos que ya están enlazados con un juego del catálogo toman su región
UPDATE anuncio a JOIN juego_catalogo j ON j.id = a.juego_id SET a.region = j.region WHERE a.region IS NULL;
UPDATE elemento_biblioteca b JOIN juego_catalogo j ON j.id = b.juego_id SET b.region = j.region WHERE b.region IS NULL;
