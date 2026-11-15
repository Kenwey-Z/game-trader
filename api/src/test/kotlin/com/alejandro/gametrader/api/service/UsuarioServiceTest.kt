package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.junit.jupiter.api.io.TempDir
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockMultipartFile
import java.nio.file.Files
import java.nio.file.Path
import java.util.Optional
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Foto de perfil: se sube, sustituye a la anterior, se quita, y su URL cambia al cambiar de foto
class UsuarioServiceTest {

    @TempDir
    lateinit var carpeta: Path

    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private lateinit var servicio: UsuarioService
    private val usuario = Usuario(nombre = "Laura", nombreUsuario = "laura", email = "laura@test.com", contrasenaHash = "x", id = 2)
    private val jpg = MockMultipartFile("archivo", "foto.jpg", "image/jpeg", CABECERA_JPG)

    @BeforeTest
    fun preparar() {
        servicio = UsuarioService(usuarioRepository, AlmacenFotos(carpeta.toString()))
        `when`(usuarioRepository.findById(2)).thenReturn(Optional.of(usuario))
    }

    @Test
    fun `al subir la foto se guarda y el perfil trae su direccion`() {
        val respuesta = servicio.subirFoto(2, jpg)

        assertTrue(Files.exists(carpeta.resolve(usuario.foto!!)))
        assertTrue(respuesta.fotoUrl!!.startsWith("/api/usuarios/2/foto?v="))
    }

    @Test
    fun `una foto nueva sustituye a la anterior, la borra y cambia la direccion`() {
        val primera = servicio.subirFoto(2, jpg)
        val archivoAnterior = usuario.foto!!

        val segunda = servicio.subirFoto(2, jpg)

        assertFalse(Files.exists(carpeta.resolve(archivoAnterior)))
        assertNotEquals(primera.fotoUrl, segunda.fotoUrl)
    }

    @Test
    fun `al quitar la foto se borra y el perfil queda sin foto`() {
        servicio.subirFoto(2, jpg)
        val archivo = usuario.foto!!

        val respuesta = servicio.quitarFoto(2)

        assertNull(respuesta.fotoUrl)
        assertFalse(Files.exists(carpeta.resolve(archivo)))
    }

    @Test
    fun `no se admite un archivo que no es una foto`() {
        val texto = MockMultipartFile("archivo", "notas.txt", "text/plain", byteArrayOf(1))

        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ApiException> { servicio.subirFoto(2, texto) }.estado)
        assertNull(usuario.foto)
    }
}
