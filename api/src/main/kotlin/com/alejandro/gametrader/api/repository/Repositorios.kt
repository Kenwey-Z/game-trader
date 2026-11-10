package com.alejandro.gametrader.api.repository

import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Foto
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.Plataforma
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.model.Usuario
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
        ORDER BY a.fechaPublicacion DESC
        """
    )
    fun buscar(
        @Param("estados") estados: Collection<EstadoAnuncio>,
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

    @Query(
        """
        SELECT o FROM Oferta o
          JOIN FETCH o.anuncio a
          JOIN FETCH a.producto
          JOIN FETCH a.vendedor
          JOIN FETCH o.comprador
        WHERE o.comprador.id = :compradorId
        ORDER BY o.fecha DESC
        """
    )
    fun findEnviadas(@Param("compradorId") compradorId: Long): List<Oferta>

    @Query(
        """
        SELECT o FROM Oferta o
          JOIN FETCH o.anuncio a
          JOIN FETCH a.producto
          JOIN FETCH a.vendedor
          JOIN FETCH o.comprador
        WHERE a.vendedor.id = :vendedorId
        ORDER BY o.fecha DESC
        """
    )
    fun findRecibidas(@Param("vendedorId") vendedorId: Long): List<Oferta>

    fun existsByAnuncioIdAndCompradorIdAndEstado(anuncioId: Long, compradorId: Long, estado: EstadoOferta): Boolean

    fun findByAnuncioIdAndEstado(anuncioId: Long, estado: EstadoOferta): List<Oferta>
}
