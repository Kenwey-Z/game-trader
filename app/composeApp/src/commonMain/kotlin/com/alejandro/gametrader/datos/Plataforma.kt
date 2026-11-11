package com.alejandro.gametrader.datos

import androidx.room.RoomDatabase
import com.alejandro.gametrader.datos.local.BaseDatosLocal
import io.ktor.client.engine.HttpClientEngine

// Lo poco que cambia entre Android e iOS en la capa de datos. Cada plataforma da su versión (actual)

// Motor HTTP de Ktor: OkHttp en Android y el de Apple (Darwin) en iOS
expect fun crearMotorHttp(): HttpClientEngine

// Dirección del servidor por defecto: desde el emulador de Android el ordenador es 10.0.2.2,
// y desde el simulador de iOS es localhost
expect val URL_SERVIDOR_POR_DEFECTO: String

// Dónde se crea el archivo de la base de datos local, que es distinto en cada sistema
expect fun constructorBaseDatos(): RoomDatabase.Builder<BaseDatosLocal>
