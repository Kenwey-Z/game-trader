package com.alejandro.gametrader.modelo

// Longitud máxima de cada texto que escribe el usuario. Son las mismas que las columnas de la base de datos
// (database/schema.sql) y las que comprueba la API con @Size: la app no deja escribir más
object Limites {
    const val NOMBRE = 100
    const val NOMBRE_USUARIO = 30
    const val CIUDAD = 100
    const val TITULO = 150
    const val DESCRIPCION_ANUNCIO = 2000
    const val COMENTARIO_BIBLIOTECA = 500
    const val VALORACION = 500
    const val MENSAJE = 1000
    const val RESENA = 2000
    const val COMENTARIO_RESENA = 500
    const val MOTIVO_CANCELACION = 300
    const val ASUNTO_REPORTE = 100
    const val DESCRIPCION_REPORTE = 1000
    const val MENSAJE_DESBLOQUEO = 1000
}
