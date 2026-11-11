# Changelog

Cambios de cada versión de Game Trader. Las fechas son las de la etiqueta en Git.

## [1.0.0] · Sin publicar

Primera versión completa: app para Android (y preparada para iOS), API REST y base de datos.

### Cuenta y perfil

- Registro e inicio de sesión contra la API, con validación en la app y en la API. El mismo mensaje si falla el email o la contraseña, y aviso de cuenta bloqueada.
- Sesión que se mantiene al cerrar la app. Si el token caduca o el usuario es bloqueado, vuelve al login con un aviso.
- Cerrar sesión con confirmación, que borra la sesión y los favoritos del móvil.
- Editar el nombre y la ciudad.

### Catálogo y anuncios

- Catálogo de anuncios disponibles y reservados, del más reciente al más antiguo, con pull-to-refresh.
- Búsqueda por texto y filtros combinables de plataforma, tipo, conservación y precio, que se guardan en el móvil.
- Detalle con fotos deslizables, todos los datos y el vendedor, que lleva a su perfil público.
- Favoritos guardados en el móvil (Room), desde la tarjeta y desde el detalle.
- Publicar y editar anuncios con hasta 5 fotos de la galería o la cámara. El título sugiere productos existentes.
- "Mis anuncios": cambiar el estado (disponible, reservado, vendido o retirado) y borrar con confirmación.

### Ofertas

- Hacer una oferta desde el detalle, con el importe validado.
- Buzón con ofertas recibidas y enviadas, su estado y su origen (anuncio o biblioteca).
- Aceptar y rechazar ofertas. Al aceptar, el anuncio pasa a reservado, se rechazan las demás y suena un aviso.
- En una oferta aceptada, los dos usuarios ven el email del otro y pueden copiarlo o escribirle.

### Biblioteca personal

- "Mi biblioteca": añadir, editar y quitar objetos de la colección, con una foto cada uno. "Poner a la venta" abre Vender con los datos ya rellenados.
- Perfil público con la valoración media, la biblioteca, los anuncios activos y las valoraciones recibidas.
- Valorar bibliotecas de 1 a 5 estrellas, con un comentario opcional.
- "Descubrir bibliotecas" en Inicio, con las mejor valoradas primero y un buscador por juego o plataforma.
- Ofertas sobre objetos de la biblioteca, con un interruptor en Ajustes para no aceptarlas.

### Ajustes

- Idioma (castellano o gallego) y tema (claro, oscuro o el del sistema), con efecto inmediato.
- Conexión con la API configurable, con "Probar conexión".

### Diseño y calidad

- Menú flotante de cristal con desenfoque. Diseño sobrio en blanco, negro y grises.
- Diseño adaptable: el catálogo pasa a cuadrícula en horizontal y en tablet, y el detalle a dos columnas.
- Estados de carga, vacío y error con "Reintentar" en cada pantalla. Sin conexión, la app no se cierra.
- Textos que crecen con el tamaño de letra del sistema y zonas táctiles de al menos 48 dp.

### API y servidor

- API REST con JWT, contraseñas con BCrypt, permisos comprobados en el servidor y un formato de error único.
- `GET /api/version` devuelve la versión.
- Un solo `.jar` (`gametrader-api-1.0.0.jar`) que arranca solo con variables de entorno y escucha en la red local.
- Script que restaura la base de datos y las fotos de la demo en un paso.
