# Guía para mover el servidor de Game Trader a otro ordenador

Esta guía explica cómo llevar el servidor de Game Trader de un ordenador a otro (por ejemplo, del PC de casa al portátil que llevo a clase o a la defensa) **sin perder nada**: usuarios, anuncios, reseñas, mensajes y fotos.

## 1. Qué es "el servidor"

El servidor son cuatro cosas, y hay que llevarse las cuatro:

| Pieza | Qué es | Dónde está |
| --- | --- | --- |
| **La base de datos** | MySQL con la base de datos `game_trader`: todos los datos de la app | Dentro de MySQL |
| **Las fotos** | Las fotos de los anuncios y de las bibliotecas. En la base de datos solo está su nombre | La carpeta de fotos de la API (`api/uploads` en desarrollo) |
| **La API** | Un único archivo `.jar` que lleva dentro todo lo necesario | `api/build/libs/gametrader-api-1.3.1.jar` |
| **La configuración** | La contraseña de MySQL, la clave de los tokens (`JWT_SECRET`) y, si se usa, el token de GitHub | `api/config/application.yml` o variables de entorno |
| **El correo** | El servidor SMTP, la cuenta de correo y su contraseña de aplicación | `api/.env` |

Para la base de datos y las fotos hay dos scripts en la carpeta `database`, que hacen todo de una vez:

- `exportar-datos.ps1` guarda la base de datos y las fotos en un solo `.zip`.
- `importar-datos.ps1` restaura ese `.zip` en el otro ordenador.

## 2. En el ordenador antiguo

1. **Generar el `.jar` de la API**, desde la carpeta `api`:

   ```powershell
   .\gradlew.bat bootJar
   ```

   Sale en `api\build\libs\gametrader-api-1.3.1.jar`.

2. **Exportar los datos**, desde la carpeta del proyecto:

   ```powershell
   powershell -ExecutionPolicy Bypass -File database\exportar-datos.ps1
   ```

   Pide la contraseña de MySQL y deja un archivo `copia-gametrader-AAAAMMDD-HHMM.zip` en `D:\GameTrader\Copias` (o, si el ordenador no tiene disco D:, en la carpeta actual; se puede elegir otra con `-Destino`). Las copias no se borran solas. Se puede hacer con la API en marcha: la copia sale coherente igualmente.

   Si las fotos no están en `api\uploads` (por ejemplo, porque la API se arrancó con `FOTOS_DIR`), se indica su carpeta: `-FotosDir C:\gametrader\fotos`.

3. **Copiar a un USB** (no por email ni por la nube, porque la configuración lleva contraseñas):
   - el `.jar`;
   - el `.zip` con los datos;
   - el archivo `api\config\application.yml`;
   - el archivo `api\.env`, con la cuenta de correo;
   - el script `database\importar-datos.ps1`.

   Otra opción es clonar el repositorio en el ordenador nuevo: los scripts ya vienen dentro. Lo que **nunca** está en el repositorio son `application.yml` y `.env`, así que esos hay que llevarlos a mano.

## 3. En el ordenador nuevo

### 3.1. Instalar lo necesario (solo la primera vez)

1. **Java 21** o más nuevo, por ejemplo el JDK Temurin de [adoptium.net](https://adoptium.net). Para comprobarlo: `java -version`.
2. **MySQL Server 8.** En el instalador:
   - en el puerto, poner **3307** (es el que usa el proyecto; si se deja el 3306, hay que indicarlo después en la configuración);
   - poner una contraseña para `root` y apuntarla.

### 3.2. Preparar la carpeta del servidor

Crear una carpeta, por ejemplo `C:\gametrader`, con esto dentro:

```text
C:\gametrader\
├── gametrader-api-1.3.1.jar
├── .env
├── config\
│   └── application.yml
└── fotos\
```

Abrir `config\application.yml` y revisar:

- **`password`:** la contraseña de `root` del MySQL de este ordenador.
- **`secret`:** la misma clave JWT del ordenador antiguo. Si se cambia, no se pierde nada, pero todos los usuarios tendrán que volver a iniciar sesión.
- **La carpeta de fotos:**

  ```yaml
  app:
    fotos:
      directorio: "C:/gametrader/fotos"
  ```

- **El puerto:** si MySQL no está en el 3307, añadir `url: jdbc:mysql://localhost:3306/game_trader?allowPublicKeyRetrieval=true&useSSL=false` debajo de `datasource`.

### 3.3. Importar los datos

Desde la carpeta donde estén el script y el `.zip`:

```powershell
powershell -ExecutionPolicy Bypass -File importar-datos.ps1 -Archivo copia-gametrader-AAAAMMDD-HHMM.zip -FotosDir C:\gametrader\fotos
```

El script avisa de que va a sustituir la base de datos de este ordenador y pide escribir `SI`. Después pide la contraseña de MySQL, crea la base de datos con todos los datos y copia las fotos. Si MySQL está en otra carpeta o en otro puerto, se indica con `-Mysql "ruta\a\mysql.exe"` y `-Puerto 3306`.

### 3.4. Arrancar la API

```powershell
cd C:\gametrader
java -jar gametrader-api-1.3.1.jar
```

En el log tiene que salir:

```text
Game Trader API 1.3.0 escuchando en el puerto 8080
Carpeta de fotos: C:\gametrader\fotos
Base de datos: jdbc:mysql://localhost:3307/game_trader (usuario root)
```

Para no escribirlo cada vez, se puede crear `C:\gametrader\iniciar-api.bat` con estas dos líneas y arrancarlo con doble clic:

```bat
cd /d C:\gametrader
java -jar gametrader-api-1.3.1.jar
```

### 3.5. Abrir el puerto en el firewall

Para que los móviles lleguen a la API, en PowerShell **como administrador**:

```powershell
New-NetFirewallRule -DisplayName "Game Trader API" -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow -Profile Private
```

La wifi tiene que estar marcada como **red privada** en Windows (*Configuración > Red e Internet > Wi-Fi > Propiedades*).

### 3.6. Conectar los móviles

1. Buscar la IP del ordenador nuevo con `ipconfig` ("Dirección IPv4", por ejemplo `192.168.1.40`).
2. Comprobar desde el navegador del móvil, conectado a la misma wifi, que abre `http://192.168.1.40:8080/api/version`.
3. En la app: **Ajustes > Avanzado**, poner `http://192.168.1.40:8080` y guardar.

La IP cambia de una red a otra (casa, instituto...): cada vez que el servidor cambie de red hay que repetir este apartado.

Si el ordenador antiguo tenía una versión anterior de Game Trader, después de importar los datos hay que pasar el script de la versión nueva que está en `database/migraciones/` (por ejemplo, `1.3.0.sql` para pasar de la 1.2.0 a la 1.3.0). Está explicado en `database/README.md`.

## 4. La app de gestión

Si la app de gestión de escritorio se usa en el ordenador nuevo, hay que crear su `admin\config.properties` con la contraseña de MySQL de este ordenador y, si está en el mismo PC que la API, `fotos.directorio=C:/gametrader/fotos`. Para arrancar y parar la API desde su sección Servidor, además: `servidor.jar=C:/gametrader/gametrader-api-1.3.1.jar` y `servidor.carpeta=C:/gametrader`. Está explicado en `admin/README.md`.

## 5. Problemas frecuentes

| Problema | Causa probable | Solución |
| --- | --- | --- |
| "la ejecución de scripts está deshabilitada" | La directiva de PowerShell no deja ejecutar scripts | Ejecutarlos con `powershell -ExecutionPolicy Bypass -File ...`, como en la guía |
| El script no encuentra `mysql.exe` | MySQL está instalado en otra carpeta o en otra versión | Indicar la ruta con `-Mysql "C:\...\bin\mysql.exe"` |
| "Access denied for user root" | La contraseña de MySQL no es la del ordenador en el que se ejecuta | Escribir la contraseña de MySQL de *ese* ordenador |
| La API no arranca: no conecta con MySQL | MySQL parado, o la contraseña o el puerto de `application.yml` no son los de este ordenador | Arrancar el servicio MySQL80 y revisar `application.yml` |
| Las fotos salen con el icono de mando | La API busca las fotos en otra carpeta | Revisar `app.fotos.directorio` y que las fotos estén ahí |
| El móvil no conecta | Otra wifi, IP mal escrita o el firewall | Misma wifi, IP correcta en Ajustes > Avanzado y la regla del firewall |
| Todos los usuarios tienen que volver a entrar | La clave JWT no es la misma que en el ordenador antiguo | No pasa nada; para evitarlo, usar la misma clave |

## 6. Lista rápida

- [ ] En el antiguo: `bootJar` y `exportar-datos.ps1`.
- [ ] Al USB: el `.jar`, el `.zip`, `application.yml`, `.env` e `importar-datos.ps1`.
- [ ] En el nuevo: Java 21 y MySQL 8 en el puerto 3307.
- [ ] Carpeta `C:\gametrader` con el `.jar`, `config\application.yml` (revisado), `.env` y `fotos\`.
- [ ] `importar-datos.ps1` con el `.zip`.
- [ ] `java -jar` y comprobar el log.
- [ ] Regla del firewall para el puerto 8080.
- [ ] IP nueva en la app, en Ajustes > Avanzado.
