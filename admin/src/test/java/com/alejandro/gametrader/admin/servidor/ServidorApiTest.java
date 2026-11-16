package com.alejandro.gametrader.admin.servidor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Panel del servidor: la dirección que se comprueba, los comandos de arranque y las últimas líneas del log. */
class ServidorApiTest {

    @Test
    void laComprobacionVaA_apiVersion_aunqueLaDireccionAcabeEnBarra() {
        assertEquals("http://localhost:8080/api/version", ServidorApi.urlVersion("http://localhost:8080/"));
        assertEquals("https://x.ngrok-free.app/api/version", ServidorApi.urlVersion(" https://x.ngrok-free.app "));
    }

    @Test
    void losComandosDeArranque() {
        assertEquals(List.of("java", "-jar", "api.jar"), ServidorApi.comandoJar("java", "api.jar"));
        assertEquals(List.of("docker", "compose", "up", "-d"), ServidorApi.comandoDocker("up", "-d"));
    }

    @Test
    void delLogSeEnsenanSoloLasUltimasLineas() {
        List<String> log = List.of("1", "2", "3", "4", "5");

        assertEquals(List.of("4", "5"), ServidorApi.ultimas(log, 2));
        assertEquals(log, ServidorApi.ultimas(log, 300));
    }

    @Test
    void ngrokPublicaElPuertoDeLaApiEnSuDireccion() {
        assertEquals(List.of("ngrok", "http", "8080", "--url", "https://x.ngrok-free.dev", "--log", "stdout"),
                ServidorApi.comandoNgrok("ngrok", ServidorApi.puertoDe("http://localhost:8080"), " https://x.ngrok-free.dev "));
        assertEquals(80, ServidorApi.puertoDe("http://localhost"));
        assertEquals(8080, ServidorApi.puertoDe("no es una url"));
    }

    @Test
    void elTunelSoloEstaCerradoCuandoNgrokLoDice() {
        // Con la API parada ngrok contesta con otro error: el túnel sigue abierto y no hay que lanzar otro ngrok
        assertTrue(ServidorApi.tunelAbierto(null));
        assertTrue(ServidorApi.tunelAbierto("ERR_NGROK_8012"));
        assertFalse(ServidorApi.tunelAbierto("ERR_NGROK_3200"));
    }
}
