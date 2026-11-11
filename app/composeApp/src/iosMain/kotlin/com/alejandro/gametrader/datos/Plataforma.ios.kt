package com.alejandro.gametrader.datos

import androidx.room.Room
import androidx.room.RoomDatabase
import com.alejandro.gametrader.datos.local.BaseDatosLocal
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual fun crearMotorHttp(): HttpClientEngine = Darwin.create()

actual val URL_SERVIDOR_POR_DEFECTO: String = "http://localhost:8080"

// En iOS la base de datos se guarda en la carpeta de documentos de la app
@OptIn(ExperimentalForeignApi::class)
actual fun constructorBaseDatos(): RoomDatabase.Builder<BaseDatosLocal> {
    val carpeta = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return Room.databaseBuilder<BaseDatosLocal>(name = requireNotNull(carpeta?.path) + "/gametrader.db")
}
