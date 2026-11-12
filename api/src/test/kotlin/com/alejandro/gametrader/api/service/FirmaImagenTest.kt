package com.alejandro.gametrader.api.service

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Comprobación de la firma de las fotos: el contenido tiene que ser del tipo que se declara
class FirmaImagenTest {

    @Test
    fun `un jpg de verdad se acepta`() {
        assertTrue(esImagenDeTipo(CABECERA_JPG, "jpg"))
    }

    @Test
    fun `un png de verdad se acepta`() {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0)
        assertTrue(esImagenDeTipo(png, "png"))
    }

    @Test
    fun `un webp de verdad se acepta`() {
        val webp = "RIFF".toByteArray() + byteArrayOf(0, 0, 0, 0) + "WEBP".toByteArray()
        assertTrue(esImagenDeTipo(webp, "webp"))
    }

    @Test
    fun `un archivo de texto con tipo de imagen se rechaza`() {
        assertFalse(esImagenDeTipo("<html>hola</html>".toByteArray(), "jpg"))
    }

    @Test
    fun `un png declarado como jpg se rechaza`() {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertFalse(esImagenDeTipo(png, "jpg"))
    }

    @Test
    fun `un archivo demasiado corto se rechaza`() {
        assertFalse(esImagenDeTipo(byteArrayOf(0xFF.toByte()), "jpg"))
    }
}
