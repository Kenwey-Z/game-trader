-- Pasa una base de datos de la versión 1.3.0 a la 1.3.1 sin perder datos: los favoritos pasan del móvil al servidor.
-- Solo hace falta en un servidor que ya tenga datos de la 1.3.0; una base de datos nueva se crea con schema.sql.
-- Uso (PowerShell): Get-Content migraciones\1.3.1.sql -Encoding UTF8 | mysql -u root -p -P 3307 --default-character-set=utf8mb4
-- Antes, una copia de seguridad: exportar-datos.ps1
USE game_trader;

-- ---------- Favoritos en el servidor, para verlos igual en el móvil y en el ordenador ----------
CREATE TABLE IF NOT EXISTS favorito (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id       BIGINT NOT NULL,
    anuncio_id       BIGINT NOT NULL,
    precio_guardado  DECIMAL(8,2) NOT NULL,
    fecha            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (usuario_id, anuncio_id),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE,
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE CASCADE
);

-- ---------- Aviso cuando un favorito cambia de precio ----------
ALTER TABLE aviso
    MODIFY COLUMN tipo ENUM('RESERVA_CANCELADA', 'DESEO_EN_VENTA', 'REPORTE_RESUELTO', 'REPORTE_DESCARTADO',
                            'ANUNCIO_RETIRADO', 'ANUNCIO_BORRADO', 'SIN_PUBLICAR', 'PRECIO_FAVORITO') NOT NULL;
