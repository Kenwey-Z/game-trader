package com.alejandro.gametrader.datos

import androidx.room.RoomDatabase
import com.alejandro.gametrader.datos.local.BaseDatosLocal
import io.ktor.client.engine.HttpClientEngine

// Lo poco que cambia entre Android e iOS en la capa de datos. Cada plataforma da su versión (actual)

// Motor HTTP de Ktor: OkHttp en Android y el de Apple (Darwin) en iOS
expect fun crearMotorHttp(): HttpClientEngine

// Dirección del servidor por defecto: la API publicada en internet con ngrok, que es la misma en Android
// y en iOS y funciona desde cualquier red. Se puede cambiar en Ajustes > Avanzado (por ejemplo, para usar
// http://10.0.2.2:8080 desde el emulador con la API del propio ordenador)
const val URL_SERVIDOR_POR_DEFECTO = "https://unhearing-dexterous-skating.ngrok-free.dev"

// Si el móvil tiene una red con internet (wifi o datos). Sirve para distinguir "sin internet" de "servidor apagado"
expect fun hayInternet(): Boolean

// Dónde se crea el archivo de la base de datos local, que es distinto en cada sistema
expect fun constructorBaseDatos(): RoomDatabase.Builder<BaseDatosLocal>
