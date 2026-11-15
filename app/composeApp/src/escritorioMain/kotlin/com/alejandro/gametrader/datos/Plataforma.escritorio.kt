package com.alejandro.gametrader.datos

import androidx.room.Room
import androidx.room.RoomDatabase
import com.alejandro.gametrader.datos.local.BaseDatosLocal
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.io.File
import java.net.NetworkInterface
import java.net.SocketException

// Carpeta donde la versión de escritorio guarda sus datos: en Windows, %APPDATA%\GameTrader
internal val carpetaDatos: File by lazy {
    val base = System.getenv("APPDATA") ?: System.getProperty("user.home")
    File(base, "GameTrader").apply { mkdirs() }
}

// El mismo motor HTTP que en Android
actual fun crearMotorHttp(): HttpClientEngine = OkHttp.create()

actual fun constructorBaseDatos(): RoomDatabase.Builder<BaseDatosLocal> =
    Room.databaseBuilder<BaseDatosLocal>(name = File(carpetaDatos, "gametrader.db").absolutePath)

// Hay red si alguna conexión (wifi o cable) está activa. Si no se puede saber, se da por hecho que sí, y un fallo
// al conectar se toma como servidor apagado
actual fun hayInternet(): Boolean = try {
    NetworkInterface.getNetworkInterfaces().asSequence().any { it.isUp && !it.isLoopback }
} catch (e: SocketException) {
    true
}
