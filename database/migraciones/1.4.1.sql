-- Pasa una base de datos de la versión 1.4.0 a la 1.4.1 sin perder datos: portadas que suben los usuarios (y que
-- valida un administrador) y reseñas enlazadas al catálogo.
-- Uso (PowerShell): Get-Content migraciones\1.4.1.sql -Encoding UTF8 | mysql -u root -p -P 3307 --default-character-set=utf8mb4
-- Antes, una copia de seguridad: exportar-datos.ps1
USE game_trader;

-- ---------- Portadas propuestas por los usuarios ----------
CREATE TABLE IF NOT EXISTS caratula_propuesta (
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

-- ---------- Las reseñas pueden enlazar un juego del catálogo ----------
ALTER TABLE resena
    ADD COLUMN juego_id BIGINT AFTER producto_id,
    ADD FOREIGN KEY (juego_id) REFERENCES juego_catalogo(id) ON DELETE SET NULL;

-- ---------- Avisos y registro de moderación de las portadas ----------
ALTER TABLE aviso
    MODIFY COLUMN tipo ENUM('RESERVA_CANCELADA', 'DESEO_EN_VENTA', 'REPORTE_RESUELTO', 'REPORTE_DESCARTADO',
                            'ANUNCIO_RETIRADO', 'ANUNCIO_BORRADO', 'SIN_PUBLICAR', 'PRECIO_FAVORITO',
                            'CARATULA_APROBADA', 'CARATULA_RECHAZADA') NOT NULL;

ALTER TABLE registro_moderacion
    MODIFY COLUMN accion ENUM('BLOQUEAR_USUARIO', 'DESBLOQUEAR_USUARIO', 'LIMITAR_PUBLICAR', 'PERMITIR_PUBLICAR',
                              'RETIRAR_ANUNCIO', 'BORRAR_ANUNCIO', 'CERRAR_TICKET', 'APROBAR_CARATULA',
                              'RECHAZAR_CARATULA', 'SUSTITUIR_CARATULA') NOT NULL;
