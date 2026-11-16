package com.alejandro.gametrader.admin.datos;

import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Solo entra en la app de gestión un administrador sin bloquear y con su contraseña correcta */
class UsuarioDAOTest {

    private final String hash = BCrypt.hashpw("retro2026", BCrypt.gensalt(4));

    @Test
    void unAdministradorConSuContrasenaEntra() {
        assertTrue(UsuarioDAO.puedeEntrar(hash, "ADMIN", false, "retro2026"));
    }

    @Test
    void conOtraContrasenaNoEntra() {
        assertFalse(UsuarioDAO.puedeEntrar(hash, "ADMIN", false, "otra1234"));
    }

    @Test
    void unUsuarioNormalNoEntraAunqueSuContrasenaSeaCorrecta() {
        assertFalse(UsuarioDAO.puedeEntrar(hash, "USUARIO", false, "retro2026"));
    }

    @Test
    void unAdministradorBloqueadoNoEntra() {
        assertFalse(UsuarioDAO.puedeEntrar(hash, "ADMIN", true, "retro2026"));
    }

    @Test
    void unHashQueNoEsBcryptNoDejaEntrar() {
        assertFalse(UsuarioDAO.puedeEntrar("texto-plano", "ADMIN", false, "texto-plano"));
    }

    @Test
    void laSesionGuardadaSoloValeParaUnAdministradorQueNoHaCambiadoNada() {
        java.time.Instant creada = java.time.Instant.parse("2026-11-16T10:00:00Z");
        assertTrue(UsuarioDAO.sesionValida("ADMIN", false, creada, null));
        assertTrue(UsuarioDAO.sesionValida("ADMIN", false, creada, creada.minusSeconds(3600)));
        // Si cambió la contraseña (o se cerraron sus sesiones) después de guardarla, ya no vale
        assertFalse(UsuarioDAO.sesionValida("ADMIN", false, creada, creada.plusSeconds(60)));
        assertFalse(UsuarioDAO.sesionValida("ADMIN", true, creada, null));
        assertFalse(UsuarioDAO.sesionValida("USUARIO", false, creada, null));
    }
}
