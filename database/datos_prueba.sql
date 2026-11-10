-- Game Trader · Datos de prueba
-- Ejecutar DESPUÉS de schema.sql
-- Todos los usuarios tienen la contraseña: 1234
USE game_trader;

INSERT INTO usuario (id, nombre, email, contrasena_hash, ciudad, rol) VALUES
(1, 'Administrador', 'admin@gametrader.com', '$2a$10$ZBCM9ZOk7WDznkaFnCGnPuJDd9yZZ0uH2uP21HWl4ea4FIKBhbhRa', 'A Coruña', 'ADMIN'),
(2, 'Laura Pérez', 'laura@test.com', '$2a$10$ZBCM9ZOk7WDznkaFnCGnPuJDd9yZZ0uH2uP21HWl4ea4FIKBhbhRa', 'A Coruña', 'USUARIO'),
(3, 'Marcos Rey', 'marcos@test.com', '$2a$10$ZBCM9ZOk7WDznkaFnCGnPuJDd9yZZ0uH2uP21HWl4ea4FIKBhbhRa', 'Santiago de Compostela', 'USUARIO'),
(4, 'Sara Gómez', 'sara@test.com', '$2a$10$ZBCM9ZOk7WDznkaFnCGnPuJDd9yZZ0uH2uP21HWl4ea4FIKBhbhRa', 'Vigo', 'USUARIO');

INSERT INTO plataforma (id, nombre, fabricante, anio_lanzamiento) VALUES
(1, 'NES', 'Nintendo', 1983),
(2, 'Super Nintendo', 'Nintendo', 1990),
(3, 'Nintendo 64', 'Nintendo', 1996),
(4, 'Game Boy Color', 'Nintendo', 1998),
(5, 'Mega Drive', 'Sega', 1988),
(6, 'PlayStation', 'Sony', 1994);

INSERT INTO producto (id, titulo, tipo, plataforma_id) VALUES
(1, 'The Legend of Zelda: Ocarina of Time', 'JUEGO', 3),
(2, 'Super Mario World', 'JUEGO', 2),
(3, 'Game Boy Color', 'CONSOLA', 4),
(4, 'Final Fantasy VII', 'JUEGO', 6),
(5, 'Sonic the Hedgehog 2', 'JUEGO', 5),
(6, 'Nintendo 64', 'CONSOLA', 3),
(7, 'Pokémon Edición Oro', 'JUEGO', 4),
(8, 'Mando DualShock', 'ACCESORIO', 6),
(9, 'Super Mario Bros. 3', 'JUEGO', 1);

INSERT INTO anuncio (id, vendedor_id, producto_id, descripcion, precio, conservacion,
                     incluye_caja, incluye_manual, estado, fecha_publicacion, fecha_venta) VALUES
(1, 2, 1, 'Cartucho original, funciona perfectamente. Manual en buen estado.', 45.00, 'MUY_BUENO', FALSE, TRUE, 'DISPONIBLE', '2026-10-20 10:15:00', NULL),
(2, 3, 2, 'Completo con caja y manual, casi sin uso.', 60.00, 'COMO_NUEVO', TRUE, TRUE, 'DISPONIBLE', '2026-10-22 18:40:00', NULL),
(3, 4, 3, 'Consola de color morado. Algún arañazo en la carcasa.', 70.00, 'BUENO', FALSE, FALSE, 'DISPONIBLE', '2026-10-25 12:00:00', NULL),
(4, 3, 4, 'Edición PAL española, 3 discos. La caja tiene una grieta.', 35.00, 'ACEPTABLE', TRUE, TRUE, 'RESERVADO', '2026-10-26 09:30:00', NULL),
(5, 2, 5, 'Con caja original, sin manual.', 25.00, 'MUY_BUENO', TRUE, FALSE, 'DISPONIBLE', '2026-10-28 20:05:00', NULL),
(6, 4, 6, 'No enciende. Para piezas o para reparar.', 30.00, 'PARA_PIEZAS', FALSE, FALSE, 'DISPONIBLE', '2026-11-01 11:20:00', NULL),
(7, 4, 7, 'Precintado de fábrica.', 120.00, 'SIN_ABRIR', TRUE, TRUE, 'DISPONIBLE', '2026-11-03 17:45:00', NULL),
(8, 2, 8, 'Mando original gris, funciona bien.', 18.00, 'BUENO', FALSE, FALSE, 'VENDIDO', '2026-10-18 16:00:00', '2026-11-02 19:30:00');

INSERT INTO oferta (anuncio_id, comprador_id, importe, estado, fecha) VALUES
(1, 3, 40.00, 'PENDIENTE', '2026-11-05 13:10:00'),
(1, 4, 35.00, 'RECHAZADA', '2026-11-04 21:00:00'),
(4, 2, 32.00, 'ACEPTADA', '2026-11-06 10:45:00'),
(7, 3, 100.00, 'PENDIENTE', '2026-11-07 19:20:00'),
(8, 4, 15.00, 'ACEPTADA', '2026-11-02 18:00:00');

-- Sara no acepta ofertas sobre su biblioteca (sirve para probar el interruptor)
UPDATE usuario SET acepta_ofertas_biblioteca = FALSE WHERE id = 4;

-- Productos que solo están en bibliotecas, sin anuncio
INSERT INTO producto (id, titulo, tipo, plataforma_id) VALUES
(10, 'Super Nintendo', 'CONSOLA', 2),
(11, 'The Legend of Zelda: A Link to the Past', 'JUEGO', 2),
(12, 'Mega Drive', 'CONSOLA', 5),
(13, 'Metal Gear Solid', 'JUEGO', 6),
(14, 'Pokémon Edición Roja', 'JUEGO', 4),
(15, 'Game Boy Color', 'CONSOLA', 4);

-- Objetos de las bibliotecas de los usuarios de prueba
INSERT INTO elemento_biblioteca (id, usuario_id, producto_id, conservacion, incluye_caja, incluye_manual, comentario, foto, fecha_alta) VALUES
(1, 2, 10, 'MUY_BUENO', TRUE, TRUE, 'La consola de mi infancia, con sus dos mandos.', NULL, '2026-09-01 10:00:00'),
(2, 2, 11, 'BUENO', TRUE, FALSE, NULL, NULL, '2026-09-03 18:30:00'),
(3, 2, 9, 'ACEPTABLE', FALSE, FALSE, 'Cartucho suelto, con la etiqueta algo gastada.', NULL, '2026-09-10 12:15:00'),
(4, 3, 12, 'BUENO', FALSE, TRUE, NULL, NULL, '2026-08-20 09:00:00'),
(5, 3, 13, 'COMO_NUEVO', TRUE, TRUE, 'Edición PAL con los dos discos.', NULL, '2026-08-25 21:40:00'),
(6, 4, 14, 'MUY_BUENO', TRUE, TRUE, 'Guardo también la guía oficial.', NULL, '2026-07-15 17:00:00'),
(7, 4, 15, 'BUENO', FALSE, FALSE, NULL, NULL, '2026-07-18 11:20:00');

-- Valoraciones de las bibliotecas
INSERT INTO valoracion_biblioteca (propietario_id, autor_id, puntuacion, comentario, fecha) VALUES
(2, 3, 5, 'Una colección de Super Nintendo impecable.', '2026-10-01 20:00:00'),
(2, 4, 4, NULL, '2026-10-03 12:30:00'),
(3, 2, 4, 'Muy buen estado todo.', '2026-10-05 19:10:00'),
(4, 2, 3, NULL, '2026-10-07 16:45:00');

-- Una oferta sobre un objeto de biblioteca: Sara ofrece por la Super Nintendo de Laura
INSERT INTO oferta (elemento_biblioteca_id, comprador_id, importe, estado, fecha) VALUES
(1, 4, 90.00, 'PENDIENTE', '2026-11-08 18:00:00');

-- Perfiles personalizados
UPDATE usuario SET biografia = 'Coleccionista de Nintendo desde los 90. Busco juegos completos con caja y manual.' WHERE id = 2;
UPDATE usuario SET biografia = 'Fan de Sega y PlayStation. Siempre dispuesto a un buen intercambio.' WHERE id = 3;
UPDATE usuario SET biografia = 'Portátiles y Pokémon. Si es de Game Boy, me interesa.' WHERE id = 4;

-- Juegos favoritos (hasta 4 por usuario)
INSERT INTO juego_favorito (usuario_id, producto_id, posicion) VALUES
(2, 1, 1), (2, 11, 2), (2, 2, 3), (2, 9, 4),
(3, 13, 1), (3, 4, 2), (3, 5, 3),
(4, 7, 1), (4, 14, 2);

-- Diario de juegos: reseñas con estrellas (puntuación en medias estrellas: 9 = 4,5 estrellas)
INSERT INTO resena (usuario_id, producto_id, puntuacion, texto, fecha) VALUES
(2, 1, 10, 'El mejor juego de la historia. La primera vez que entras en Hyrule no se olvida.', '2026-10-02 21:00:00'),
(2, 11, 9, 'Imprescindible en Super Nintendo. La mazmorra del agua se hace larga.', '2026-10-10 19:30:00'),
(2, 9, 8, NULL, '2026-10-15 18:00:00'),
(3, 13, 10, 'Kojima en estado puro. La pelea con Psycho Mantis sigue sorprendiendo.', '2026-09-20 22:15:00'),
(3, 4, 9, 'Una historia enorme. El sistema de materia engancha.', '2026-09-28 20:00:00'),
(4, 7, 9, 'El mundo de Johto y luego Kanto otra vez. Una barbaridad de contenido.', '2026-10-12 17:40:00'),
(4, 1, 7, 'Muy bueno, aunque me cuesta volver a sus controles.', '2026-10-20 16:00:00');
