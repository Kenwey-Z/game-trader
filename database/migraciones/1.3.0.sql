-- Pasa una base de datos de la versión 1.2.0 a la 1.3.0 sin perder datos. Solo hace falta en un servidor que ya
-- tenga datos de la 1.2.0; una base de datos nueva se crea directamente con schema.sql.
-- Uso (PowerShell): Get-Content migraciones\1.3.0.sql -Encoding UTF8 | mysql -u root -p -P 3307 --default-character-set=utf8mb4
-- Antes, una copia de seguridad: exportar-datos.ps1
USE game_trader;

-- ---------- Usuarios: @usuario, foto y confirmación del email ----------
ALTER TABLE usuario
    ADD COLUMN nombre_usuario VARCHAR(30) NULL AFTER nombre,
    ADD COLUMN foto VARCHAR(255) AFTER ciudad,
    ADD COLUMN email_confirmado BOOLEAN NOT NULL DEFAULT TRUE AFTER bloqueado,
    ADD COLUMN email_pendiente VARCHAR(150) AFTER email_confirmado,
    ADD COLUMN codigo_confirmacion VARCHAR(255) AFTER email_pendiente,
    ADD COLUMN codigo_caduca DATETIME AFTER codigo_confirmacion,
    ADD COLUMN intentos_codigo TINYINT NOT NULL DEFAULT 0 AFTER codigo_caduca;

-- ---------- Usuarios: sanciones por tiempo (sin entrar o sin publicar) ----------
ALTER TABLE usuario
    ADD COLUMN bloqueado_hasta       DATETIME,
    ADD COLUMN motivo_bloqueo        VARCHAR(500),
    ADD COLUMN sin_publicar          BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN sin_publicar_hasta    DATETIME,
    ADD COLUMN motivo_sin_publicar   VARCHAR(500);

-- A los usuarios que ya existían se les da un @usuario a partir de su email (solo letras, números, punto y guion
-- bajo, en minúsculas). Si sale repetido o demasiado corto, "usuario" y su id. Luego lo pueden cambiar en la app
UPDATE usuario
SET nombre_usuario = LEFT(LOWER(REGEXP_REPLACE(SUBSTRING_INDEX(email, '@', 1), '[^A-Za-z0-9._]', '')), 30);
UPDATE usuario u
JOIN (SELECT nombre_usuario FROM usuario GROUP BY nombre_usuario HAVING COUNT(*) > 1) repetidos
  ON repetidos.nombre_usuario = u.nombre_usuario
SET u.nombre_usuario = CONCAT('usuario', u.id);
UPDATE usuario SET nombre_usuario = CONCAT('usuario', id) WHERE CHAR_LENGTH(nombre_usuario) < 3;
ALTER TABLE usuario
    MODIFY nombre_usuario VARCHAR(30) NOT NULL,
    ADD UNIQUE (nombre_usuario);

-- ---------- Ofertas: contraofertas y reservas canceladas ----------
ALTER TABLE oferta
    ADD COLUMN contraoferta DECIMAL(8,2) CHECK (contraoferta > 0) AFTER importe,
    MODIFY estado ENUM('PENDIENTE', 'CONTRAOFERTA', 'ACEPTADA', 'RECHAZADA', 'CANCELADA') NOT NULL DEFAULT 'PENDIENTE',
    ADD COLUMN motivo_cancelacion VARCHAR(300) AFTER estado;

-- ---------- Mensajes: avisos de oferta en el chat ----------
ALTER TABLE mensaje
    ADD COLUMN tipo ENUM('TEXTO', 'OFERTA', 'CONTRAOFERTA', 'OFERTA_ACEPTADA', 'OFERTA_RECHAZADA', 'OFERTA_CANCELADA')
        NOT NULL DEFAULT 'TEXTO' AFTER autor_id,
    ADD COLUMN oferta_id BIGINT AFTER tipo,
    ADD FOREIGN KEY (oferta_id) REFERENCES oferta(id) ON DELETE SET NULL;

-- ---------- Tablas nuevas: avisos y reportes ----------
CREATE TABLE aviso (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id   BIGINT NOT NULL,
    tipo         ENUM('RESERVA_CANCELADA', 'DESEO_EN_VENTA', 'REPORTE_RESUELTO', 'REPORTE_DESCARTADO',
                      'ANUNCIO_RETIRADO', 'ANUNCIO_BORRADO', 'SIN_PUBLICAR') NOT NULL,
    titulo       VARCHAR(150) NOT NULL,
    detalle      VARCHAR(1000),
    anuncio_id   BIGINT,
    leido        BOOLEAN NOT NULL DEFAULT FALSE,
    fecha        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_aviso_usuario (usuario_id, leido),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE,
    FOREIGN KEY (anuncio_id) REFERENCES anuncio(id) ON DELETE SET NULL
);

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
                      'BORRAR_ANUNCIO', 'CERRAR_TICKET') NOT NULL,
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
