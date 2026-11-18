package com.alejandro.gametrader.datos.local

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

// La migración de la base de datos local de la versión 2 a la 3, sobre un SQLite de verdad: los favoritos que había
// en el dispositivo quedan apuntados para subirlos a la cuenta, y su tabla desaparece sin tocar las demás preferencias
class MigracionBaseDatosTest {

    // Una base de datos en memoria con las dos tablas de la versión 2
    private fun baseDatosVersion2(): SQLiteConnection = BundledSQLiteDriver().open(":memory:").apply {
        execSQL("CREATE TABLE preferencia (clave TEXT NOT NULL PRIMARY KEY, valor TEXT NOT NULL)")
        execSQL(
            "CREATE TABLE favorito (anuncioId INTEGER NOT NULL PRIMARY KEY, titulo TEXT NOT NULL, plataforma TEXT NOT NULL, " +
                "precio REAL NOT NULL, conservacion TEXT NOT NULL, incluyeCaja INTEGER NOT NULL, incluyeManual INTEGER NOT NULL, " +
                "rutaFoto TEXT, fechaGuardado INTEGER NOT NULL, estado TEXT NOT NULL DEFAULT 'DISPONIBLE', precioAnterior REAL)",
        )
        execSQL("INSERT INTO preferencia VALUES ('tema', 'OSCURO')")
    }

    private fun SQLiteConnection.valor(clave: String): String? =
        prepare("SELECT valor FROM preferencia WHERE clave = ?").use { consulta ->
            consulta.bindText(1, clave)
            if (consulta.step()) consulta.getText(0) else null
        }

    private fun SQLiteConnection.existeTablaFavorito(): Boolean =
        prepare("SELECT count(*) FROM sqlite_master WHERE type = 'table' AND name = 'favorito'").use { it.step(); it.getLong(0) > 0 }

    @Test
    fun los_favoritos_quedan_apuntados_para_subirlos_y_su_tabla_desaparece() {
        val conexion = baseDatosVersion2()
        listOf(4, 12, 30).forEach { id ->
            conexion.execSQL("INSERT INTO favorito (anuncioId, titulo, plataforma, precio, conservacion, incluyeCaja, incluyeManual, fechaGuardado) VALUES ($id, 'Zelda', 'NES', 40.0, 'BUENO', 0, 1, 0)")
        }

        MIGRACION_2_A_3.migrate(conexion)

        assertEquals(setOf("4", "12", "30"), conexion.valor(CLAVE_FAVORITOS_POR_SUBIR)?.split(",")?.toSet())
        assertEquals("OSCURO", conexion.valor("tema"))
        assertFalse(conexion.existeTablaFavorito())
        conexion.close()
    }

    @Test
    fun sin_favoritos_no_se_apunta_nada() {
        val conexion = baseDatosVersion2()

        MIGRACION_2_A_3.migrate(conexion)

        assertNull(conexion.valor(CLAVE_FAVORITOS_POR_SUBIR))
        assertFalse(conexion.existeTablaFavorito())
        conexion.close()
    }
}
