-- Pasa una base de datos de la versión 1.4.2 a la 1.4.3 sin perder datos: condiciones opcionales en la lista de deseos
-- (región, completitud mínima y precio máximo) y el aviso de que alguien tiene en su biblioteca algo que deseas.
-- Uso (PowerShell): Get-Content migraciones\1.4.3.sql -Encoding UTF8 | mysql -u root -p -P 3307 --default-character-set=utf8mb4
-- Antes, una copia de seguridad: exportar-datos.ps1
USE game_trader;

ALTER TABLE deseo
    ADD COLUMN region ENUM('PAL_ESP', 'PAL', 'NTSC_U', 'NTSC_J', 'OTRA') AFTER juego_id,
    ADD COLUMN completitud_minima ENUM('SUELTO', 'CON_CAJA', 'COMPLETO', 'PRECINTADO') AFTER region,
    ADD COLUMN precio_maximo DECIMAL(10, 2) AFTER completitud_minima;

ALTER TABLE aviso
    MODIFY COLUMN tipo ENUM('RESERVA_CANCELADA', 'DESEO_EN_VENTA', 'REPORTE_RESUELTO', 'REPORTE_DESCARTADO',
                            'ANUNCIO_RETIRADO', 'ANUNCIO_BORRADO', 'SIN_PUBLICAR', 'PRECIO_FAVORITO',
                            'CARATULA_APROBADA', 'CARATULA_RECHAZADA', 'DESEO_EN_BIBLIOTECA') NOT NULL;
