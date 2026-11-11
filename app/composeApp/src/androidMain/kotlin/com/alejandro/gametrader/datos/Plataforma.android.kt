package com.alejandro.gametrader.datos

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.alejandro.gametrader.datos.local.BaseDatosLocal
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

// Contexto de la aplicación Android. Lo guarda GameTraderApplication al arrancar,
// porque Room necesita saber dónde está la carpeta de datos de la app
object ContextoAndroid {
    lateinit var aplicacion: Context
}

actual fun crearMotorHttp(): HttpClientEngine = OkHttp.create()

actual val URL_SERVIDOR_POR_DEFECTO: String = "http://10.0.2.2:8080"

actual fun constructorBaseDatos(): RoomDatabase.Builder<BaseDatosLocal> {
    val contexto = ContextoAndroid.aplicacion
    return Room.databaseBuilder<BaseDatosLocal>(
        context = contexto,
        name = contexto.getDatabasePath("gametrader.db").absolutePath,
    )
}
