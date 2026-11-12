package com.alejandro.gametrader.datos

import com.alejandro.gametrader.AlmacenSeguroFalso
import com.alejandro.gametrader.PreferenciaDaoFalso
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.modelo.Rol
import com.alejandro.gametrader.modelo.Usuario
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

// El token de la sesión y la contraseña de la conexión nunca se guardan en Room, sino en el almacén seguro
class PreferenciasRepositoryTest {

    private val laura = Usuario(id = 2, nombre = "Laura", email = "laura@test.com", rol = Rol.USUARIO)

    @Test
    fun `el token se guarda en el almacen seguro y no en Room`() = runTest {
        val dao = PreferenciaDaoFalso()
        val almacen = AlmacenSeguroFalso()
        val preferencias = PreferenciasRepository(dao, almacen, backgroundScope)

        preferencias.guardarSesion("token-secreto", laura)
        esperarA { preferencias.actuales.token != null }

        assertEquals("token-secreto", almacen.datos["token"])
        assertFalse(dao.datos.value.values.any { it.contains("token-secreto") })
        assertEquals("token-secreto", preferencias.actuales.token)
    }

    @Test
    fun `al cerrar sesion se borra el token del almacen seguro`() = runTest {
        val almacen = AlmacenSeguroFalso()
        val preferencias = PreferenciasRepository(PreferenciaDaoFalso(), almacen, backgroundScope)
        preferencias.guardarSesion("token-secreto", laura)

        preferencias.borrarSesion()
        esperarA { preferencias.actuales.token == null }

        assertNull(almacen.datos["token"])
    }

    @Test
    fun `la contrasena de la conexion va al almacen seguro`() = runTest {
        val dao = PreferenciaDaoFalso()
        val almacen = AlmacenSeguroFalso()
        val preferencias = PreferenciasRepository(dao, almacen, backgroundScope)

        preferencias.guardarConexion("http://192.168.1.34:8080", "laura@test.com", "clave1234")
        esperarA { preferencias.actuales.contrasenaConexion == "clave1234" }

        assertFalse(dao.datos.value.values.contains("clave1234"))
    }

    @Test
    fun `un token antiguo guardado en Room se pasa al almacen seguro y se borra de Room`() = runTest {
        val dao = PreferenciaDaoFalso()
        dao.datos.value = mapOf("token" to "token-antiguo")
        val almacen = AlmacenSeguroFalso()

        PreferenciasRepository(dao, almacen, backgroundScope)
        esperarA { "token" !in dao.datos.value }

        assertEquals("token-antiguo", almacen.datos["token"])
    }
}
