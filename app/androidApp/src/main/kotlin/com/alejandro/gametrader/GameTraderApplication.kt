package com.alejandro.gametrader

import android.app.Application
import com.alejandro.gametrader.avisos.AvisosAndroid
import com.alejandro.gametrader.datos.ContextoAndroid

// Se crea una sola vez al arrancar la app, antes que cualquier pantalla. Guarda el contexto que
// necesita Room, crea el contenedor (que así sobrevive a los giros de pantalla) y programa los avisos
class GameTraderApplication : Application() {
    lateinit var contenedor: ContenedorApp
        private set

    override fun onCreate() {
        super.onCreate()
        ContextoAndroid.aplicacion = this
        contenedor = ContenedorApp.crear()
        AvisosAndroid.programar(this, contenedor)
    }
}
