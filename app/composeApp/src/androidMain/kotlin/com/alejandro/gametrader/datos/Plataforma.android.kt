package com.alejandro.gametrader.datos

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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

actual fun constructorBaseDatos(): RoomDatabase.Builder<BaseDatosLocal> {
    val contexto = ContextoAndroid.aplicacion
    return Room.databaseBuilder<BaseDatosLocal>(
        context = contexto,
        name = contexto.getDatabasePath("gametrader.db").absolutePath,
    )
}

// Android sabe si la red activa llega de verdad a internet (VALIDATED), no solo si hay wifi
actual fun hayInternet(): Boolean {
    val gestor = ContextoAndroid.aplicacion.getSystemService(ConnectivityManager::class.java) ?: return true
    val capacidades = gestor.getNetworkCapabilities(gestor.activeNetwork) ?: return false
    return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
