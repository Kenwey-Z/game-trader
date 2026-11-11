package com.alejandro.gametrader

import android.app.Application
import com.alejandro.gametrader.datos.ContextoAndroid

// Se crea una sola vez al arrancar la app, antes que cualquier pantalla. Guarda el contexto que
// necesita Room y crea el contenedor, que así sobrevive a los giros de pantalla
class GameTraderApplication : Application() {
    lateinit var contenedor: ContenedorApp
        private set

    override fun onCreate() {
        super.onCreate()
        ContextoAndroid.aplicacion = this
        contenedor = ContenedorApp.crear()
    }
}
