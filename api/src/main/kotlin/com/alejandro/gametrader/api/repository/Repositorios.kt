package com.alejandro.gametrader.api.repository

import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.ElementoBiblioteca
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Foto
import com.alejandro.gametrader.api.model.JuegoFavorito
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.Resena
import com.alejandro.gametrader.api.model.Plataforma
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.model.ValoracionBiblioteca
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.math.BigDecimal

// Acceso a datos con Spring Data JPA: un repositorio por entidad, con las consultas que necesitan los servicios
interface UsuarioRepository : JpaRepository<Usuario, Long> {
    fun findByEmailIgnoreCase(email: String): Usuario?
    fun existsByEmailIgnoreCase(email: String): Boolean
}

interface PlataformaRepository : JpaRepository<Plataforma, Long> {
    fun findAllByOrderByNombreAsc(): List<Plataforma>
}

interface ProductoRepository : JpaRepository<Producto, Long> {
    fun findFirstByTituloIgnoreCaseAndPlataformaId(titulo: String, plataformaId: Long): Producto?

    @Query(
        """
        SELECT p FROM Producto p JOIN FETCH p.plataforma pl
        WHERE (:plataformaId IS NULL OR pl.id = :plataformaId)
          AND (:texto IS NULL OR LOWER(p.titulo) LIKE LOWER(CONCAT('%', :texto, '%')))
        ORDER BY p.titulo
        """
    )
    fun buscar(
        @Param("plataformaId") plataformaId: Long?,
        @Param("texto") texto: String?,
    ): List<Producto>
}

interface AnuncioRepository : JpaRepository<Anuncio, Long> {

    // Catálogo con filtros opcionales: si un filtro llega a null, no se aplica
    @Query(
        """
        SELECT a FROM Anuncio a
          JOIN FETCH a.producto p
          JOIN FETCH p.plataforma pl
          JOIN FETCH a.vendedor v
        WHERE a.estado IN :estados
          AND (:plataformaId IS NULL OR pl.id = :plataformaId)
          AND (:tipo IS NULL OR p.tipo = :tipo)
          AND (:conservacion IS NULL OR a.conservacion = :conservacion)
          AND (:precioMin IS NULL OR a.precio >= :precioMin)
          AND (:precioMax IS NULL OR a.precio <= :precioMax)
          AND (:texto IS NULL OR LOWER(p.titulo) LIKE LOWER(CONCAT('%', :texto, '%')))
          AND (:vendedorId IS NULL OR v.id = :vendedorId)
        ORDER BY a.fechaPublicacion DESC
        """
    )
    fun buscar(
        @Param("estados") estados: Collection<EstadoAnuncio>,
        @Param("vendedorId") vendedorId: Long?,
        @Param("plataformaId") plataformaId: Long?,
        @Param("tipo") tipo: TipoProducto?,
        @Param("conservacion") conservacion: EstadoConservacion?,
        @Param("precioMin") precioMin: BigDecimal?,
        @Param("precioMax") precioMax: BigDecimal?,
        @Param("texto") texto: String?,
    ): List<Anuncio>

    @Query(
        """
        SELECT a FROM Anuncio a
          JOIN FETCH a.producto p
          JOIN FETCH p.plataforma
          JOIN FETCH a.vendedor
        WHERE a.vendedor.id = :vendedorId
        ORDER BY a.fechaPublicacion DESC
        """
    )
    fun findDelVendedor(@Param("vendedorId") vendedorId: Long): List<Anuncio>
}

interface FotoRepository : JpaRepository<Foto, Long>

interface OfertaRepository : JpaRepository<Oferta, Long> {

    // Una oferta puede ser sobre un anuncio o sobre un objeto de biblioteca: se cargan los dos lados con LEFT JOIN
    @Query(
        """
        SELECT o FROM Oferta o
          LEFT JOIN FETCH o.anuncio a
          LEFT JOIN FETCH a.producto
          LEFT JOIN FETCH a.vendedor
          LEFT JOIN FETCH o.elementoBiblioteca e
          LEFT JOIN FETCH e.producto
          LEFT JOIN FETCH e.usuario
          JOIN FETCH o.comprador
        WHERE o.comprador.id = :compradorId
        ORDER BY o.fecha DESC
        """
    )
    fun findEnviadas(@Param("compradorId") compradorId: Long): List<Oferta>

    // Recibidas: las de mis anuncios y las de los objetos de mi biblioteca
    @Query(
        """
        SELECT o FROM Oferta o
          LEFT JOIN FETCH o.anuncio a
          LEFT JOIN FETCH a.producto
          LEFT JOIN FETCH a.vendedor
          LEFT JOIN FETCH o.elementoBiblioteca e
          LEFT JOIN FETCH e.producto
          LEFT JOIN FETCH e.usuario
          JOIN FETCH o.comprador
        WHERE a.vendedor.id = :vendedorId OR e.usuario.id = :vendedorId
        ORDER BY o.fecha DESC
        """
    )
    fun findRecibidas(@Param("vendedorId") vendedorId: Long): List<Oferta>

    fun existsByAnuncioIdAndCompradorIdAndEstado(anuncioId: Long, compradorId: Long, estado: EstadoOferta): Boolean

    fun existsByElementoBibliotecaIdAndCompradorIdAndEstado(elementoId: Long, compradorId: Long, estado: EstadoOferta): Boolean

    fun findByAnuncioIdAndEstado(anuncioId: Long, estado: EstadoOferta): List<Oferta>
}

interface ElementoBibliotecaRepository : JpaRepository<ElementoBiblioteca, Long> {

    @Query(
        """
        SELECT e FROM ElementoBiblioteca e
          JOIN FETCH e.producto p
          JOIN FETCH p.plataforma
          JOIN FETCH e.usuario
        WHERE e.usuario.id = :usuarioId
        ORDER BY e.fechaAlta DESC
        """
    )
    fun findDelUsuario(@Param("usuarioId") usuarioId: Long): List<ElementoBiblioteca>

    fun countByUsuarioId(usuarioId: Long): Long

    // Usuarios (no bloqueados) con algún objeto en su biblioteca que coincida con el texto y la plataforma
    @Query(
        """
        SELECT DISTINCT u FROM ElementoBiblioteca e
          JOIN e.usuario u
          JOIN e.producto p
        WHERE u.bloqueado = false
          AND (:plataformaId IS NULL OR p.plataforma.id = :plataformaId)
          AND (:texto IS NULL OR LOWER(p.titulo) LIKE LOWER(CONCAT('%', :texto, '%')))
        """
    )
    fun buscarPropietarios(
        @Param("texto") texto: String?,
        @Param("plataformaId") plataformaId: Long?,
    ): List<Usuario>
}

interface ValoracionBibliotecaRepository : JpaRepository<ValoracionBiblioteca, Long> {

    @Query(
        """
        SELECT v FROM ValoracionBiblioteca v
          JOIN FETCH v.autor
        WHERE v.propietario.id = :propietarioId
        ORDER BY v.fecha DESC
        """
    )
    fun findDelPropietario(@Param("propietarioId") propietarioId: Long): List<ValoracionBiblioteca>

    fun findByPropietarioIdAndAutorId(propietarioId: Long, autorId: Long): ValoracionBiblioteca?

    // La valoración media no se guarda en ninguna columna: se calcula con esta consulta (null si no hay ninguna)
    @Query("SELECT AVG(v.puntuacion) FROM ValoracionBiblioteca v WHERE v.propietario.id = :propietarioId")
    fun mediaDe(@Param("propietarioId") propietarioId: Long): Double?

    fun countByPropietarioId(propietarioId: Long): Long
}

interface JuegoFavoritoRepository : JpaRepository<JuegoFavorito, Long> {

    @Query(
        """
        SELECT f FROM JuegoFavorito f
          JOIN FETCH f.producto p
          JOIN FETCH p.plataforma
        WHERE f.usuario.id = :usuarioId
        ORDER BY f.posicion
        """
    )
    fun findDelUsuario(@Param("usuarioId") usuarioId: Long): List<JuegoFavorito>

    fun deleteByUsuarioId(usuarioId: Long)
}

interface ResenaRepository : JpaRepository<Resena, Long> {

    @Query(
        """
        SELECT r FROM Resena r
          JOIN FETCH r.producto p
          JOIN FETCH p.plataforma
          JOIN FETCH r.usuario
        WHERE r.usuario.id = :usuarioId
        ORDER BY r.fecha DESC
        """
    )
    fun findDelUsuario(@Param("usuarioId") usuarioId: Long): List<Resena>

    fun findByUsuarioIdAndProductoId(usuarioId: Long, productoId: Long): Resena?
}
