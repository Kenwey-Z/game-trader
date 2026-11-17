package com.alejandro.gametrader.api.service

import com.fasterxml.jackson.databind.ObjectMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

// Cómo se lee la última versión que devuelve GitHub: el versionCode sale de la etiqueta "apk-<número>"
// y el archivo es el APK para Android o el instalador .exe para el escritorio. Sin token, no se consulta GitHub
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
    fun `la misma version da el APK a Android y el instalador al escritorio`() {
        val respuesta = """
            {"tag_name":"apk-120","name":"Game Trader 1.3.0 (120)",
             "assets":[{"id":8,"name":"game-trader.apk","size":15000000},{"id":9,"name":"game-trader-instalador.exe","size":155000000}]}
        """.trimIndent()

        val android = servicio.leerVersion(respuesta, PlataformaActualizacion.ANDROID)!!
        val escritorio = servicio.leerVersion(respuesta, PlataformaActualizacion.ESCRITORIO)!!

        assertEquals(8, android.idArchivo)
        assertEquals(9, escritorio.idArchivo)
        assertEquals(155_000_000, escritorio.tamano)
        assertEquals(120, escritorio.codigo)
    }

    @Test
    fun `una version sin instalador no se ofrece al escritorio`() {
        val soloApk = """{"tag_name":"apk-120","name":"x","assets":[{"id":8,"name":"game-trader.apk","size":1}]}"""

        assertNull(servicio.leerVersion(soloApk, PlataformaActualizacion.ESCRITORIO))
    }

    @Test
    fun `sin token no hay actualizaciones y no se llama a GitHub`() {
        assertFalse(servicio.configurada)
        assertNull(servicio.ultimaVersion())
    }

    @Test
    fun `mientras falta el instalador de Windows se vuelve a preguntar a GitHub enseguida`() {
        val soloApk = """{"tag_name":"apk-131","assets":[{"id":1,"name":"game-trader.apk","size":5}]}"""
        val completa = """{"tag_name":"apk-131","assets":[{"id":1,"name":"game-trader.apk","size":5},{"id":2,"name":"game-trader-instalador.exe","size":9}]}"""

        assertEquals(java.time.Duration.ofMinutes(1), servicio.tiempoCache(soloApk))
        assertEquals(java.time.Duration.ofMinutes(10), servicio.tiempoCache(completa))
    }
}
