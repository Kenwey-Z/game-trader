# Reglas de ProGuard para la versión de escritorio. ProGuard solo quita lo que no se usa (no cambia nombres ni
# optimiza): así el instalador pesa mucho menos, sobre todo por los iconos, y si algo falla el error se entiende.
# Aquí va lo que se carga por reflexión y ProGuard no puede ver.

-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions

# La app: se mantiene entera (es pequeña); lo que se quita es de las librerías
-keep class com.alejandro.gametrader.** { *; }

# kotlinx.serialization: los serializadores generados se buscan por reflexión
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class kotlinx.serialization.** { *; }

# Ktor y OkHttp: los motores y los complementos se cargan con ServiceLoader
-keep class io.ktor.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }

# Room (base de datos local) y su SQLite incluido: las clases generadas se crean por reflexión
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.sqlite.** { *; }

# JNA (cifrado de la sesión, barra de título, elegir archivos): llama a Windows por reflexión
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }

# Coil (imágenes), FileKit (elegir archivos) y los recursos de Compose
-keep class coil3.** { *; }
-keep class io.github.vinceglb.** { *; }
-keep class org.jetbrains.compose.resources.** { *; }

# Las corrutinas y todas las interfaces se mantienen: si ProGuard quita una interfaz que solo aporta métodos por
# defecto (algo habitual en Kotlin), Java rechaza la clase al arrancar (VerifyError)
-keep class kotlinx.coroutines.** { *; }
-keep interface ** { *; }

# Las corrutinas en el hilo de Swing se buscan con ServiceLoader
-keep class kotlinx.coroutines.swing.** { *; }
-keep class kotlinx.coroutines.internal.MainDispatcherFactory { *; }
-keep class * implements kotlinx.coroutines.internal.MainDispatcherFactory { *; }
-keep class * implements kotlinx.coroutines.CoroutineExceptionHandler { *; }

# Clases que las librerías mencionan pero que solo existen en otras plataformas (Android, servidores...)
-dontwarn **
-dontnote **
