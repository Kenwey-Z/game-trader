# Capturas de la versión 1.0

Pantallas principales de la app, para la memoria y para demostrar el diseño adaptable. Cada archivo se llama `<pantalla>-<idioma>-<tema>-<dispositivo>.png`.

| Combinación | Idioma | Tema | Dispositivo |
| --- | --- | --- | --- |
| `*-es-claro-movil.png` | Castellano | Claro | Móvil (1080 × 2400, 411 dp de ancho) |
| `*-gl-oscuro-movil.png` | Gallego | Oscuro | Móvil |
| `*-es-claro-tablet.png` | Castellano | Claro | Tablet (1600 × 2560, 800 dp de ancho) |

| Pantalla | Qué se ve |
| --- | --- |
| `inicio` | Catálogo: una columna en el móvil y cuadrícula en la tablet |
| `filtros` | Hoja de filtros: plataforma, tipo, conservación y precio |
| `detalle` | Detalle de un anuncio. En la tablet, a dos columnas |
| `bibliotecas` | "Descubrir bibliotecas", con las mejor valoradas primero |
| `perfil-publico` | Perfil público: valoración, biblioteca, anuncios activos y valoraciones |
| `favoritos` | Anuncios guardados en el móvil |
| `vender` | Formulario de publicar un anuncio |
| `buzon` | Ofertas recibidas, con su origen (anuncio o biblioteca) y su estado |
| `perfil` | Perfil propio con "Mis anuncios" |
| `mi-biblioteca` | Biblioteca personal |
| `ajustes` | Tema, idioma, interruptor de la biblioteca y conexión |

Están hechas en el emulador, con la sesión de Laura y los datos de `database/datos_prueba.sql`. Mientras `database/fotos-demo/` no tenga fotos, los anuncios se ven con el marcador neutro: cuando las tenga, se restaura la demo (`database/restaurar-demo.ps1`) y se repiten.
