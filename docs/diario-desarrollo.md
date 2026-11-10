# Diario de desarrollo · Game Trader

Una entrada por fase: qué se hizo, qué se decidió (y qué alternativa se descartó) y qué problemas salieron. Sirve de base para la memoria y para preparar la defensa.

---

## Fase 1 · Base de datos renombrada y API compilando

**Rama:** `feature/fase-1-base-datos` · **Fecha:** 10/11/2026

### Qué se hizo

- **Base de datos.** Renombrados según el apartado 5.2 del encargo: `password_hash` → `contrasena_hash`, `anio` → `anio_lanzamiento`, `estado_conservacion` → `conservacion` y la tabla `imagen_anuncio` → `foto` (con `ruta` → `archivo` y `orden` → `posicion`). Comentario encima de cada tabla. `schema.sql` y `datos_prueba.sql` se ejecutan sin errores y se pueden repetir.
- **API adaptada.** Entidades, DTO, repositorios, servicios y rutas con los nombres nuevos: `/api/imagenes` → `/api/fotos`, `estadoConservacion` → `conservacion` y, en el JSON de login y registro, `password` → `contrasena`.
- **Primera compilación de la API.** Compila sin avisos y pasan las 4 pruebas de JWT.
- **Probada contra MySQL** con un guion de 60 comprobaciones con `curl`: catálogo y filtros, login y registro, permisos de anuncios y fotos, subida y descarga de fotos, reglas de las ofertas, cambio de estado, borrado y usuario bloqueado. Todas correctas.
- **Documentación:** `database/README.md` nuevo y `api/README.md` actualizado.

### Decisiones

| Decisión | Alternativa descartada | Por qué |
| --- | --- | --- |
| La clave JWT sale de `application.yml` y va en `api/config/application.yml` o en `JWT_SECRET`, sin valor por defecto | Dejar una clave "de desarrollo" en el repositorio | Con una clave pública, cualquiera podría fabricar tokens válidos. Sin valor por defecto, si falta la clave la API no arranca y lo dice |
| `password` pasa a `contrasena` en el JSON | Mantener `password` | Todo el proyecto va en español. La app aún no usaba la API, así que no rompía nada |
| La variable de entorno `IMAGENES_DIR` pasa a `FOTOS_DIR` | Mantener `IMAGENES_DIR`, como decía el encargo | Decisión de Alejandro: que coincida con `app.fotos.directorio` y con la tabla `foto` |
| Gradle 9.1.0 en el wrapper | Instalar un JDK 17 o 21 aparte | El JDK instalado y el de Android Studio son Java 25, y Gradle 8.14 no funciona con él. Subir el wrapper es cambiar una línea |
| La biblioteca (tablas nuevas) se deja para la fase 7 | Crear ya todas las tablas | Así lo ordena el encargo: primero lo obligatorio de la plantilla |
| Errores de seguridad (401, 403 y URL mal formada) con el mismo JSON que el resto, escritos por `EscritorErrores` | La respuesta vacía de Spring Security | La app tiene que poder mostrar siempre un mensaje claro |
| Usuario bloqueado con token válido → **403** "Tu cuenta está bloqueada" | 401, como antes | Con 401 la app no puede distinguir "estás bloqueado" de "tu sesión ha caducado" |

### Problemas y cómo se resolvieron

- **`SecurityConfig.kt` no estaba en GitHub.** La regla `config/` de `api/.gitignore`, pensada para la carpeta de la contraseña, también ignoraba el paquete `config` del código. Quien clonara el repositorio no tenía la configuración de seguridad. Se cambió por `/config/`, que solo afecta a `api/config/`.
- **La compilación fallaba con el mensaje "25".** Era Gradle 8.14, que no reconoce Java 25. Se resolvió con Gradle 9.1.0.
- **Errores en inglés y sin cuerpo.** Las pruebas con `curl` mostraron 401 vacíos y mensajes de Spring como "No static resource". Se tradujeron a mensajes en español con el formato común.
- **Archivos de otra herramienta.** Un programa externo ("Craft Anything") creó en la raíz `craft.json`, `feed.json`, `usage.json`, `build-activity.log` e `investigation.cany`, y los volvió a crear una vez después de borrarlos. Se borraron. No eran de la app y nunca llegaron a Git.
