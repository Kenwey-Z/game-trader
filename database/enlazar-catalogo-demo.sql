-- Enlaza los juegos de los datos de prueba con su juego del catálogo (la región que se ve en la demo), para que los
-- anuncios, la biblioteca y la lista de deseos de la demo enseñen su región y su carátula. Hace falta que el catálogo
-- esté importado; lo ejecuta restaurar-demo.ps1. Un juego que no esté en el catálogo se queda sin enlazar.
-- Los títulos de la demo se escriben como en una tienda ("The Legend of Zelda: Ocarina of Time") y los del catálogo
-- como en No-Intro ("The Legend of Zelda - Ocarina of Time"): por eso el enlace va escrito a mano, producto a producto
USE game_trader;

CREATE TEMPORARY TABLE enlace_demo (
    producto_id  BIGINT PRIMARY KEY,
    titulo       VARCHAR(150) NOT NULL,
    region       VARCHAR(10) NOT NULL
);

INSERT INTO enlace_demo (producto_id, titulo, region) VALUES
(1,  'The Legend of Zelda - Ocarina of Time',    'PAL'),
(2,  'Super Mario World',                        'PAL'),
(4,  'Final Fantasy VII',                        'PAL'),
(5,  'Sonic The Hedgehog 2',                     'OTRA'),
(7,  'Pokemon - Edicion Oro',                    'PAL_ESP'),
(9,  'Super Mario Bros. 3',                      'PAL'),
(11, 'The Legend of Zelda - A Link to the Past', 'PAL'),
(13, 'Metal Gear Solid',                         'PAL'),
(14, 'Pokemon - Edicion Roja',                   'PAL_ESP'),
(15, 'Super Mario 64',                           'PAL'),
(16, 'Street Fighter II',                        'PAL'),
(18, 'Crash Bandicoot',                          'PAL'),
(20, 'Donkey Kong Country',                      'PAL'),
(24, 'Chrono Trigger',                           'NTSC_U'),
(25, 'Castlevania - Symphony of the Night',      'PAL'),
(26, 'EarthBound',                               'NTSC_U');

UPDATE anuncio a
    JOIN producto p ON p.id = a.producto_id
    JOIN enlace_demo e ON e.producto_id = p.id
    JOIN juego_catalogo j ON j.plataforma_id = p.plataforma_id AND j.titulo = e.titulo AND j.region = e.region
SET a.juego_id = j.id, a.region = j.region;

UPDATE elemento_biblioteca b
    JOIN producto p ON p.id = b.producto_id
    JOIN enlace_demo e ON e.producto_id = p.id
    JOIN juego_catalogo j ON j.plataforma_id = p.plataforma_id AND j.titulo = e.titulo AND j.region = e.region
SET b.juego_id = j.id, b.region = j.region;

UPDATE deseo d
    JOIN producto p ON p.id = d.producto_id
    JOIN enlace_demo e ON e.producto_id = p.id
    JOIN juego_catalogo j ON j.plataforma_id = p.plataforma_id AND j.titulo = e.titulo AND j.region = e.region
SET d.juego_id = j.id;

DROP TEMPORARY TABLE enlace_demo;
