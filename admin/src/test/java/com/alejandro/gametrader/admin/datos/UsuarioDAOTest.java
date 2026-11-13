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
}
