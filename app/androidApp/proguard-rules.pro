# Reglas de R8 para la versión release. Las librerías (Ktor, kotlinx.serialization, Room, Coil...) traen
# las suyas; aquí solo va lo que R8 no puede saber por sí mismo.

# Mantiene los números de línea en los errores, para poder entender un fallo de la versión release
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
