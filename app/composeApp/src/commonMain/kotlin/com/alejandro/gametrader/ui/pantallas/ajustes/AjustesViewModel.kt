package com.alejandro.gametrader.ui.pantallas.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.Preferencias
import com.alejandro.gametrader.datos.PreferenciasRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.Idioma
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.UsuarioRepository
import com.alejandro.gametrader.datos.Tema
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Resultado del botón "Probar conexión"
sealed interface PruebaConexion {
    data object Probando : PruebaConexion
    data class Correcta(val nombre: String, val version: String) : PruebaConexion
    data class Fallida(val mensaje: Mensaje) : PruebaConexion
}

data class AjustesUiState(
    val urlServidor: String = "",
    val usuario: String = "",
    val contrasena: String = "",
    val errorUrl: ErrorCampo? = null,
    val prueba: PruebaConexion? = null,
    val guardado: Boolean = false,
    val tema: Tema = Tema.SISTEMA,
    val idioma: Idioma = Idioma.SISTEMA,
    // Interruptor de la biblioteca: solo existe con la sesión iniciada
    val aceptaOfertasBiblioteca: Boolean? = null,
    val errorBiblioteca: Mensaje? = null,
)

// Ajustes de la app. La conexión se guarda al pulsar "Guardar"; el tema se aplica nada más elegirlo
class AjustesViewModel(
    private val preferencias: PreferenciasRepository,
    private val sesion: SesionRepository,
    private val usuarios: UsuarioRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(desde(preferencias.actuales))
    val estado: StateFlow<AjustesUiState> = _estado.asStateFlow()

    fun cambiarUrl(texto: String) = _estado.update { it.copy(urlServidor = texto, errorUrl = null, prueba = null, guardado = false) }
    fun cambiarUsuario(texto: String) = _estado.update { it.copy(usuario = texto, guardado = false) }
    fun cambiarContrasena(texto: String) = _estado.update { it.copy(contrasena = texto, guardado = false) }

    // Prueba la dirección escrita, aunque todavía no se haya guardado
    fun probarConexion() {
        val url = _estado.value.urlServidor
        val error = Validacion.urlServidor(url)
        if (error != null) {
            _estado.update { it.copy(errorUrl = error) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(prueba = PruebaConexion.Probando) }
            val resultado = try {
                val version = sesion.probarConexion(url)
                PruebaConexion.Correcta(version.nombre, version.version)
            } catch (e: Exception) {
                PruebaConexion.Fallida(e.aMensaje())
            }
            _estado.update { it.copy(prueba = resultado) }
        }
    }

    fun guardarConexion() {
        val actual = _estado.value
        val error = Validacion.urlServidor(actual.urlServidor)
        if (error != null) {
            _estado.update { it.copy(errorUrl = error) }
            return
        }
        viewModelScope.launch {
            preferencias.guardarConexion(actual.urlServidor, actual.usuario, actual.contrasena)
            _estado.update { it.copy(guardado = true) }
        }
    }

    // Vuelve a la URL por defecto de la plataforma y borra el usuario y la contraseña guardados
    fun restablecerConexion() {
        viewModelScope.launch {
            preferencias.restablecerConexion()
            val porDefecto = Preferencias()
            _estado.update {
                it.copy(
                    urlServidor = porDefecto.urlServidor,
                    usuario = porDefecto.usuarioConexion,
                    contrasena = porDefecto.contrasenaConexion,
                    errorUrl = null,
                    prueba = null,
                    guardado = true,
                )
            }
        }
    }

    // El idioma se aplica al momento: la app se vuelve a dibujar con los textos nuevos
    fun cambiarIdioma(idioma: Idioma) {
        _estado.update { it.copy(idioma = idioma) }
        viewModelScope.launch { preferencias.guardarIdioma(idioma) }
    }

    fun cambiarTema(tema: Tema) {
        _estado.update { it.copy(tema = tema) }
        viewModelScope.launch { preferencias.guardarTema(tema) }
    }

    // Se guarda en la API. Si falla, el interruptor vuelve a como estaba y se avisa
    fun cambiarAceptaOfertas(acepta: Boolean) {
        val anterior = _estado.value.aceptaOfertasBiblioteca
        _estado.update { it.copy(aceptaOfertasBiblioteca = acepta, errorBiblioteca = null) }
        viewModelScope.launch {
            try {
                usuarios.cambiarAceptaOfertas(acepta)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(aceptaOfertasBiblioteca = anterior, errorBiblioteca = e.aMensaje()) }
            }
        }
    }

    private fun desde(datos: Preferencias) = AjustesUiState(
        urlServidor = datos.urlServidor,
        usuario = datos.usuarioConexion,
        contrasena = datos.contrasenaConexion,
        tema = datos.tema,
        idioma = datos.idioma,
        aceptaOfertasBiblioteca = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.aceptaOfertasBiblioteca,
    )
}
