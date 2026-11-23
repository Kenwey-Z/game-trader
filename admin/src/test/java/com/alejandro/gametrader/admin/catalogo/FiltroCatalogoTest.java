package com.alejandro.gametrader.admin.catalogo;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lectura de las listas de libretro y reglas del catálogo: qué entra, con qué título, en qué regiones y sin repetir. */
class FiltroCatalogoTest {

    private static final String LISTA = """
            clrmamepro (
            	name "Nintendo - Nintendo Entertainment System"
            )

            game (
            	name "Super Mario Bros. 3 (USA)"
            	region "USA"
            	rom ( name "Super Mario Bros. 3 (USA).nes" size 393232 crc A0B0B742 )
            )
            game (
            	name "Super Mario Bros. 3 (USA) (Rev 1)"
            	region "USA"
            	rom ( name "Super Mario Bros. 3 (USA) (Rev 1).nes" size 393232 crc 2E6301ED )
            )
            game (
            	name "Legend of Zelda, The (USA, Europe)"
            	rom ( name "Legend of Zelda, The (USA, Europe).nes" size 131088 crc 3FE272FB )
            )
            game (
            	name "Final Fantasy VII (Spain) (Disc 1)"
            	serial "SCES-00900, SCES-00901"
            	rom ( name "Final Fantasy VII (Spain) (Disc 1).bin" size 1 crc 1 )
            )
            game (
            	name "Tetris (World) (Proto 2)"
            	rom ( name "Tetris (World) (Proto 2).nes" size 1 crc 1 )
            )
            game (
            	name "Super Mario Bros. (Japan) (Virtual Console)"
            	rom ( name "x.nes" size 1 crc 1 )
            )
            game (
            	name "Contra (China) (Unl)"
            	rom ( name "x.nes" size 1 crc 1 )
            )
            game (
            	name "Dragon Quest (Taiwan)"
            	rom ( name "x.nes" size 1 crc 1 )
            )
            game (
            	name "[BIOS] Famicom Disk System (Japan)"
            	rom ( name "x.rom" size 1 crc 1 )
            )
            game (
            	name "Zelda II - The Adventure of Link (World) (REV-G) (NES Conversion)"
            	rom ( name "Zelda II - The Adventure of Link (World) (REV-G) (NES Conversion) (Aftermarket) (Unl).sfc" size 1 crc 1 )
            )
            game (
            	name "Pac-Man (USA) (Namcot Collection)"
            	rom ( name "x.nes" size 1 crc 1 )
            )
            game (
            	name "Mega Man 2 (World) (Aftermarket)"
            	rom ( name "y.nes" size 1 crc 1 )
            )
            """;

    private List<FiltroCatalogo.JuegoImportado> juegos() {
        return FiltroCatalogo.filtrar(LectorDat.leer(LISTA));
    }

    @Test
    void leeElNombreYElCodigoDeSerieDeCadaJuego() {
        List<LectorDat.EntradaDat> entradas = LectorDat.leer(LISTA);
        assertEquals(12, entradas.size());
        assertEquals("Super Mario Bros. 3 (USA)", entradas.get(0).nombre());
        assertNull(entradas.get(0).serie());
        assertEquals("SCES-00900, SCES-00901", entradas.get(3).serie());
    }

    @Test
    void soloEntranLosLanzamientosComercialesDeLasRegionesDeLaApp() {
        List<String> titulos = juegos().stream().map(j -> j.titulo() + " " + j.region()).toList();
        assertEquals(List.of(
                "Super Mario Bros. 3 NTSC_U",
                "The Legend of Zelda NTSC_U",
                "The Legend of Zelda PAL",
                "Final Fantasy VII PAL_ESP"), titulos);
    }

    @Test
    void lasRevisionesDeUnJuegoCuentanUnaVezYQuedanComoNombresAlternativos() {
        FiltroCatalogo.JuegoImportado mario = juegos().get(0);
        assertEquals("Super Mario Bros. 3 (USA)", mario.nombreOriginal());
        assertEquals(List.of("Super Mario Bros. 3 (USA)", "Super Mario Bros. 3 (USA) (Rev 1)"), mario.nombresOriginales());
    }

    @Test
    void lasEtiquetasDeLosArchivosTambienCuentan() {
        LectorDat.EntradaDat zelda = LectorDat.leer(LISTA).get(9);
        assertTrue(zelda.archivos().contains("(Aftermarket) (Unl)"));
    }

    @Test
    void deVariosCodigosDeSerieSeGuardaElPrimero() {
        assertEquals("SCES-00900", juegos().get(3).codigoSerie());
    }

    @Test
    void elArticuloVaDelanteDelTituloYAntesDelSubtitulo() {
        assertEquals("The Legend of Zelda - A Link to the Past", FiltroCatalogo.titulo("Legend of Zelda, The - A Link to the Past (USA)"));
        assertEquals("Ultimate Collection", FiltroCatalogo.titulo("Ultimate Collection (Europe)"));
    }

    @Test
    void elContenidoDescargableNoEntra() {
        List<FiltroCatalogo.JuegoImportado> juegos = FiltroCatalogo.filtrar(List.of(
                new LectorDat.EntradaDat("Brain Age - Taisen Training (Japan) (Multiplayer) (DS Broadcast)", null),
                new LectorDat.EntradaDat("One Piece - Unlimited World Red - Robin School Pack (Europe) (DLC)", null),
                new LectorDat.EntradaDat("Avatar - The Last Airbender (Europe)", null)));
        assertEquals(List.of("Avatar - The Last Airbender"), juegos.stream().map(FiltroCatalogo.JuegoImportado::titulo).toList());
    }

    @Test
    void unTituloMasLargoQueLaColumnaNoEntra() {
        String largo = "Juego " + "muy ".repeat(40) + "largo";
        assertTrue(largo.length() > FiltroCatalogo.LARGO_MAXIMO_TITULO);
        assertTrue(FiltroCatalogo.filtrar(List.of(new LectorDat.EntradaDat(largo + " (Japan)", null))).isEmpty());
    }

    @Test
    void cadaPaisVaASuRegion() {
        assertEquals(RegionJuego.PAL_ESP, FiltroCatalogo.region("Spain"));
        assertEquals(RegionJuego.PAL, FiltroCatalogo.region("Germany"));
        assertEquals(RegionJuego.NTSC_U, FiltroCatalogo.region("Canada"));
        assertEquals(RegionJuego.NTSC_J, FiltroCatalogo.region("Japan"));
        assertEquals(RegionJuego.OTRA, FiltroCatalogo.region("World"));
        assertNull(FiltroCatalogo.region("Brazil"));
        assertTrue(FiltroCatalogo.regiones("Kirby (En,Fr,De) (Rev 1)").isEmpty());
    }
}
