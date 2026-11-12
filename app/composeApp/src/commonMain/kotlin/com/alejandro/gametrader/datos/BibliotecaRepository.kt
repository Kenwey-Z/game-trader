package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.DestacadoPeticion
import com.alejandro.gametrader.datos.remoto.ElementoBibliotecaPeticion
import com.alejandro.gametrader.datos.remoto.ValoracionPeticion
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.ElementoBiblioteca
import com.alejandro.gametrader.modelo.PerfilPublico
import com.alejandro.gametrader.modelo.Valoracion

// Biblioteca personal: la mía, las de otros usuarios con su perfil y sus valoraciones, y descubrir bibliotecas
class BibliotecaRepository(private val api: ClienteApi) {

    suspend fun miBiblioteca(): List<ElementoBiblioteca> = api.get("/api/usuarios/me/biblioteca")

    suspend fun anadir(peticion: ElementoBibliotecaPeticion): ElementoBiblioteca =
        api.post("/api/usuarios/me/biblioteca", peticion)

    suspend fun editar(id: Long, peticion: ElementoBibliotecaPeticion): ElementoBiblioteca =
        api.put("/api/usuarios/me/biblioteca/$id", peticion)

    suspend fun quitar(id: Long) = api.delete("/api/usuarios/me/biblioteca/$id")

    // Marca o desmarca un objeto como juego favorito. La API no deja tener más de MAXIMO_FAVORITOS
    suspend fun destacar(id: Long, destacado: Boolean): ElementoBiblioteca =
        api.put("/api/usuarios/me/biblioteca/$id/destacado", DestacadoPeticion(destacado))

    // La foto se prepara antes en JPEG, igual que las de los anuncios
    suspend fun subirFoto(id: Long, bytes: ByteArray): ElementoBiblioteca =
        api.subirArchivo("/api/usuarios/me/biblioteca/$id/foto", bytes, "foto.jpg", "image/jpeg")

    suspend fun perfil(usuarioId: Long): PerfilPublico = api.get("/api/usuarios/$usuarioId")

    suspend fun bibliotecaDe(usuarioId: Long): List<ElementoBiblioteca> = api.get("/api/usuarios/$usuarioId/biblioteca")

    suspend fun valoraciones(usuarioId: Long): List<Valoracion> = api.get("/api/usuarios/$usuarioId/valoraciones")

    // Crea mi valoración de esa biblioteca o la cambia si ya la había valorado
    suspend fun valorar(usuarioId: Long, puntuacion: Int, comentario: String?): Valoracion =
        api.put("/api/usuarios/$usuarioId/valoraciones", ValoracionPeticion(puntuacion, comentario?.trim()?.ifBlank { null }))

    suspend fun descubrir(texto: String, plataformaId: Long?): List<PerfilPublico> =
        api.get("/api/bibliotecas", mapOf("texto" to texto.trim().ifBlank { null }, "plataformaId" to plataformaId))

    // Anuncios activos (disponibles y reservados) de un usuario, para su perfil público
    suspend fun anunciosDe(usuarioId: Long): List<Anuncio> = api.get("/api/anuncios", mapOf("vendedorId" to usuarioId))

    fun urlFoto(rutaRelativa: String): String = api.urlCompleta(rutaRelativa)
}
