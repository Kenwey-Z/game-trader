package com.alejandro.gametrader.api.service

import com.fasterxml.jackson.databind.ObjectMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

// Cómo se lee la última versión que devuelve GitHub: el versionCode sale de la etiqueta "apk-<número>"
// y el archivo tiene que ser un APK. Sin token, no se consulta GitHub
class ActualizacionServiceTest {

    private val servicio = ActualizacionService("usuario/repositorio", token = "", ObjectMapper())

    @Test
    fun `el versionCode sale de la etiqueta`() {
        assertEquals(105, codigoDeEtiqueta("apk-105"))
        assertNull(codigoDeEtiqueta("v1.1.0"))
        assertNull(codigoDeEtiqueta("apk-uno"))
    }

    @Test
    fun `se lee la version con su APK`() {
        val respuesta = """
            {"tag_name":"apk-105","name":"Game Trader 1.1.0 (105)","body":"Comentarios en las reseñas",
             "assets":[{"id":7,"name":"notas.txt","size":10},{"id":8,"name":"game-trader.apk","size":15000000}]}
        """.trimIndent()

        val version = servicio.leerVersion(respuesta)!!

        assertEquals(105, version.codigo)
        assertEquals(8, version.idArchivo)
        assertEquals(15_000_000, version.tamano)
    }

    @Test
    fun `una version sin APK se ignora`() {
        assertNull(servicio.leerVersion("""{"tag_name":"apk-105","name":"x","assets":[]}"""))
    }

    @Test
    fun `sin token no hay actualizaciones y no se llama a GitHub`() {
        assertFalse(servicio.configurada)
        assertNull(servicio.ultimaVersion())
    }
}
