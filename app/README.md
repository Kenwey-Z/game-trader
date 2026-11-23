# Game Trader · App móvil

App de Game Trader para **Android e iOS**, hecha con **Kotlin Multiplatform y Compose Multiplatform**. Casi todo el código (pantallas, ViewModels, datos y modelo) se escribe una vez en `commonMain` y se comparte entre las dos plataformas.

## Estructura

```
app/
├── composeApp/            Código compartido (módulo Kotlin Multiplatform)
│   └── src/
│       ├── commonMain/    Casi todo: pantallas, ViewModels, datos, modelo y textos (composeResources)
│       ├── androidMain/   Solo lo específico de Android
│       └── iosMain/       Solo lo específico de iOS
├── androidApp/            Arranque en Android: MainActivity, icono, permisos y firma
└── iosApp/                Proyecto de Xcode que arranca la app en iOS
```

Dentro de `commonMain`, el paquete `com.alejandro.gametrader` se organiza así:

| Paquete | Qué contiene |
| --- | --- |
| `modelo` | Las clases del dominio (`Anuncio`, `Usuario`, `Oferta`...) y sus enums, con los mismos valores que la API |
| `datos` | Acceso a la API (`remoto`), las preferencias guardadas en el dispositivo con Room (`local`) y los repositorios que usan las pantallas |
| `ui.tema` | Colores, tipografía, tema claro y oscuro y el relieve (`Modifier.relieve`) del estilo neumórfico |
| `ui.componentes` | Piezas reutilizables: `TarjetaAnuncio`, campos de formulario, diálogos, estados de carga, vacío y error |
| `ui.navegacion` | Rutas, secciones, el menú flotante del móvil (`MenuFlotante`) y el menú lateral del ordenador (`MenuLateral`) |
| `ui.pantallas` | Una carpeta por pantalla, cada una con su ViewModel |

**¿Por qué `androidApp` es un módulo aparte?** Desde la versión 9 del plugin de Android (AGP 9), un módulo Kotlin Multiplatform no puede ser a la vez la aplicación Android. El código compartido vive en `composeApp`, que es una librería, y `androidApp` es la aplicación que la usa: solo contiene la `Activity`, el icono y la configuración de la firma. Es la estructura que genera hoy el asistente de JetBrains.

## Ejecutar en Android

**Requisitos:** Android Studio (con el SDK de Android) y un emulador o un móvil con Android 7.0 o superior.

1. En Android Studio, **File > Open** y elige la carpeta `app`, no la raíz del repositorio.
2. Espera a que termine la sincronización de Gradle. La primera vez descarga las librerías y puede tardar varios minutos.
3. Arriba, elige la configuración **androidApp** y un emulador, y pulsa **Run**.

Desde la terminal, en la carpeta `app`:

```bash
./gradlew :androidApp:installDebug   # compila e instala en el emulador o móvil conectado
./gradlew build                      # compila todo y pasa las pruebas
```

La app necesita la API en marcha (ver [`api/README.md`](../api/README.md)). Por defecto se conecta a la API publicada con ngrok (`URL_SERVIDOR_POR_DEFECTO`, en `datos/Plataforma.kt`), que funciona desde cualquier red: en el ordenador del servidor tienen que estar abiertos la API y `ngrok http 8080`. Para usar la API del propio ordenador sin ngrok, cámbialo en **Ajustes > Avanzado** (está escondida: aparece al tocar 7 veces el número de versión, al final de Ajustes): desde el emulador, el ordenador es `http://10.0.2.2:8080`.

### APK firmado (versión release)

La versión que se instala en un móvil real es un **APK firmado** con un keystore propio. **El keystore y sus contraseñas nunca van al repositorio:** la firma se lee de `app/keystore.properties`, que Git ignora.

1. **Crear el keystore**, una sola vez y fuera del repositorio (con el `keytool` del JDK de Android Studio):

   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$HOME\.gametrader-firma\gametrader.jks" -alias gametrader -keyalg RSA -keysize 2048 -validity 10000
   ```

   Pide una contraseña: guárdala bien. Sin el keystore y su contraseña no se pueden publicar actualizaciones de la app.

2. **Crear `app/keystore.properties`:**

   ```properties
   storeFile=C:/Users/tu-usuario/.gametrader-firma/gametrader.jks
   storePassword=la-contraseña
   keyAlias=gametrader
   keyPassword=la-contraseña
   ```

3. **Compilar**, en la carpeta `app`:

   ```bash
   ./gradlew :androidApp:assembleRelease
   ```

   El APK sale en `androidApp/build/outputs/apk/release/androidApp-release.apk`. Si no existe `keystore.properties`, la release se genera sin firmar.

4. **Instalarlo** en el móvil: pásale el archivo y ábrelo (Android pide permiso para instalar apps de origen desconocido), o con el móvil conectado por USB: `adb install androidApp-release.apk`. Si antes había una versión *debug* instalada, hay que desinstalarla primero, porque está firmada con otra clave.

La versión release pasa por **R8**, que quita el código y los recursos que no se usan y optimiza el resto: el APK baja de 21,5 MB a 7,7 MB y la app va más rápida. Las reglas propias están en `androidApp/proguard-rules.pro`. Para medir cómo va la app hay que usar la release: la debug es bastante más lenta.

### Actualizaciones de la app

La app Android y la de escritorio se actualizan solas con lo que haya en `main`:

1. Al subir a `main` un cambio de la app, la acción de GitHub `.github/workflows/apk.yml` compila el APK firmado y lo publica como versión del repositorio. Su `versionCode` es 100 más el número de la ejecución, así que siempre crece.
2. Al abrir la app (con la sesión iniciada) se le pregunta a la API si hay una versión más nueva que la instalada. También se puede buscar a mano en **Ajustes > Actualizaciones**.
3. Si la hay, sale un diálogo con sus novedades. Al pulsar **Actualizar** se descarga el APK a través de la API, con una barra de progreso, y se abre el instalador de Android. La primera vez Android pide permiso para instalar apps desde Game Trader; al volver, el aviso sigue abierto para pulsar otra vez **Actualizar**. Como la app no viene de Google Play, puede salir un aviso de Google Play Protect: se pulsa **Instalar sin analizar** (o **Analizar app**).

**Lo que hay que configurar una vez:**

- En GitHub, *Settings > Secrets and variables > Actions*, cuatro secretos con la firma (la misma con la que se instaló la app en los móviles; si no, Android no deja actualizar):
  - `FIRMA_ALMACEN_BASE64`: el keystore en Base64. En PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes(".gametrader-firmagametrader.jks")) | Set-Clipboard`
  - `FIRMA_CONTRASENA`, `FIRMA_ALIAS` y `FIRMA_CONTRASENA_CLAVE`: los mismos valores que en `keystore.properties`.
- En el servidor, la variable `GITHUB_TOKEN` (explicada en `api/README.md`).

Una app *debug* instalada desde Android Studio no se puede actualizar así, porque está firmada con otra clave. En iOS no hay actualizaciones por APK: la app se actualiza desde la App Store.

**La versión de escritorio se actualiza igual.** En la misma ejecución, un segundo trabajo en Windows crea el instalador con la versión `1.3.<versionCode>` y lo añade a esa misma versión de GitHub. La app de escritorio saca su código de ese número, pregunta con `GET /api/actualizacion?plataforma=escritorio`, descarga el instalador con `GET /api/actualizacion/escritorio`, lo abre y se cierra para que pueda sustituirla. El número tiene que subir en cada versión porque Windows Installer solo sustituye una instalación por otra más nueva. Arrancada con `gradlew run`, sin instalar, no busca actualizaciones.

## Versión para el ordenador (Windows)

La misma app funciona en una ventana de Windows: es otro destino de Kotlin Multiplatform (`jvm("escritorio")` en `composeApp`), y todo el código común se usa tal cual. Lo propio del ordenador está en `composeApp/src/escritorioMain`.

```bash
./gradlew :composeApp:run           # abrirla en una ventana
./gradlew :composeApp:instaladorWindows    # crear el instalador
```

El instalador sale en `composeApp/build/instalador/Game Trader-1.4.<n>.exe` (unos 75 MB: lleva su propio Java, pero solo con los módulos que usa la app, y las librerías pasan por ProGuard con las reglas de `composeApp/escritorio/proguard-rules.pro`, que solo quita lo que no se usa). Lo crea `jpackage` con el WiX que el plugin de Compose se descarga solo la primera vez. Propone instalar en `C:\Program Files\GameTrader` y, si se elige otra carpeta, se instala dentro de una subcarpeta `GameTrader` (por ejemplo, `D:\Programas` pasa a `D:\Programas\GameTrader`). Para eso usa su propia plantilla de WiX, `composeApp/escritorio/wix/main.wxs`: es la del JDK con un bloque añadido, y por eso no se usa la tarea `packageExe` del plugin, que no deja pasársela. Se instala para todo el equipo, en Archivos de programa, así que Windows pide permiso de administrador al instalar y al actualizar, y crea accesos directos en el escritorio y en el menú Inicio. Las versiones anteriores a la 1.3.1 se instalaban en la carpeta del usuario: hay que desinstalar esa una vez, porque Windows no sustituye una instalación de usuario por una de todo el equipo. Instalar una versión nueva encima sustituye a la anterior (`upgradeUuid`).

| Pieza | En el ordenador |
| --- | --- |
| Sesión cifrada | DPAPI, el cifrado de Windows ligado a la cuenta del usuario (con JNA), en `%APPDATA%\GameTrader\sesion.properties` |
| Base de datos local | Room, en `%APPDATA%\GameTrader\gametrader.db` |
| HTTP | OkHttp, como en Android |
| Idioma | Cambia el idioma por defecto de Java y vuelve a dibujar la app, como en iOS |
| Girar fotos | Skia, el mismo código que en iOS |
| Cámara | No hay: el botón no se enseña y las fotos se eligen de los archivos |
| Notificaciones y actualizaciones automáticas | No hay: los avisos se ven dentro de la app, y se actualiza con el instalador nuevo |

Windows avisa de que el instalador es de un editor desconocido ("Windows protegió su PC") porque no está firmado. Se instala con "Más información" > "Ejecutar de todas formas". Quitar el aviso necesita un certificado de firma de código, que es de pago.

## Compilar y ejecutar en iOS (en un Mac)

iOS solo se puede compilar en macOS. En Windows, Gradle se salta los destinos de iOS sin dar error.

**Requisitos:** un Mac con Apple Silicon, Xcode 15 o superior y un JDK 17 o superior (vale el de Android Studio).

1. Clona el repositorio en el Mac y cámbiate a la rama que quieras probar.
2. La primera vez, compila el código compartido desde la terminal para comprobar que todo va bien:

   ```bash
   cd app
   ./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
   ```

3. Abre `app/iosApp/iosApp.xcodeproj` en Xcode.
4. **Simulador:** elige un iPhone en la barra de arriba y pulsa **Run** (⌘R). Xcode llama a Gradle para compilar el código Kotlin antes del código Swift (fase "Compilar el código Kotlin").
5. **iPhone real con un Apple ID gratuito:**
   - En **Xcode > Settings > Accounts**, añade tu Apple ID.
   - En el proyecto, pestaña **Signing & Capabilities**, elige tu equipo ("Personal Team"). Si Xcode dice que el identificador ya está en uso, cambia `BUNDLE_ID` en `iosApp/Configuration/Config.xcconfig` por uno propio, por ejemplo `com.alejandro.gametrader.tunombre`.
   - Conecta el iPhone, elígelo arriba y pulsa **Run**. La primera vez, en el iPhone: **Ajustes > General > VPN y gestión de dispositivos**, y confía en tu certificado.
   - Con un Apple ID gratuito la app caduca a los 7 días: se vuelve a instalar desde Xcode.
6. **Versión Release:** **Product > Scheme > Edit Scheme > Run > Build Configuration: Release** y ejecuta de nuevo.

Por defecto, igual que en Android, usa la API publicada con ngrok. Para usar la API del ordenador sin ngrok: en el simulador de iOS, el ordenador es `http://localhost:8080`; en un iPhone real, usa la IP del ordenador en la red local (por ejemplo `http://192.168.1.20:8080`). La primera vez, iOS pide permiso para usar la red local.

**Ya está preparado en el proyecto:** conexiones HTTP a la red local (`NSAllowsLocalNetworking`), los textos de los permisos de red local, fotos y cámara, castellano y gallego como idiomas, y la versión 1.1.0.
