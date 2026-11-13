package com.alejandro.gametrader.admin.informes;

import com.alejandro.gametrader.admin.Textos;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.ResourceBundle;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Todas las plantillas compilan, y los textos de la app existen en castellano y en gallego */
class GeneradorInformesTest {

    @Test
    void todasLasPlantillasCompilan() {
        for (TipoInforme tipo : TipoInforme.values()) {
            assertDoesNotThrow(() -> GeneradorInformes.compilar(tipo), tipo.archivo());
        }
    }

    @Test
    void elGallegoTieneLosMismosTextosQueElCastellano() {
        ResourceBundle castellano = ResourceBundle.getBundle("textos", Locale.ROOT);
        ResourceBundle gallego = ResourceBundle.getBundle("textos", Locale.forLanguageTag("gl"));
        assertEquals(castellano.keySet(), gallego.keySet());
        Textos.usarIdioma(Locale.forLanguageTag("gl"));
        assertEquals("Xerar PDF", Textos.t("informes.generar"));
    }
}
