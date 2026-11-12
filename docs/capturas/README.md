# Capturas de la versión 1.1

Pantallas principales de la app, para la memoria y para demostrar el diseño adaptable. Cada archivo se llama `<pantalla>-<idioma>-<tema>-<dispositivo>.png`.

| Combinación | Idioma | Tema | Dispositivo |
| --- | --- | --- | --- |
| `*-es-claro-movil.png` | Castellano | Claro | Móvil (1080 × 2400, 411 dp de ancho) |
| `*-gl-oscuro-movil.png` | Gallego | Oscuro | Móvil |
| `*-es-claro-tablet.png` | Castellano | Claro | Tablet (1600 × 2560, 800 dp de ancho) |

| Pantalla | Qué se ve |
| --- | --- |
| `inicio` | Catálogo en cuadrícula: dos columnas en el móvil y más en la tablet |
| `filtros` | Hoja de filtros con desplegables: plataforma, modelo, tipo, conservación y precio |
| `filtros-plataformas` | El desplegable de plataformas, con el fabricante de cada una |
| `detalle` | Detalle de un anuncio. En la tablet, a dos columnas |
| `bibliotecas` | "Descubrir bibliotecas", con las mejor valoradas primero |
| `perfil-publico` | Perfil público tal y como era en la versión 1.0, con la biblioteca dentro del perfil |
| `favoritos` | Anuncios guardados en el móvil |
| `vender` | Formulario de publicar un anuncio |
| `buzon` | Ofertas recibidas, con su origen (anuncio o biblioteca) y su estado |
| `perfil` | Perfil propio con "Mis anuncios" |
| `mi-biblioteca` | Biblioteca personal |
| `ajustes` | Tema, idioma, interruptor de la biblioteca y la sección "Avanzado" con la conexión |
| `mensajes` | Pestaña "Mensajes" del Buzón: las conversaciones, con los mensajes sin leer |
| `chat` | Una conversación del chat |
| `amigos` | Mis amigos y las solicitudes de amistad |
| `perfil-publico-amistad` | Perfil público de una amiga, con los botones de amistad y "Enviar mensaje", y los botones de su biblioteca, sus reseñas y su lista de deseos |
| `feed-resenas` | Pestaña "Reseñas" de Inicio: las últimas reseñas, de todos o de mis amigos |
| `biblioteca-favoritos` | Biblioteca de otro usuario en su propia pantalla, con sus juegos favoritos destacados |
| `deseos` | Mi lista de deseos, con los anuncios a la venta de cada juego |

Están hechas en el emulador, con la sesión de Laura y los datos de `database/datos_prueba.sql`. Mientras `database/fotos-demo/` no tenga fotos, los anuncios se ven con el marcador neutro: cuando las tenga, se restaura la demo (`database/restaurar-demo.ps1`) y se repiten.
