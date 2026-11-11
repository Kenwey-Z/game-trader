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
| `datos` | Acceso a la API (`remoto`), base de datos local Room (`local`) y los repositorios que juntan las dos cosas |
| `ui.tema` | Colores, tipografía y tema claro y oscuro |
| `ui.componentes` | Piezas reutilizables: `TarjetaAnuncio`, campos de formulario, diálogos, estados de carga, vacío y error |
| `ui.navegacion` | Rutas, secciones y el menú flotante de cristal (`MenuFlotante`) |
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

La app necesita la API en marcha (ver [`api/README.md`](../api/README.md)). Desde el emulador, el ordenador es `http://10.0.2.2:8080`.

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

La ofuscación (R8) está desactivada: la 1.0 no se ha probado entera con ella.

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

En el simulador de iOS, el ordenador es `http://localhost:8080`. En un iPhone real, usa la IP del ordenador en la red local (por ejemplo `http://192.168.1.20:8080`). La primera vez, iOS pide permiso para usar la red local.

**Ya está preparado en el proyecto:** conexiones HTTP a la red local (`NSAllowsLocalNetworking`), los textos de los permisos de red local, fotos y cámara, castellano y gallego como idiomas, y la versión 1.0.0.
