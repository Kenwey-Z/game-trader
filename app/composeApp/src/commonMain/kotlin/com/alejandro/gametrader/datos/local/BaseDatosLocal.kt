package com.alejandro.gametrader.datos.local

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.ConstructedBy
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

// Una preferencia guardada como pareja clave-valor: URL del servidor, tema, idioma, token de sesión...
@Entity(tableName = "preferencia")
data class Preferencia(
    @PrimaryKey val clave: String,
    val valor: String,
)

// Un anuncio guardado en favoritos. Se guardan sus datos básicos para mostrar la lista sin conexión, y se
// actualizan con la API: si el precio cambia, en precioAnterior queda el de antes para enseñar cuánto ha bajado
// o subido. estado es el del anuncio (DISPONIBLE, RESERVADO...), como texto igual que conservacion
@Entity(tableName = "favorito")
data class Favorito(
    @PrimaryKey val anuncioId: Long,
    val titulo: String,
    val plataforma: String,
    val precio: Double,
    val conservacion: String,
    val incluyeCaja: Boolean,
    val incluyeManual: Boolean,
    val rutaFoto: String?,
    val fechaGuardado: Long,
    @ColumnInfo(defaultValue = "DISPONIBLE")
    val estado: String = "DISPONIBLE",
    val precioAnterior: Double? = null,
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

@Dao
interface FavoritoDao {
    @Query("SELECT * FROM favorito ORDER BY fechaGuardado DESC")
    fun observarTodos(): Flow<List<Favorito>>

    @Upsert
    suspend fun guardar(favorito: Favorito)

    @Query("DELETE FROM favorito WHERE anuncioId = :anuncioId")
    suspend fun borrar(anuncioId: Long)

    @Query("DELETE FROM favorito")
    suspend fun borrarTodos()
}

// Base de datos SQLite de la app, gestionada con Room. Es la misma en Android y en iOS
// Versión 2: el favorito guarda también el estado y el precio anterior. Room pasa de la 1 a la 2 solo (AutoMigration),
// añadiendo las dos columnas sin borrar los favoritos que ya hubiera
@Database(
    entities = [Preferencia::class, Favorito::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ConstructedBy(ConstructorBaseDatosLocal::class)
abstract class BaseDatosLocal : RoomDatabase() {
    abstract fun preferenciaDao(): PreferenciaDao
    abstract fun favoritoDao(): FavoritoDao
}

// Room genera el código de este objeto para cada plataforma
@Suppress("KotlinNoActualForExpect")
expect object ConstructorBaseDatosLocal : RoomDatabaseConstructor<BaseDatosLocal> {
    override fun initialize(): BaseDatosLocal
}
