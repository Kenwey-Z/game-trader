package com.alejandro.gametrader.ui.pantallas.perfil

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.datos.UsuarioRepository
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_foto_no_valida
import com.alejandro.gametrader.ui.componentes.Mensaje
import io.ktor.http.HttpMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Pruebas de la foto de perfil: se sube al elegirla, se guarda en el usuario de la sesión y se puede quitar
@OptIn(ExperimentalCoroutinesApi::class)
class EditarPerfilViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private val conFoto = """{"id":2,"nombre":"Laura","email":"laura@test.com","fotoUrl":"/api/usuarios/2/foto?v=abc"}"""
    private val sinFoto = """{"id":2,"nombre":"Laura","email":"laura@test.com"}"""

    @Test
    fun `al elegir una foto se sube y se guarda en el usuario de la sesion`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json(conFoto) }
        val viewModel = EditarPerfilViewModel(entorno.sesion, UsuarioRepository(entorno.api, entorno.preferencias))

        viewModel.elegirFoto(byteArrayOf(1, 2, 3))
        esperarA { viewModel.estado.value.fotoUrl != null && !viewModel.estado.value.cambiandoFoto }

        assertEquals("/api/usuarios/2/foto?v=abc", viewModel.estado.value.fotoUrl)
        assertEquals("/api/usuarios/2/foto?v=abc", entorno.preferencias.actuales.usuario?.fotoUrl)
        assertEquals("/api/usuarios/me/foto", entorno.peticiones.single().url.encodedPath)
    }

    @Test
    fun `al quitarla el perfil se queda sin foto`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.method == HttpMethod.Delete) json("{}") else json(sinFoto)
        }
        val viewModel = EditarPerfilViewModel(entorno.sesion, UsuarioRepository(entorno.api, entorno.preferencias))

        viewModel.quitarFoto()
        esperarA { entorno.peticiones.size == 2 && !viewModel.estado.value.cambiandoFoto }

        assertNull(viewModel.estado.value.fotoUrl)
        assertTrue(entorno.peticiones.any { it.method == HttpMethod.Delete })
    }

    @Test
    fun `si la foto no se ha podido leer se avisa y no se sube nada`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json(conFoto) }
        val viewModel = EditarPerfilViewModel(entorno.sesion, UsuarioRepository(entorno.api, entorno.preferencias))

        viewModel.elegirFoto(null)

        assertEquals(Mensaje.DeRecursos(Res.string.error_foto_no_valida), viewModel.estado.value.errorFoto)
        assertTrue(entorno.peticiones.isEmpty())
    }
}
