# Game Trader

App de compraventa de consolas, videojuegos y accesorios retro entre particulares, para Android, iOS y Windows. Es "el Discogs de los videojuegos retro": un **catálogo** común de juegos físicos (unos 57.000 de 19 plataformas, con su región y su carátula), la **biblioteca personal** de cada usuario sobre ese catálogo, que otros pueden ver, valorar y sobre la que pueden hacer ofertas, y un **mercado** en el que cada copia dice su región y si está suelta, con caja, completa o precintada.

Proyecto de fin de ciclo de Desarrollo de Aplicaciones Multiplataforma (DAM) de Alejandro López Domínguez. Versión **1.4.0**: la app, la API y la app de gestión van con el mismo número. La 1.4 añade el catálogo de juegos, las portadas que suben los usuarios, la ficha retro (región y completitud), la lista de deseos con condiciones y la interfaz en relieve (ver `CHANGELOG.md`).

## Estructura del repositorio

| Carpeta | Qué es | Tecnología |
| --- | --- | --- |
| [`app/`](app/README.md) | App para Android, iOS y Windows (con su instalador) | Kotlin Multiplatform, Compose Multiplatform, Ktor, Room, Coil |
| [`api/`](api/README.md) | API REST que usa la app | Spring Boot 3.5 con Kotlin, Spring Data JPA, Spring Security con JWT |
| [`database/`](database/README.md) | Base de datos, datos de prueba y fotos de la demo | MySQL 8 |
| [`admin/`](admin/README.md) | App de gestión de escritorio para el administrador: usuarios, anuncios e informes en PDF | Java Swing, JDBC, JasperReports |
| `docs/` | Diario de desarrollo, documentos del proyecto y capturas | — |

La app móvil nunca habla con MySQL: todo pasa por la API.

```text
App móvil (Android / iOS)  ──HTTP + JWT──▶  API REST (Spring Boot)  ──JPA──▶  MySQL
                                                                              ▲
App de gestión (escritorio) ─────────────────────JDBC─────────────────────────┘
```

## Arrancar todo desde cero

**Requisitos:** MySQL 8 (en desarrollo, en el puerto 3307), JDK 17 o superior y Android Studio.

1. **Base de datos y fotos de la demo.** En PowerShell, desde la raíz del repositorio:

   ```powershell
   powershell -ExecutionPolicy Bypass -File database\restaurar-demo.ps1
   ```

   Pide la contraseña de MySQL. Crea la base de datos con los datos de prueba y copia las fotos de la demo. Detalles en [`database/README.md`](database/README.md).

2. **API.** Crea `api/config/application.yml` con la contraseña de MySQL y una clave JWT (ver [`api/README.md`](api/README.md)) y arráncala desde la carpeta `api`:

   ```bash
   ./gradlew bootRun
   ```

   Comprueba que responde en `http://localhost:8080/api/version`.

3. **App.** Abre la carpeta `app` en Android Studio, elige la configuración **androidApp** y un emulador, y pulsa **Run** (ver [`app/README.md`](app/README.md)). Desde el emulador, la API está en `http://10.0.2.2:8080`, que es la dirección por defecto.

4. **Entra** con un usuario de prueba, por ejemplo `laura@test.com` con la contraseña `1234`.

5. **App de gestión (opcional).** Copia `admin/config.ejemplo.properties` como `admin/config.properties`, pon la contraseña de MySQL y, desde la carpeta `admin`, ejecuta `./gradlew run`. Se entra con `admin@gametrader.com` y la contraseña `1234` (ver [`admin/README.md`](admin/README.md)).

## Documentación

| Documento | Qué cuenta |
| --- | --- |
| [`CHANGELOG.md`](CHANGELOG.md) | Qué incluye cada versión |
| [`docs/diario-desarrollo.md`](docs/diario-desarrollo.md) | Qué se hizo en cada fase, las decisiones y los problemas |
| [`docs/version-1.0.md`](docs/version-1.0.md) | Qué tiene que cumplir la 1.0 y el guion de pruebas de la demo |
| [`docs/especificacion-proyecto.md`](docs/especificacion-proyecto.md) | Especificación del proyecto: qué es y cómo se construye cada parte |
| [`docs/directrices-diseno-y-evolucion.md`](docs/directrices-diseno-y-evolucion.md) | Sistema de diseño y lo que viene después de la 1.0 |
| [`docs/guia-mover-servidor.md`](docs/guia-mover-servidor.md) | Cómo llevar el servidor (base de datos, fotos y API) a otro ordenador sin perder nada |
| [`docs/guion-defensa.md`](docs/guion-defensa.md) | Guion de la defensa: preparación, orden de la demo con cada usuario y preguntas probables del tribunal |
| `docs/memoria.docx`, `docs/manual-usuario.docx`, `docs/manual-mantenimiento.docx` | La memoria del proyecto y los manuales, en Word |
| [`docs/capturas/`](docs/capturas/README.md) | Capturas de las pantallas principales |
