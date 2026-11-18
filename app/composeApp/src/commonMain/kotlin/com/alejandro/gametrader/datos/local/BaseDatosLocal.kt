package com.alejandro.gametrader.datos.local

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.Flow

// Una preferencia guardada como pareja clave-valor: URL del servidor, tema, idioma, token de sesión...
@Entity(tableName = "preferencia")
data class Preferencia(
    @PrimaryKey val clave: String,
    val valor: String,
)

@Dao
interface PreferenciaDao {
    @Query("SELECT * FROM preferencia")
    fun observarTodas(): Flow<List<Preferencia>>

    @Upsert
    suspend fun guardar(preferencia: Preferencia)

    @Query("DELETE FROM preferencia WHERE clave IN (:claves)")
    suspend fun borrar(claves: List<String>)
}

// Preferencia en la que la migración a la versión 3 deja los ids de los favoritos que había en el dispositivo
// ("4,12,30"), para subirlos a la cuenta en cuanto haya sesión
const val CLAVE_FAVORITOS_POR_SUBIR = "favoritos_por_subir"

// Base de datos SQLite de la app, gestionada con Room. Es la misma en Android, iOS y el ordenador, y solo guarda las
// preferencias de cada dispositivo (tema, idioma, filtros, sesión...). Los datos de la cuenta, favoritos incluidos,
// están en el servidor, para verlos igual en todos los dispositivos.
// Versión 2: el favorito guardaba también el estado y el precio anterior (AutoMigration desde la 1).
// Versión 3: los favoritos pasan al servidor y su tabla se borra (MIGRACION_2_A_3)
@Database(
    entities = [Preferencia::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ConstructedBy(ConstructorBaseDatosLocal::class)
abstract class BaseDatosLocal : RoomDatabase() {
    abstract fun preferenciaDao(): PreferenciaDao
}

// De la versión 2 a la 3: apunta los ids de los favoritos del dispositivo en una preferencia y borra su tabla. Sin
// favoritos no se apunta nada (group_concat de ninguna fila es NULL, y la preferencia no admite valores vacíos)
val MIGRACION_2_A_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "INSERT OR REPLACE INTO preferencia (clave, valor) " +
                "SELECT '$CLAVE_FAVORITOS_POR_SUBIR', group_concat(anuncioId) FROM favorito HAVING count(*) > 0",
        )
        connection.execSQL("DROP TABLE favorito")
    }
}

// Room genera el código de este objeto para cada plataforma
@Suppress("KotlinNoActualForExpect")
expect object ConstructorBaseDatosLocal : RoomDatabaseConstructor<BaseDatosLocal> {
    override fun initialize(): BaseDatosLocal
}
