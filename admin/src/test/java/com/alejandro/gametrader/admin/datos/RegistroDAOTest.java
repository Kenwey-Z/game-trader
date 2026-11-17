package com.alejandro.gametrader.admin.datos;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Registro de moderación: cómo se guarda el motivo, cómo se nombra un anuncio y que las acciones son las de MySQL. */
class RegistroDAOTest {

    @Test
    void unMotivoVacioNoSeGuardaYUnoLargoSeRecorta() {
        assertNull(RegistroDAO.limpiarMotivo(null));
        assertNull(RegistroDAO.limpiarMotivo("   "));
        assertEquals("Spam", RegistroDAO.limpiarMotivo("  Spam \n"));
        assertEquals(500, RegistroDAO.limpiarMotivo("x".repeat(800)).length());
    }

    @Test
    void elAnuncioQuedaConSuTituloYSuNumero() {
        // Así se puede encontrar en el registro aunque el anuncio se haya borrado
        assertEquals("Game Boy Color (#42)", RegistroDAO.descripcionAnuncio("Game Boy Color", 42));
    }

    @Test
    void lasAccionesSonLasMismasQueEnLaBaseDeDatos() throws IOException {
        String esquema = Files.readString(Path.of("../database/schema.sql"));
        Matcher m = Pattern.compile("CREATE TABLE registro_moderacion \\(.*?accion\\s+ENUM\\(([^)]*)\\)", Pattern.DOTALL).matcher(esquema);
        assertTrue(m.find(), "No se encuentra la tabla registro_moderacion en schema.sql");
        List<String> enMySQL = Arrays.stream(m.group(1).split(",")).map(s -> s.trim().replace("'", "")).toList();
        assertEquals(enMySQL, RegistroDAO.ACCIONES);
    }

    @Test
    void unaSancionConFechaApuntaHastaCuando() {
        assertEquals("@marcos", RegistroDAO.descripcionUsuario("@marcos", null));
        assertEquals("@marcos → 20/11/2026 18:00",
                RegistroDAO.descripcionUsuario("@marcos", java.time.LocalDateTime.of(2026, 11, 20, 18, 0)));
    }
}
