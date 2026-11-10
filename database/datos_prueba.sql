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
