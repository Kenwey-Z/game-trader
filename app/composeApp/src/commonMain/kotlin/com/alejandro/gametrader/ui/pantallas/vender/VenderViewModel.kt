package com.alejandro.gametrader.ui.pantallas.vender

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.datos.remoto.AnuncioPeticion
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.JuegoCatalogo
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.modelo.Producto
import com.alejandro.gametrader.modelo.Sancion
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.modelo.sancionDe
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_anuncio_no_existe
import com.alejandro.gametrader.recursos.error_foto_no_valida
import com.alejandro.gametrader.recursos.error_maximo_fotos
import com.alejandro.gametrader.recursos.error_subir_fotos
import com.alejandro.gametrader.recursos.error_vendido_no_editable
import com.alejandro.gametrader.ui.componentes.BuscadorCatalogo
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val MAXIMO_FOTOS = 5

// Una foto del formulario: o ya está subida a la API (al editar) o es nueva y está preparada para subirse
sealed interface FotoFormulario {
    data class Existente(val id: Long, val url: String) : FotoFormulario

    // La clave distingue dos fotos nuevas aunque tengan los mismos bytes
    class Nueva(val clave: Long, val bytes: ByteArray) : FotoFormulario
}

data class VenderUiState(
    val titulo: String = "",
    val tipo: TipoProducto? = null,
    val plataformaId: Long? = null,
    // Solo en las consolas: Fat, Slim... Es opcional
    val modeloId: Long? = null,
    val precio: String = "",
    val conservacion: EstadoConservacion? = null,
    val incluyeCaja: Boolean = false,
    val incluyeManual: Boolean = false,
    // Ficha retro: región (si se elige un juego del catálogo, la suya) e insertos
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
    val descripcion: String = "",
    val fotos: List<FotoFormulario> = emptyList(),
    val plataformas: List<Plataforma> = emptyList(),
    val sugerencias: List<Producto> = emptyList(),
    // Juego del catálogo elegido en el buscador. Null si el título se escribe a mano
    val juego: JuegoCatalogo? = null,
    val errorTitulo: ErrorCampo? = null,
    val errorTipo: ErrorCampo? = null,
    val errorPlataforma: ErrorCampo? = null,
    val errorPrecio: ErrorCampo? = null,
    val errorConservacion: ErrorCampo? = null,
    val errorDescripcion: ErrorCampo? = null,
    // Al editar, primero se carga el anuncio; al publicar uno nuevo no hay nada que cargar
    val carga: EstadoCarga<Unit> = EstadoCarga.Contenido(Unit),
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    // Id del anuncio guardado: la pantalla lo usa para abrir su detalle
    val guardadoId: Long? = null,
    // Si el administrador no le deja publicar: el motivo y cuánto falta. Null si puede publicar
    val sinPublicar: Sancion? = null,
)

private const val ESPERA_SUGERENCIAS_MS = 300L

// Formulario para publicar un anuncio nuevo (anuncioId = null) o editar uno existente. Si se abre desde
// "Poner a la venta" en mi biblioteca, empieza rellenado con los datos de ese objeto
class VenderViewModel(
    private val anuncioId: Long?,
    private val anuncios: AnuncioRepository,
    private val bibliotecas: BibliotecaRepository,
    catalogo: CatalogoRepository,
    private val elementoBibliotecaId: Long? = null,
) : ViewModel() {

    private val _estado = MutableStateFlow(VenderUiState())
    val estado: StateFlow<VenderUiState> = _estado.asStateFlow()

    // Buscador del catálogo de juegos, que se lanza al escribir el título
    val buscador = BuscadorCatalogo(catalogo, viewModelScope)

    // Id del anuncio que se está editando. Si al publicar se crea el anuncio pero falla alguna foto,
    // pasa a valer el del anuncio creado, y el siguiente intento ya edita en vez de crear otro
    private var idEnEdicion: Long? = anuncioId
    private val fotosBorradas = mutableListOf<Long>()
    private var busquedaSugerencias: Job? = null
    private var siguienteClave = 0L

    val editando: Boolean get() = anuncioId != null

    init {
        cargarPlataformas()
        if (anuncioId != null) cargarAnuncio(anuncioId) else comprobarSiPuedePublicar()
        if (elementoBibliotecaId != null) rellenarDesdeBiblioteca(elementoBibliotecaId)
    }

    // Si había un juego del catálogo y se cambia el título a mano, deja de estar enlazado: pasa a ser texto libre
    fun cambiarTitulo(texto: String) {
        _estado.update {
            val juego = it.juego?.takeIf { juego -> juego.titulo == texto }
            it.copy(titulo = texto, juego = juego, errorTitulo = null, error = null)
        }
        buscarSugerencias()
    }

    // Al elegir un juego del catálogo se rellenan el título, el tipo (juego) y la plataforma con los suyos
    fun elegirJuego(juego: JuegoCatalogo) {
        busquedaSugerencias?.cancel()
        buscador.limpiar()
        _estado.update {
            it.copy(
                titulo = juego.titulo,
                tipo = TipoProducto.JUEGO,
                plataformaId = juego.plataformaId,
                modeloId = null,
                juego = juego,
                region = juego.region,
                sugerencias = emptyList(),
                errorTitulo = null,
                errorTipo = null,
                errorPlataforma = null,
            )
        }
    }

    // Quita el juego del catálogo y deja el título para escribirlo a mano
    fun quitarJuego() = _estado.update { it.copy(juego = null) }

    // Al elegir una sugerencia, se rellenan el título, el tipo y la plataforma del producto existente
    fun elegirSugerencia(producto: Producto) {
        busquedaSugerencias?.cancel()
        _estado.update {
            it.copy(
                titulo = producto.titulo,
                tipo = producto.tipo,
                plataformaId = producto.plataformaId,
                modeloId = null,
                sugerencias = emptyList(),
                errorTitulo = null,
                errorTipo = null,
                errorPlataforma = null,
            )
        }
    }

    // El modelo solo tiene sentido en una consola: al cambiar a juego o accesorio se borra
    // El catálogo solo tiene juegos: si se cambia a consola o accesorio, el juego elegido se quita
    fun cambiarTipo(tipo: TipoProducto) = _estado.update {
        it.copy(
            tipo = tipo,
            errorTipo = null,
            modeloId = if (tipo == TipoProducto.CONSOLA) it.modeloId else null,
            juego = it.juego.takeIf { tipo == TipoProducto.JUEGO },
        )
    }

    fun cambiarPlataforma(id: Long) {
        _estado.update {
            it.copy(plataformaId = id, modeloId = null, errorPlataforma = null, juego = it.juego?.takeIf { juego -> juego.plataformaId == id })
        }
        buscarSugerencias()
    }

    fun cambiarModelo(id: Long?) = _estado.update { it.copy(modeloId = id) }

    fun cambiarPrecio(texto: String) = _estado.update { it.copy(precio = texto, errorPrecio = null, error = null) }
    fun cambiarConservacion(valor: EstadoConservacion) = _estado.update { it.copy(conservacion = valor, errorConservacion = null) }
    fun cambiarCaja(valor: Boolean) = _estado.update { it.copy(incluyeCaja = valor) }
    fun cambiarManual(valor: Boolean) = _estado.update { it.copy(incluyeManual = valor) }
    fun cambiarInsertos(valor: Boolean) = _estado.update { it.copy(incluyeInsertos = valor) }
    fun cambiarRegion(region: RegionJuego?) = _estado.update { it.copy(region = region) }
    fun cambiarDescripcion(texto: String) = _estado.update { it.copy(descripcion = texto, errorDescripcion = null) }

    // Añade las fotos elegidas hasta llegar a 5. Si se eligen más, se avisa y se ignoran las que sobran
    fun anadirFotos(fotos: List<ByteArray?>) {
        val validas = fotos.filterNotNull()
        val huecos = MAXIMO_FOTOS - _estado.value.fotos.size
        val nuevas = validas.take(huecos.coerceAtLeast(0)).map { FotoFormulario.Nueva(siguienteClave++, it) }
        val error = when {
            validas.size > huecos -> Mensaje.DeRecursos(Res.string.error_maximo_fotos)
            validas.size < fotos.size -> Mensaje.DeRecursos(Res.string.error_foto_no_valida)
            else -> null
        }
        _estado.update { it.copy(fotos = it.fotos + nuevas, error = error) }
    }

    // Cambia los bytes de una foto nueva (por ejemplo, ya girada) sin moverla de su sitio
    fun cambiarFotoNueva(foto: FotoFormulario.Nueva, bytes: ByteArray) = _estado.update { estado ->
        estado.copy(fotos = estado.fotos.map { if (it === foto) FotoFormulario.Nueva(foto.clave, bytes) else it })
    }

    fun quitarFoto(foto: FotoFormulario) {
        if (foto is FotoFormulario.Existente) fotosBorradas += foto.id
        _estado.update { it.copy(fotos = it.fotos - foto, error = null) }
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.enviando) return
        val validado = actual.copy(
            errorTitulo = Validacion.titulo(actual.titulo),
            errorTipo = if (actual.tipo == null) ErrorCampo.OBLIGATORIO else null,
            errorPlataforma = if (actual.plataformaId == null) ErrorCampo.OBLIGATORIO else null,
            errorPrecio = Validacion.importe(actual.precio),
            errorConservacion = if (actual.conservacion == null) ErrorCampo.OBLIGATORIO else null,
            errorDescripcion = Validacion.opcional(actual.descripcion, Limites.DESCRIPCION_ANUNCIO),
        )
        val hayErrores = listOf(
            validado.errorTitulo, validado.errorTipo, validado.errorPlataforma,
            validado.errorPrecio, validado.errorConservacion, validado.errorDescripcion,
        ).any { it != null }
        if (hayErrores) {
            _estado.value = validado
            return
        }
        val peticion = AnuncioPeticion(
            titulo = actual.titulo.trim(),
            tipo = actual.tipo!!,
            plataformaId = actual.plataformaId!!,
            modeloId = actual.modeloId.takeIf { actual.tipo == TipoProducto.CONSOLA },
            descripcion = actual.descripcion.trim().ifBlank { null },
            precio = Validacion.leerImporte(actual.precio)!!,
            conservacion = actual.conservacion!!,
            incluyeCaja = actual.incluyeCaja,
            incluyeManual = actual.incluyeManual,
            juegoId = actual.juego?.id,
            region = actual.juego?.region ?: actual.region,
            incluyeInsertos = actual.incluyeInsertos,
        )
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            try {
                val id = guardarAnuncio(peticion)
                _estado.update { it.copy(guardadoId = id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errores = (e as? ErrorApi)?.errores
                // Si le han quitado publicar mientras rellenaba el formulario, se le enseña el motivo como al abrirlo
                if (errores?.get("publicar") == "sancion") {
                    _estado.update { it.copy(sinPublicar = sancionDe(errores)) }
                } else {
                    _estado.update { it.copy(error = e.aMensajeGuardado()) }
                }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }

    // Guarda los datos, borra las fotos quitadas y sube las nuevas, una a una y en orden
    private suspend fun guardarAnuncio(peticion: AnuncioPeticion): Long {
        val id = idEnEdicion?.let { anuncios.actualizar(it, peticion).id } ?: anuncios.publicar(peticion).id
        idEnEdicion = id

        while (fotosBorradas.isNotEmpty()) {
            anuncios.borrarFoto(fotosBorradas.first())
            fotosBorradas.removeAt(0)
        }
        try {
            _estado.value.fotos.filterIsInstance<FotoFormulario.Nueva>().forEach { nueva ->
                val subida = anuncios.subirFoto(id, nueva.bytes)
                // La foto ya subida pasa a ser "existente", para no subirla otra vez si se reintenta
                _estado.update { estado ->
                    estado.copy(fotos = estado.fotos.map { if (it === nueva) FotoFormulario.Existente(subida.id, subida.url) else it })
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ErrorFotos(e)
        }
        return id
    }

    // Avisa a la pantalla de que el anuncio ya se ha guardado pero alguna foto no se ha subido
    private class ErrorFotos(causa: Exception) : Exception(causa)

    // Si falla una foto, el anuncio ya está guardado: se explica así para que el usuario reintente
    private fun Exception.aMensajeGuardado(): Mensaje =
        if (this is ErrorFotos) Mensaje.DeRecursos(Res.string.error_subir_fotos)
        else aMensaje(mapOf(409 to Res.string.error_vendido_no_editable))

    // Al abrir el formulario de publicar se mira si puede. Si falla (sin conexión), se deja rellenar: al publicar,
    // la API lo vuelve a comprobar
    private fun comprobarSiPuedePublicar() {
        viewModelScope.launch {
            try {
                // Solo pone la sanción, nunca la quita: si esta respuesta llega tarde, después de que al publicar la
                // API haya dicho que no se puede, no debe borrar ese aviso
                val sancion = anuncios.estadoPublicar().sancion() ?: return@launch
                _estado.update { it.copy(sinPublicar = sancion) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Sin conexión no se sabe: se deja rellenar, y al publicar la API lo vuelve a comprobar
            }
        }
    }

    // La cuenta atrás ha llegado a cero: ya puede publicar
    fun sinPublicarTerminado() = _estado.update { it.copy(sinPublicar = null) }

    // Formulario listo para publicar otro anuncio, después de haber publicado uno
    fun reiniciar() {
        idEnEdicion = null
        fotosBorradas.clear()
        _estado.value = VenderUiState(plataformas = _estado.value.plataformas)
    }

    fun urlFoto(rutaRelativa: String): String = anuncios.urlFoto(rutaRelativa)

    private fun buscarSugerencias() {
        busquedaSugerencias?.cancel()
        val texto = _estado.value.titulo.trim()
        // En el catálogo solo hay juegos, y si ya se eligió uno no hace falta buscar más
        val actual = _estado.value
        if (actual.juego == null && (actual.tipo == null || actual.tipo == TipoProducto.JUEGO)) {
            buscador.buscar(texto, actual.plataformaId)
        } else {
            buscador.limpiar()
        }
        if (texto.length < 2) {
            _estado.update { it.copy(sugerencias = emptyList()) }
            return
        }
        busquedaSugerencias = viewModelScope.launch {
            delay(ESPERA_SUGERENCIAS_MS)
            val resultado = cargarEstado { anuncios.productos(_estado.value.plataformaId, texto) }
            val sugerencias = (resultado as? EstadoCarga.Contenido)?.datos.orEmpty()
                .filterNot { it.titulo.equals(texto, ignoreCase = true) }
                .take(5)
            _estado.update { it.copy(sugerencias = sugerencias) }
        }
    }

    private fun cargarPlataformas() {
        viewModelScope.launch {
            val resultado = cargarEstado { anuncios.plataformas() }
            if (resultado is EstadoCarga.Contenido) _estado.update { it.copy(plataformas = resultado.datos) }
        }
    }

    private fun rellenarDesdeBiblioteca(id: Long) {
        viewModelScope.launch {
            val elemento = runCatching { bibliotecas.miBiblioteca().first { it.id == id } }.getOrNull() ?: return@launch
            _estado.update {
                it.copy(
                    titulo = elemento.titulo,
                    tipo = elemento.tipo,
                    plataformaId = elemento.plataformaId,
                    conservacion = elemento.conservacion,
                    incluyeCaja = elemento.incluyeCaja,
                    incluyeManual = elemento.incluyeManual,
                    juego = elemento.juego,
                    region = elemento.region,
                    incluyeInsertos = elemento.incluyeInsertos,
                )
            }
        }
    }

    fun reintentarCarga() {
        if (anuncioId != null) cargarAnuncio(anuncioId)
    }

    private fun cargarAnuncio(id: Long) {
        viewModelScope.launch {
            _estado.update { it.copy(carga = EstadoCarga.Cargando) }
            when (val resultado = cargarEstado(mapOf(404 to Res.string.error_anuncio_no_existe)) { anuncios.detalle(id) }) {
                is EstadoCarga.Contenido -> rellenar(resultado.datos)
                is EstadoCarga.Error -> _estado.update { it.copy(carga = resultado) }
                EstadoCarga.Cargando -> Unit
            }
        }
    }

    private fun rellenar(anuncio: Anuncio) {
        _estado.update {
            it.copy(
                titulo = anuncio.titulo,
                tipo = anuncio.tipo,
                plataformaId = anuncio.plataformaId,
                modeloId = anuncio.modeloId,
                precio = formatearPrecioEditable(anuncio.precio),
                conservacion = anuncio.conservacion,
                incluyeCaja = anuncio.incluyeCaja,
                incluyeManual = anuncio.incluyeManual,
                descripcion = anuncio.descripcion.orEmpty(),
                juego = anuncio.juego,
                region = anuncio.region,
                incluyeInsertos = anuncio.incluyeInsertos,
                fotos = anuncio.fotos.sortedBy { foto -> foto.posicion }.map { foto -> FotoFormulario.Existente(foto.id, foto.url) },
                carga = EstadoCarga.Contenido(Unit),
                error = if (anuncio.estado == EstadoAnuncio.VENDIDO) Mensaje.DeRecursos(Res.string.error_vendido_no_editable) else null,
            )
        }
    }
}

// 45.5 se edita como "45,50", con coma decimal
fun formatearPrecioEditable(precio: Double): String {
    val centimos = kotlin.math.round(precio * 100).toLong()
    return "${centimos / 100},${(centimos % 100).toString().padStart(2, '0')}"
}
