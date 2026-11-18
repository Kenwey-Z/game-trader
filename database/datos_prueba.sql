-- Game Trader · Datos de prueba
-- Ejecutar DESPUÉS de schema.sql y de plataformas.sql
-- Todos los usuarios tienen la contraseña: 1234
-- Las fotos no están aquí: las añade restaurar-demo.ps1 a partir de los archivos de fotos-demo/
USE game_trader;

INSERT INTO usuario (id, nombre, nombre_usuario, email, contrasena_hash, ciudad, rol) VALUES
(1, 'Administrador', 'admin', 'admin@gametrader.com', '$2a$10$ZBCM9ZOk7WDznkaFnCGnPuJDd9yZZ0uH2uP21HWl4ea4FIKBhbhRa', 'A Coruña', 'ADMIN'),
(2, 'Laura Pérez', 'laura', 'laura@test.com', '$2a$10$ZBCM9ZOk7WDznkaFnCGnPuJDd9yZZ0uH2uP21HWl4ea4FIKBhbhRa', 'A Coruña', 'USUARIO'),
(3, 'Marcos Rey', 'marcos', 'marcos@test.com', '$2a$10$ZBCM9ZOk7WDznkaFnCGnPuJDd9yZZ0uH2uP21HWl4ea4FIKBhbhRa', 'Santiago de Compostela', 'USUARIO'),
(4, 'Sara Gómez', 'sara', 'sara@test.com', '$2a$10$ZBCM9ZOk7WDznkaFnCGnPuJDd9yZZ0uH2uP21HWl4ea4FIKBhbhRa', 'Vigo', 'USUARIO');

INSERT INTO producto (id, titulo, tipo, plataforma_id) VALUES
(1, 'The Legend of Zelda: Ocarina of Time', 'JUEGO', 3),
(2, 'Super Mario World', 'JUEGO', 2),
(3, 'Game Boy Color', 'CONSOLA', 4),
(4, 'Final Fantasy VII', 'JUEGO', 6),
(5, 'Sonic the Hedgehog 2', 'JUEGO', 5),
(6, 'Nintendo 64', 'CONSOLA', 3),
(7, 'Pokémon Edición Oro', 'JUEGO', 4),
(8, 'Mando DualShock', 'ACCESORIO', 6),
(9, 'Super Mario Bros. 3', 'JUEGO', 1),
(10, 'Super Nintendo', 'CONSOLA', 2),
(11, 'The Legend of Zelda: A Link to the Past', 'JUEGO', 2),
(12, 'Mega Drive', 'CONSOLA', 5),
(13, 'Metal Gear Solid', 'JUEGO', 6),
(14, 'Pokémon Edición Roja', 'JUEGO', 4),
(15, 'Super Mario 64', 'JUEGO', 3),
(16, 'Street Fighter II', 'JUEGO', 2),
(17, 'PlayStation', 'CONSOLA', 6),
(18, 'Crash Bandicoot', 'JUEGO', 6),
(19, 'Zapper', 'ACCESORIO', 1),
(20, 'Donkey Kong Country', 'JUEGO', 2),
(21, 'Mando de Nintendo 64', 'ACCESORIO', 3),
(22, 'PlayStation 2', 'CONSOLA', 24),
(23, 'Nintendo DS', 'CONSOLA', 11),
(24, 'Chrono Trigger', 'JUEGO', 2),
(25, 'Castlevania: Symphony of the Night', 'JUEGO', 6),
(26, 'EarthBound', 'JUEGO', 2);

INSERT INTO anuncio (id, vendedor_id, producto_id, descripcion, precio, conservacion,
                     incluye_caja, incluye_manual, estado, fecha_publicacion, fecha_venta) VALUES
(1, 2, 1, 'Cartucho original, funciona perfectamente. Manual en buen estado.', 45.00, 'MUY_BUENO', FALSE, TRUE, 'DISPONIBLE', '2026-10-20 10:15:00', NULL),
(2, 3, 2, 'Completo con caja y manual, casi sin uso.', 60.00, 'COMO_NUEVO', TRUE, TRUE, 'DISPONIBLE', '2026-10-22 18:40:00', NULL),
(3, 4, 3, 'Consola de color morado. Algún arañazo en la carcasa.', 70.00, 'BUENO', FALSE, FALSE, 'DISPONIBLE', '2026-10-25 12:00:00', NULL),
(4, 3, 4, 'Edición PAL española, 3 discos. La caja tiene una grieta.', 35.00, 'ACEPTABLE', TRUE, TRUE, 'RESERVADO', '2026-10-26 09:30:00', NULL),
(5, 2, 5, 'Con caja original, sin manual.', 25.00, 'MUY_BUENO', TRUE, FALSE, 'DISPONIBLE', '2026-10-28 20:05:00', NULL),
(6, 4, 6, 'No enciende. Para piezas o para reparar.', 30.00, 'PARA_PIEZAS', FALSE, FALSE, 'DISPONIBLE', '2026-11-01 11:20:00', NULL),
(7, 4, 7, 'Precintado de fábrica.', 120.00, 'SIN_ABRIR', TRUE, TRUE, 'DISPONIBLE', '2026-11-03 17:45:00', NULL),
(8, 2, 8, 'Mando original gris, funciona bien.', 18.00, 'BUENO', FALSE, FALSE, 'VENDIDO', '2026-10-18 16:00:00', '2026-11-02 19:30:00'),
(9, 3, 9, 'Cartucho suelto PAL. Probado, guarda bien las partidas.', 22.00, 'BUENO', FALSE, FALSE, 'DISPONIBLE', '2026-11-04 09:50:00', NULL),
(10, 4, 15, 'Completo, con caja de cartón en muy buen estado.', 38.00, 'MUY_BUENO', TRUE, TRUE, 'DISPONIBLE', '2026-11-06 13:25:00', NULL),
(11, 2, 16, 'Cartucho con manual. La etiqueta tiene una pequeña marca.', 28.00, 'BUENO', FALSE, TRUE, 'DISPONIBLE', '2026-11-07 18:00:00', NULL),
(12, 3, 17, 'Modelo gris con un mando y todos los cables. Lee bien los discos.', 55.00, 'BUENO', FALSE, FALSE, 'DISPONIBLE', '2026-11-08 11:10:00', NULL),
(13, 2, 18, 'Disco sin arañazos. Falta el manual.', 20.00, 'ACEPTABLE', TRUE, FALSE, 'RESERVADO', '2026-11-02 20:30:00', NULL),
(14, 4, 19, 'Pistola original para jugar a Duck Hunt.', 15.00, 'MUY_BUENO', FALSE, FALSE, 'DISPONIBLE', '2026-11-09 16:40:00', NULL),
(15, 3, 12, 'Con caja y dos mandos. Ya no la vendo.', 65.00, 'MUY_BUENO', TRUE, TRUE, 'RETIRADO', '2026-10-15 10:00:00', NULL),
(16, 4, 20, 'Como nuevo, de una colección.', 30.00, 'COMO_NUEVO', TRUE, TRUE, 'VENDIDO', '2026-10-10 12:00:00', '2026-10-30 17:15:00'),
(17, 2, 21, 'Mando gris original. El joystick va suave.', 12.00, 'BUENO', FALSE, FALSE, 'DISPONIBLE', '2026-11-10 19:45:00', NULL),
(18, 3, 22, 'Modelo Slim negro con un mando y la tarjeta de memoria.', 60.00, 'MUY_BUENO', FALSE, FALSE, 'DISPONIBLE', '2026-11-10 21:00:00', NULL),
(19, 4, 23, 'DS Lite blanca, la pantalla de abajo sin rayas. Con cargador.', 45.00, 'BUENO', TRUE, FALSE, 'DISPONIBLE', '2026-11-11 09:15:00', NULL);

-- Modelo de las consolas a la venta (Fat, Slim, Lite...)
UPDATE anuncio a JOIN producto p ON p.id = a.producto_id
  JOIN modelo m ON m.plataforma_id = p.plataforma_id
  SET a.modelo_id = m.id
  WHERE (a.id, m.nombre) IN ((3, 'Original'), (6, 'Original'), (12, 'Original (Fat)'), (15, 'Model 1'), (18, 'Slim'), (19, 'Lite'));

INSERT INTO oferta (anuncio_id, comprador_id, importe, estado, fecha) VALUES
(1, 3, 40.00, 'PENDIENTE', '2026-11-05 13:25:00'),
(1, 4, 35.00, 'RECHAZADA', '2026-11-04 21:00:00'),
(4, 2, 32.00, 'ACEPTADA', '2026-11-06 10:45:00'),
(7, 3, 100.00, 'PENDIENTE', '2026-11-07 19:20:00'),
(8, 4, 15.00, 'ACEPTADA', '2026-11-02 18:00:00'),
(10, 2, 35.00, 'PENDIENTE', '2026-11-09 10:30:00'),
(12, 2, 50.00, 'PENDIENTE', '2026-11-10 12:00:00'),
(13, 4, 18.00, 'ACEPTADA', '2026-11-04 17:00:00'),
(13, 3, 15.00, 'RECHAZADA', '2026-11-03 22:10:00'),
(16, 2, 28.00, 'ACEPTADA', '2026-10-29 21:00:00');

-- Sara no acepta ofertas sobre su biblioteca (sirve para probar el interruptor)
UPDATE usuario SET acepta_ofertas_biblioteca = FALSE WHERE id = 4;

-- Objetos de las bibliotecas de los usuarios de prueba
INSERT INTO elemento_biblioteca (id, usuario_id, producto_id, conservacion, incluye_caja, incluye_manual, comentario, foto, fecha_alta) VALUES
(1, 2, 10, 'MUY_BUENO', TRUE, TRUE, 'La consola de mi infancia, con sus dos mandos.', NULL, '2026-09-01 10:00:00'),
(2, 2, 11, 'BUENO', TRUE, FALSE, NULL, NULL, '2026-09-03 18:30:00'),
(3, 2, 9, 'ACEPTABLE', FALSE, FALSE, 'Cartucho suelto, con la etiqueta algo gastada.', NULL, '2026-09-10 12:15:00'),
(4, 3, 12, 'BUENO', FALSE, TRUE, NULL, NULL, '2026-08-20 09:00:00'),
(5, 3, 13, 'COMO_NUEVO', TRUE, TRUE, 'Edición PAL con los dos discos.', NULL, '2026-08-25 21:40:00'),
(6, 4, 14, 'MUY_BUENO', TRUE, TRUE, 'Guardo también la guía oficial.', NULL, '2026-07-15 17:00:00'),
(7, 4, 3, 'BUENO', FALSE, FALSE, NULL, NULL, '2026-07-18 11:20:00');

-- Valoraciones de las bibliotecas
INSERT INTO valoracion_biblioteca (propietario_id, autor_id, puntuacion, comentario, fecha) VALUES
(2, 3, 5, 'Una colección de Super Nintendo impecable.', '2026-10-01 20:00:00'),
(2, 4, 4, NULL, '2026-10-03 12:30:00'),
(3, 2, 4, 'Muy buen estado todo.', '2026-10-05 19:10:00'),
(4, 2, 3, NULL, '2026-10-07 16:45:00');

-- Una oferta sobre un objeto de biblioteca: Sara ofrece por la Super Nintendo de Laura
INSERT INTO oferta (elemento_biblioteca_id, comprador_id, importe, estado, fecha) VALUES
(1, 4, 90.00, 'PENDIENTE', '2026-11-08 18:00:00');

-- Amistades: Laura y Marcos son amigos, y Sara le ha enviado una solicitud a Laura
INSERT INTO amistad (solicitante_id, destinatario_id, estado, fecha) VALUES
(2, 3, 'ACEPTADA', '2026-10-02 18:00:00'),
(4, 2, 'PENDIENTE', '2026-11-09 20:15:00');

-- Conversaciones del chat. Las ofertas de la tabla oferta aparecen aquí como mensajes de tipo OFERTA
-- (los escribe el comprador) y OFERTA_ACEPTADA u OFERTA_RECHAZADA (los escribe el vendedor), con su oferta
-- enlazada. Los ids de oferta son los del orden en que se insertaron arriba (del 1 al 11)
INSERT INTO conversacion (id, usuario1_id, usuario2_id, fecha_ultimo_mensaje) VALUES
(1, 2, 3, '2026-11-10 12:00:00'),
(2, 2, 4, '2026-11-09 10:30:00'),
(3, 3, 4, '2026-11-07 19:20:00');

-- Laura y Marcos: el Crash que Marcos no consiguió, el Zelda, el Final Fantasy VII que Laura le compra a
-- Marcos y la última oferta de Laura por la PlayStation, todavía sin leer por Marcos
INSERT INTO mensaje (conversacion_id, autor_id, tipo, oferta_id, texto, fecha, leido) VALUES
(1, 3, 'OFERTA', 9, '15.00', '2026-11-03 22:10:00', TRUE),
(1, 2, 'OFERTA_RECHAZADA', 9, '15.00', '2026-11-04 18:00:00', TRUE),
(1, 3, 'TEXTO', NULL, 'Hola, Laura. ¿El Ocarina of Time funciona bien? ¿Guarda las partidas?', '2026-11-05 13:05:00', TRUE),
(1, 2, 'TEXTO', NULL, '¡Hola! Sí, lo probé la semana pasada y guarda sin problema.', '2026-11-05 13:12:00', TRUE),
(1, 3, 'TEXTO', NULL, 'Genial. Te hago una oferta.', '2026-11-05 13:24:00', TRUE),
(1, 3, 'OFERTA', 1, '40.00', '2026-11-05 13:25:00', TRUE),
(1, 2, 'OFERTA', 3, '32.00', '2026-11-06 10:45:00', TRUE),
(1, 3, 'OFERTA_ACEPTADA', 3, '32.00', '2026-11-06 12:00:00', TRUE),
(1, 3, 'TEXTO', NULL, '¡Hecho! ¿Te lo envío por correo o quedamos en Santiago?', '2026-11-06 12:01:00', TRUE),
(1, 2, 'TEXTO', NULL, 'Quedamos el sábado por la mañana, si te va bien.', '2026-11-06 12:30:00', TRUE),
(1, 2, 'OFERTA', 7, '50.00', '2026-11-10 12:00:00', FALSE);

-- Laura y Sara: varias compras entre ellas; la última oferta de Laura, sin leer por Sara
INSERT INTO mensaje (conversacion_id, autor_id, tipo, oferta_id, texto, fecha, leido) VALUES
(2, 2, 'OFERTA', 10, '28.00', '2026-10-29 21:00:00', TRUE),
(2, 4, 'OFERTA_ACEPTADA', 10, '28.00', '2026-10-30 10:00:00', TRUE),
(2, 4, 'OFERTA', 5, '15.00', '2026-11-02 18:00:00', TRUE),
(2, 2, 'OFERTA_ACEPTADA', 5, '15.00', '2026-11-02 19:00:00', TRUE),
(2, 4, 'OFERTA', 8, '18.00', '2026-11-04 17:00:00', TRUE),
(2, 2, 'OFERTA_ACEPTADA', 8, '18.00', '2026-11-04 18:00:00', TRUE),
(2, 4, 'OFERTA', 2, '35.00', '2026-11-04 21:00:00', TRUE),
(2, 2, 'OFERTA_RECHAZADA', 2, '35.00', '2026-11-05 09:00:00', TRUE),
(2, 4, 'OFERTA', 11, '90.00', '2026-11-08 18:00:00', TRUE),
(2, 2, 'OFERTA', 6, '35.00', '2026-11-09 10:30:00', FALSE);

-- Marcos y Sara: la oferta de Marcos por el Pokémon Oro, sin leer por Sara
INSERT INTO mensaje (conversacion_id, autor_id, tipo, oferta_id, texto, fecha, leido) VALUES
(3, 3, 'OFERTA', 4, '100.00', '2026-11-07 19:20:00', FALSE);

-- Juegos favoritos: objetos destacados en las bibliotecas
UPDATE elemento_biblioteca SET destacado = TRUE WHERE id IN (2, 3, 5, 6);

-- Reseñas de juegos (puntuación en medias estrellas: 10 son 5 estrellas y 7 son 3,5)
INSERT INTO resena (usuario_id, producto_id, puntuacion, texto, fecha) VALUES
(2, 11, 10, 'El mejor Zelda en 2D. La música del Mundo Oscuro sigue siendo increíble.', '2026-10-28 21:00:00'),
(2, 1, 9, 'Revolucionó los juegos en 3D. El templo del agua se me sigue atragantando.', '2026-11-02 18:30:00'),
(2, 18, 6, 'Divertido, aunque algunos saltos son injustos.', '2026-11-09 16:00:00'),
(3, 13, 10, 'Una historia de cine en una PlayStation. Imprescindible.', '2026-10-30 22:15:00'),
(3, 4, 8, 'Larguísimo y precioso, aunque los gráficos han envejecido.', '2026-11-04 20:00:00'),
(3, 2, 9, 'Plataformas perfectas: cada nivel tiene un secreto.', '2026-11-08 19:20:00'),
(4, 14, 9, 'Mi primer Pokémon. Lo he terminado tres veces.', '2026-11-01 17:45:00'),
(4, 20, 7, NULL, '2026-11-06 12:10:00');

-- Listas de deseos. Algunos juegos deseados están a la venta (Super Mario 64, Ocarina of Time, Street Fighter II)
INSERT INTO deseo (usuario_id, producto_id, fecha) VALUES
(2, 24, '2026-10-20 10:00:00'),
(2, 25, '2026-10-25 11:30:00'),
(3, 15, '2026-11-01 09:00:00'),
(3, 26, '2026-11-03 18:00:00'),
(4, 1, '2026-11-05 20:45:00'),
(4, 16, '2026-11-07 13:15:00');

-- Favoritos. Marcos guardó el Mario de Laura cuando costaba 50 €: en la demo se ve "Bajó de 50,00 € a 45,00 €"
INSERT INTO favorito (usuario_id, anuncio_id, precio_guardado, fecha) VALUES
(3, 1, 50.00, '2026-10-21 09:30:00'),
(2, 3, 70.00, '2026-10-26 17:00:00'),
(4, 2, 60.00, '2026-10-23 21:10:00');

-- "Me gusta" de las reseñas (las reseñas tienen los id 1 a 8, en el orden en que se insertan arriba)
INSERT INTO me_gusta_resena (usuario_id, resena_id, fecha) VALUES
(3, 1, '2026-10-29 09:00:00'),
(4, 1, '2026-10-29 12:30:00'),
(2, 4, '2026-10-31 10:00:00'),
(4, 4, '2026-10-31 18:00:00'),
(2, 6, '2026-11-08 21:00:00'),
(3, 7, '2026-11-02 08:15:00');

-- Comentarios de las reseñas
INSERT INTO comentario_resena (resena_id, usuario_id, texto, fecha) VALUES
(1, 3, 'Totalmente de acuerdo, la banda sonora es una pasada.', '2026-10-29 09:05:00'),
(1, 2, '¡Gracias! Tengo que volver a jugarlo este invierno.', '2026-10-29 10:40:00'),
(4, 2, 'Lo tengo pendiente desde hace años. ¿Merece la pena la versión PAL?', '2026-10-31 10:02:00'),
(4, 3, 'Sí, la traducción al castellano está bien. Te lo recomiendo.', '2026-10-31 11:20:00'),
(6, 4, '¿Cuántas salidas secretas encontraste?', '2026-11-08 22:00:00');
