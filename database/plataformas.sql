-- Game Trader · Catálogo de plataformas y de sus modelos
-- Ejecutar DESPUÉS de schema.sql y ANTES de datos_prueba.sql
-- Son datos de referencia, no de prueba: la app los usa en los filtros y en los formularios.
-- Los ids 1 a 6 no se cambian, porque los usan los datos de prueba.
USE game_trader;

INSERT INTO plataforma (id, nombre, fabricante, anio_lanzamiento) VALUES
-- Nintendo
(1, 'NES', 'Nintendo', 1983),
(2, 'Super Nintendo', 'Nintendo', 1990),
(3, 'Nintendo 64', 'Nintendo', 1996),
(4, 'Game Boy Color', 'Nintendo', 1998),
(7, 'Game Boy', 'Nintendo', 1989),
(8, 'Game Boy Advance', 'Nintendo', 2001),
(9, 'Virtual Boy', 'Nintendo', 1995),
(10, 'GameCube', 'Nintendo', 2001),
(11, 'Nintendo DS', 'Nintendo', 2004),
(12, 'Wii', 'Nintendo', 2006),
(13, 'Nintendo 3DS', 'Nintendo', 2011),
(14, 'Wii U', 'Nintendo', 2012),
(15, 'Nintendo Switch', 'Nintendo', 2017),
(16, 'Nintendo Switch 2', 'Nintendo', 2025),
-- Sega
(5, 'Mega Drive', 'Sega', 1988),
(17, 'SG-1000', 'Sega', 1983),
(18, 'Master System', 'Sega', 1985),
(19, 'Game Gear', 'Sega', 1990),
(20, 'Mega-CD', 'Sega', 1991),
(21, '32X', 'Sega', 1994),
(22, 'Sega Saturn', 'Sega', 1994),
(23, 'Dreamcast', 'Sega', 1998),
-- Sony
(6, 'PlayStation', 'Sony', 1994),
(24, 'PlayStation 2', 'Sony', 2000),
(25, 'PlayStation 3', 'Sony', 2006),
(26, 'PlayStation 4', 'Sony', 2013),
(27, 'PlayStation 5', 'Sony', 2020),
(28, 'PSP', 'Sony', 2004),
(29, 'PS Vita', 'Sony', 2011),
-- Microsoft
(30, 'Xbox', 'Microsoft', 2001),
(31, 'Xbox 360', 'Microsoft', 2005),
(32, 'Xbox One', 'Microsoft', 2013),
(33, 'Xbox Series X|S', 'Microsoft', 2020),
-- Atari
(34, 'Atari 2600', 'Atari', 1977),
(35, 'Atari 7800', 'Atari', 1986),
(36, 'Atari Lynx', 'Atari', 1989),
(37, 'Atari Jaguar', 'Atari', 1993),
-- Otras consolas
(38, 'Neo Geo AES', 'SNK', 1990),
(39, 'Neo Geo CD', 'SNK', 1994),
(40, 'Neo Geo Pocket Color', 'SNK', 1999),
(41, 'PC Engine', 'NEC', 1987),
(42, '3DO', 'The 3DO Company', 1993),
(43, 'Philips CD-i', 'Philips', 1991),
(44, 'WonderSwan', 'Bandai', 1999),
(45, 'ColecoVision', 'Coleco', 1982),
(46, 'Intellivision', 'Mattel', 1979),
(47, 'Magnavox Odyssey', 'Magnavox', 1972),
-- Ordenadores clásicos
(48, 'ZX Spectrum', 'Sinclair', 1982),
(49, 'Amstrad CPC', 'Amstrad', 1984),
(50, 'Commodore 64', 'Commodore', 1982),
(51, 'Amiga', 'Commodore', 1985),
(52, 'MSX', 'Varios', 1983),
(53, 'PC', 'Varios', NULL),
-- Para lo que no está en la lista. La API la pone siempre la última
(99, 'Otra', 'Otra', NULL);

-- Modelos o versiones de cada consola: "Fat" es el modelo original, más grande, y "Slim" el
-- rediseño más pequeño. Solo se indican en los anuncios de consolas, y es opcional
INSERT INTO modelo (plataforma_id, nombre) VALUES
(1, 'Original (NES-001)'), (1, 'Top-loader (NES-101)'), (1, 'Classic Mini'),
(2, 'Original (SNS-001)'), (2, 'Mini (SNS-101)'), (2, 'Classic Mini'),
(3, 'Original'), (3, 'Edición de color'),
(4, 'Original'), (4, 'Edición especial'),
(7, 'Original (DMG)'), (7, 'Pocket'), (7, 'Light'),
(8, 'Original'), (8, 'SP'), (8, 'Micro'),
(10, 'Original (DOL-001)'), (10, 'Sin puerto digital (DOL-101)'),
(11, 'Original (Fat)'), (11, 'Lite'), (11, 'DSi'), (11, 'DSi XL'),
(12, 'Original (compatible con GameCube)'), (12, 'Family Edition'), (12, 'Mini'),
(13, 'Original'), (13, 'XL'), (13, '2DS'), (13, 'New 3DS'), (13, 'New 3DS XL'), (13, 'New 2DS XL'),
(14, 'Basic (8 GB)'), (14, 'Premium (32 GB)'),
(15, 'Original'), (15, 'Lite'), (15, 'OLED'),
(5, 'Model 1'), (5, 'Model 2'), (5, 'Model 3'), (5, 'Mega Drive Mini'),
(18, 'Master System'), (18, 'Master System II'),
(22, 'Model 1'), (22, 'Model 2'),
(6, 'Original (Fat)'), (6, 'PSone (Slim)'), (6, 'PlayStation Classic'),
(24, 'Fat'), (24, 'Slim'),
(25, 'Fat'), (25, 'Slim'), (25, 'Super Slim'),
(26, 'Original (Fat)'), (26, 'Slim'), (26, 'Pro'),
(27, 'Estándar (con lector)'), (27, 'Digital'), (27, 'Slim'), (27, 'Pro'),
(28, 'PSP-1000 (Fat)'), (28, 'PSP-2000 (Slim)'), (28, 'PSP-3000'), (28, 'PSP Go'), (28, 'PSP Street (E1000)'),
(29, 'PCH-1000 (OLED)'), (29, 'PCH-2000 (Slim)'),
(30, 'Original'), (30, 'Crystal'),
(31, 'Original (Fat)'), (31, 'S (Slim)'), (31, 'E'),
(32, 'Original'), (32, 'S'), (32, 'X'),
(33, 'Series X'), (33, 'Series S'),
(34, 'Heavy Sixer'), (34, 'Light Sixer'), (34, 'Atari 2600 Jr.'),
(41, 'PC Engine'), (41, 'TurboGrafx-16'), (41, 'CoreGrafx'), (41, 'Duo'), (41, 'GT'),
(48, '16K / 48K'), (48, '128K'), (48, '+2'), (48, '+3'),
(49, 'CPC 464'), (49, 'CPC 664'), (49, 'CPC 6128'),
(50, 'Original (breadbin)'), (50, 'C64C'),
(51, 'Amiga 500'), (51, 'Amiga 600'), (51, 'Amiga 1200');
