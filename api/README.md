# Game Trader · API REST

API de Game Trader hecha con **Spring Boot 3.5 y Kotlin**. La usa la app Android para el registro, el inicio de sesión, el catálogo, los anuncios con sus fotos y las ofertas. La app de gestión de escritorio no pasa por aquí: se conecta directamente a MySQL por JDBC.

## Puesta en marcha

**Requisitos:** JDK 17 o superior (vale el que trae IntelliJ o Android Studio) y MySQL con la base de datos creada.

1. **Crear la base de datos.** Ejecuta, en este orden, `database/schema.sql` y `database/datos_prueba.sql`. Todos los usuarios de prueba tienen la contraseña `1234`.

2. **Poner tu contraseña de MySQL.** Crea el archivo `api/config/application.yml`. Esa carpeta la ignora Git, así que la contraseña nunca se sube:

   ```yaml
   spring:
     datasource:
       password: tu-contraseña-de-mysql
   ```

   Si tu MySQL no está en `localhost:3307` o el usuario no es `root`, añade también `url` y `username`.

3. **Arrancar.** Desde la carpeta `api`:

   ```bash
   ./gradlew bootRun        # Git Bash
   gradlew.bat bootRun      # cmd o PowerShell
   ```

   También puedes abrir la carpeta `api` en IntelliJ y ejecutar `GametraderApiApplication`. La API queda escuchando en `http://localhost:8080`.

4. **Comprobar que responde.** Abre `http://localhost:8080/api/anuncios` en el navegador: tienen que salir los anuncios de prueba en JSON.

Las pruebas se lanzan con `./gradlew test`.

## Arquitectura

La API sigue una arquitectura en capas. Cada petición entra por un controlador, que delega en un servicio, y el servicio usa los repositorios para leer y escribir en MySQL.

| Capa | Paquete | Qué hace |
| --- | --- | --- |
| Controladores | `controller` | Reciben las peticiones HTTP, validan los datos de entrada y devuelven JSON |
| Servicios | `service` | Lógica de negocio: permisos, reglas de las ofertas, gestión de las fotos. Cada método es una transacción |
| Repositorios | `repository` | Acceso a datos con Spring Data JPA y consultas JPQL |
| Entidades | `model` | Clases mapeadas a las 6 tablas de `schema.sql` |
| DTO | `dto` | Lo que entra y sale de la API. Nunca se devuelven las entidades: así no se envía, por ejemplo, el hash de la contraseña |
| Seguridad | `security`, `config` | JWT, filtro de autenticación y reglas de acceso |
| Errores | `exception` | Convierte cualquier error en una respuesta JSON con el mismo formato |

**Decisiones principales:**

- **Autenticación con JWT y sin sesiones.** Al iniciar sesión, la API devuelve un token firmado que caduca a las 72 horas. La app lo envía en cada petición con la cabecera `Authorization: Bearer <token>`. Si el administrador bloquea a un usuario, sus peticiones dejan de funcionar al momento, aunque el token no haya caducado.
- **Contraseñas con BCrypt.** En la base de datos solo se guarda el hash.
- **Fotos en disco, no en la base de datos.** Se guardan en la carpeta `uploads/` con un nombre aleatorio, y en `imagen_anuncio` se guarda solo ese nombre. Se suben y se descargan como flujos de bytes, sin cargar la imagen entera en memoria. Los archivos se borran únicamente cuando la transacción se confirma.
- **El esquema lo crea `schema.sql`, no Hibernate** (`ddl-auto: none`). Así la base de datos es la misma para la API y para la app de gestión.
- **Productos reutilizables.** Al publicar, si ya existe un producto con ese título en esa plataforma, el anuncio lo reutiliza. Si no, se crea.

## Endpoints

Las rutas marcadas como públicas funcionan sin token; el resto necesitan `Authorization: Bearer <token>`.

### Autenticación y perfil

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| POST | `/api/auth/registro` | Pública | Crea una cuenta y devuelve token y usuario |
| POST | `/api/auth/login` | Pública | Inicia sesión y devuelve token y usuario |
| GET | `/api/usuarios/me` | Token | Datos del usuario conectado |
| PUT | `/api/usuarios/me` | Token | Edita nombre y ciudad |
| GET | `/api/usuarios/me/anuncios` | Token | Mis anuncios, en todos sus estados |

### Catálogo y anuncios

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| GET | `/api/plataformas` | Pública | Lista de plataformas |
| GET | `/api/productos?plataformaId=&texto=` | Pública | Productos existentes, para sugerir títulos |
| GET | `/api/anuncios` | Pública | Catálogo: anuncios disponibles y reservados |
| GET | `/api/anuncios/{id}` | Pública | Detalle de un anuncio |
| POST | `/api/anuncios` | Token | Publica un anuncio |
| PUT | `/api/anuncios/{id}` | Vendedor | Edita un anuncio |
| PATCH | `/api/anuncios/{id}/estado` | Vendedor | Cambia el estado: `DISPONIBLE`, `RESERVADO`, `VENDIDO` o `RETIRADO` |
| DELETE | `/api/anuncios/{id}` | Vendedor o admin | Borra el anuncio con sus fotos y ofertas |

Filtros opcionales de `GET /api/anuncios`: `plataformaId`, `tipo` (`CONSOLA`, `JUEGO`, `ACCESORIO`), `estadoConservacion`, `precioMin`, `precioMax` y `texto`, que busca en el título.

### Fotos

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| POST | `/api/anuncios/{id}/imagenes` | Vendedor | Sube una foto (`multipart/form-data`, campo `archivo`). JPG, PNG o WEBP, hasta 5 MB y 5 fotos por anuncio |
| GET | `/api/imagenes/{id}` | Pública | Descarga la foto |
| DELETE | `/api/imagenes/{id}` | Vendedor o admin | Borra la foto |

Cada anuncio trae sus fotos con una `url` relativa, como `/api/imagenes/3`. La app le pone delante la dirección del servidor.

### Ofertas

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| POST | `/api/anuncios/{id}/ofertas` | Token | Hace una oferta (`{"importe": 40.00}`) |
| GET | `/api/ofertas/enviadas` | Token | Ofertas que he hecho |
| GET | `/api/ofertas/recibidas` | Token | Ofertas recibidas en mis anuncios |
| POST | `/api/ofertas/{id}/aceptar` | Vendedor | Acepta la oferta |
| POST | `/api/ofertas/{id}/rechazar` | Vendedor | Rechaza la oferta |

**Reglas de las ofertas:**

- No se puede ofertar en un anuncio propio ni en uno que no esté disponible.
- Cada comprador puede tener una sola oferta pendiente por anuncio.
- Al aceptar una oferta, el anuncio pasa a `RESERVADO` y el resto de ofertas pendientes de ese anuncio se rechazan.
- Cuando una oferta está aceptada, la respuesta incluye el email del comprador y del vendedor para que puedan ponerse de acuerdo. Los pagos quedan fuera del proyecto.

## Errores

Todos los errores tienen el mismo formato, con un mensaje que la app puede mostrar tal cual:

```json
{
  "estado": 400,
  "mensaje": "Hay datos no válidos",
  "errores": { "precio": "El precio debe ser mayor que 0" }
}
```

| Código | Cuándo |
| --- | --- |
| 400 | Datos no válidos o petición mal formada |
| 401 | Falta el token, ha caducado o el login es incorrecto |
| 403 | La acción no está permitida, por ejemplo editar el anuncio de otro, o la cuenta está bloqueada |
| 404 | El anuncio, la oferta o la imagen no existen |
| 409 | Conflicto con el estado actual, por ejemplo ofertar en un anuncio reservado |
| 413 | La imagen supera los 5 MB |

## Ejemplos con curl

Desde Git Bash. En PowerShell, usa `curl.exe` en lugar de `curl`.

```bash
# Iniciar sesión con un usuario de prueba y guardar el token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"laura@test.com","password":"1234"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

# Catálogo filtrado: juegos de Nintendo 64 por menos de 50 €
curl "http://localhost:8080/api/anuncios?plataformaId=3&tipo=JUEGO&precioMax=50"

# Publicar un anuncio
curl -X POST http://localhost:8080/api/anuncios \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"titulo":"Super Mario Bros. 3","tipo":"JUEGO","plataformaId":1,"precio":40,"estadoConservacion":"BUENO","incluyeCaja":false,"incluyeManual":true}'

# Subir una foto al anuncio 9
curl -X POST http://localhost:8080/api/anuncios/9/imagenes \
  -H "Authorization: Bearer $TOKEN" -F "archivo=@foto.jpg"

# Ofertas recibidas en mis anuncios
curl http://localhost:8080/api/ofertas/recibidas -H "Authorization: Bearer $TOKEN"
```
