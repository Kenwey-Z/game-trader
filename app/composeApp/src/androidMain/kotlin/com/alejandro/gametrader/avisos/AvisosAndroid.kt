package com.alejandro.gametrader.avisos

import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.alejandro.gametrader.ContenedorApp
import com.alejandro.gametrader.compartido.R
import com.alejandro.gametrader.datos.CambioPrecio
import com.alejandro.gametrader.modelo.Notificaciones
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.aviso_abrir
import com.alejandro.gametrader.recursos.aviso_avisos
import com.alejandro.gametrader.recursos.aviso_canal
import com.alejandro.gametrader.recursos.aviso_contraofertas
import com.alejandro.gametrader.recursos.aviso_favorito_bajo
import com.alejandro.gametrader.recursos.aviso_favorito_subio
import com.alejandro.gametrader.recursos.aviso_favorito_texto
import com.alejandro.gametrader.recursos.aviso_mensajes
import com.alejandro.gametrader.recursos.aviso_ofertas
import com.alejandro.gametrader.recursos.aviso_solicitudes
import com.alejandro.gametrader.ui.componentes.formatearImporte
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import java.util.concurrent.TimeUnit

// Cada cuánto se comprueba si hay algo nuevo. Android no deja programar trabajos periódicos más a menudo
private const val MINUTOS_ENTRE_COMPROBACIONES = 15L
private const val NOMBRE_TRABAJO = "avisos"
private const val CANAL = "avisos"
private const val ARCHIVO_ULTIMOS = "avisos"
// Los avisos de favoritos usan este id más el del anuncio, para no pisarse con los otros cinco
private const val ID_FAVORITOS = 1000

// Avisos fuera de la app (notificaciones del sistema) cuando hay mensajes, ofertas, contraofertas o solicitudes
// de amistad nuevas, o cuando un favorito cambia de precio. Sin servidor de notificaciones push: cada 15 minutos se pregunta a la API cuántas cosas
// hay pendientes y, si alguna ha subido desde la última vez, se avisa
object AvisosAndroid {

    // El contenedor de la app, para usar la sesión y la API. Lo guarda la Application al arrancar
    internal lateinit var contenedor: ContenedorApp

    fun programar(contexto: Context, contenedor: ContenedorApp) {
        this.contenedor = contenedor
        val trabajo = PeriodicWorkRequestBuilder<AvisosWorker>(MINUTOS_ENTRE_COMPROBACIONES, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        // KEEP: si ya estaba programado (por ejemplo, al volver a abrir la app), se deja como estaba
        WorkManager.getInstance(contexto).enqueueUniquePeriodicWork(NOMBRE_TRABAJO, ExistingPeriodicWorkPolicy.KEEP, trabajo)
    }
}

// La comprobación en sí. Si algo falla (sin sesión, sin conexión), no avisa y lo vuelve a intentar en la siguiente
class AvisosWorker(contexto: Context, parametros: WorkerParameters) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val contenedor = AvisosAndroid.contenedor
        val sesion = contenedor.preferencias.preferencias.first { it != null }
        if (sesion?.token == null) return Result.success()

        val actuales = try {
            contenedor.notificaciones.consultar()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return Result.success()
        }
        val anteriores = leerUltimos()
        guardarUltimos(actuales)

        // Con la app delante ya se ven los números en el menú: no hace falta avisar
        if (appDelante()) return Result.success()
        // Con la app delante, los favoritos se ponen al día al abrir su pestaña, y ahí se ve el cambio
        avisarSiSube(1, actuales.mensajesNoLeidos, anteriores.mensajesNoLeidos, Res.string.aviso_mensajes)
        avisarSiSube(2, actuales.ofertasPorResponder, anteriores.ofertasPorResponder, Res.string.aviso_ofertas)
        avisarSiSube(3, actuales.contraofertas, anteriores.contraofertas, Res.string.aviso_contraofertas)
        avisarSiSube(4, actuales.solicitudesAmistad, anteriores.solicitudesAmistad, Res.string.aviso_solicitudes)
        avisarSiSube(5, actuales.avisosNoLeidos, anteriores.avisosNoLeidos, Res.string.aviso_avisos)

        // Favoritos que han cambiado de precio desde la última vez: un aviso por anuncio, con el precio de antes y el de ahora
        cambiosEnFavoritos(contenedor).forEach { cambio ->
            val titulo = if (cambio.ahora < cambio.antes) Res.string.aviso_favorito_bajo else Res.string.aviso_favorito_subio
            avisar(
                id = ID_FAVORITOS + cambio.anuncioId.toInt(),
                titulo = getString(titulo, cambio.titulo),
                texto = getString(Res.string.aviso_favorito_texto, formatearImporte(cambio.antes), formatearImporte(cambio.ahora)),
            )
        }
        return Result.success()
    }

    // Cada tipo tiene su propio id: un aviso nuevo del mismo tipo sustituye al anterior en vez de acumularse
    private suspend fun avisarSiSube(id: Int, actual: Long, anterior: Long, titulo: StringResource) {
        if (actual > anterior) avisar(id, getString(titulo), getString(Res.string.aviso_abrir))
    }

    // Si falla (sin conexión), no se avisa: se volverá a mirar en la siguiente comprobación
    private suspend fun cambiosEnFavoritos(contenedor: ContenedorApp): List<CambioPrecio> = try {
        contenedor.favoritos.sincronizar()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyList()
    }

    // Publica una notificación del sistema. Al tocarla se abre la app
    private suspend fun avisar(id: Int, titulo: String, texto: String) {
        val gestor = NotificationManagerCompat.from(applicationContext)
        // Sin el permiso de notificaciones (Android 13 o más) no se puede avisar
        if (!gestor.areNotificationsEnabled()) return
        crearCanal()
        val abrirApp = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)
        val alTocar = PendingIntent.getActivity(applicationContext, id, abrirApp, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val aviso = NotificationCompat.Builder(applicationContext, CANAL)
            .setSmallIcon(R.drawable.ic_aviso)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setContentIntent(alTocar)
            .setAutoCancel(true)
            .build()
        try {
            gestor.notify(id, aviso)
        } catch (_: SecurityException) {
            // El usuario ha quitado el permiso justo ahora: simplemente no se avisa
        }
    }

    // Los canales existen desde Android 8; antes, el aviso se muestra sin canal
    private suspend fun crearCanal() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(CANAL, getString(Res.string.aviso_canal), NotificationManager.IMPORTANCE_DEFAULT)
        applicationContext.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    private fun appDelante(): Boolean {
        val proceso = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(proceso)
        return proceso.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    // Los últimos números vistos se guardan en el móvil, para avisar solo de lo que sea nuevo
    private fun leerUltimos(): Notificaciones {
        val datos = applicationContext.getSharedPreferences(ARCHIVO_ULTIMOS, Context.MODE_PRIVATE)
        return Notificaciones(
            mensajesNoLeidos = datos.getLong("mensajes", 0),
            ofertasPorResponder = datos.getLong("ofertas", 0),
            contraofertas = datos.getLong("contraofertas", 0),
            solicitudesAmistad = datos.getLong("solicitudes", 0),
            avisosNoLeidos = datos.getLong("avisos", 0),
        )
    }

    private fun guardarUltimos(actuales: Notificaciones) {
        applicationContext.getSharedPreferences(ARCHIVO_ULTIMOS, Context.MODE_PRIVATE).edit()
            .putLong("mensajes", actuales.mensajesNoLeidos)
            .putLong("ofertas", actuales.ofertasPorResponder)
            .putLong("contraofertas", actuales.contraofertas)
            .putLong("solicitudes", actuales.solicitudesAmistad)
            .putLong("avisos", actuales.avisosNoLeidos)
            .apply()
    }
}
