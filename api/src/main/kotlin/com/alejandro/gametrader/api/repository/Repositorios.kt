package com.alejandro.gametrader.api.repository

import com.alejandro.gametrader.api.model.Amistad
import com.alejandro.gametrader.api.model.CaratulaPropuesta
import com.alejandro.gametrader.api.model.EstadoPropuesta
import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.Aviso
import com.alejandro.gametrader.api.model.Conversacion
import com.alejandro.gametrader.api.model.ComentarioResena
import com.alejandro.gametrader.api.model.Deseo
import com.alejandro.gametrader.api.model.Favorito
import com.alejandro.gametrader.api.model.MeGustaResena
import com.alejandro.gametrader.api.model.ElementoBiblioteca
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.EstadoAmistad
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Foto
import com.alejandro.gametrader.api.model.JuegoCatalogo
import com.alejandro.gametrader.api.model.Mensaje
import com.alejandro.gametrader.api.model.Modelo
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.PeticionDesbloqueo
import com.alejandro.gametrader.api.model.Plataforma
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.RegionJuego
import com.alejandro.gametrader.api.model.Reporte
import com.alejandro.gametrader.api.model.Resena
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.model.ValoracionBiblioteca
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.math.BigDecimal
import java.time.LocalDateTime

// Acceso a datos con Spring Data JPA: un repositorio por entidad, con las consultas que necesitan los servicios
interface UsuarioRepository : JpaRepository<Usuario, Long> {
    fun findByEmailIgnoreCase(email: String): Usuario?
    fun existsByEmailIgnoreCase(email: String): Boolean
    fun findByNombreUsuarioIgnoreCase(nombreUsuario: String): Usuario?
    fun existsByNombreUsuarioIgnoreCase(nombreUsuario: String): Boolean
}

interface PlataformaRepository : JpaRepository<Plataforma, Long> {
    fun findAllByOrderByNombreAsc(): List<Plataforma>
}

interface ModeloRepository : JpaRepository<Modelo, Long>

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

    // Anuncios disponibles de un producto que no son del usuario: los que podría comprar de su lista de deseos (el
    // servicio se queda con los que cumplen las condiciones del deseo)
    fun findByProductoIdAndEstadoAndVendedorIdNot(productoId: Long, estado: EstadoAnuncio, vendedorId: Long): List<Anuncio>

    // Catálogo con filtros opcionales: si un filtro llega a null, no se aplica
    @Query(
        """
        SELECT a FROM Anuncio a
          JOIN FETCH a.producto p
          JOIN FETCH p.plataforma pl
          JOIN FETCH a.vendedor v
          LEFT JOIN FETCH a.modelo m
        WHERE a.estado IN :estados
          AND (:plataformaId IS NULL OR pl.id = :plataformaId)
          AND (:modeloId IS NULL OR m.id = :modeloId)
          AND (:tipo IS NULL OR p.tipo = :tipo)
          AND (:conservacion IS NULL OR a.conservacion = :conservacion)
          AND (:precioMin IS NULL OR a.precio >= :precioMin)
          AND (:precioMax IS NULL OR a.precio <= :precioMax)
          AND (:texto IS NULL OR LOWER(p.titulo) LIKE LOWER(CONCAT('%', :texto, '%')))
          AND (:vendedorId IS NULL OR v.id = :vendedorId)
          AND (:region IS NULL OR a.region = :region)
          AND (:completitud IS NULL
               OR (:completitud = 'PRECINTADO' AND a.conservacion = com.alejandro.gametrader.api.model.EstadoConservacion.SIN_ABRIR)
               OR (:completitud <> 'PRECINTADO' AND a.conservacion <> com.alejandro.gametrader.api.model.EstadoConservacion.SIN_ABRIR
                   AND ((:completitud = 'COMPLETO' AND a.incluyeCaja = TRUE AND a.incluyeManual = TRUE)
                     OR (:completitud = 'CON_CAJA' AND a.incluyeCaja = TRUE AND a.incluyeManual = FALSE)
                     OR (:completitud = 'SUELTO' AND a.incluyeCaja = FALSE))))
        ORDER BY a.fechaPublicacion DESC
        """
    )
    fun buscar(
        @Param("estados") estados: Collection<EstadoAnuncio>,
        @Param("vendedorId") vendedorId: Long?,
        @Param("plataformaId") plataformaId: Long?,
        @Param("modeloId") modeloId: Long?,
        @Param("tipo") tipo: TipoProducto?,
        @Param("conservacion") conservacion: EstadoConservacion?,
        @Param("precioMin") precioMin: BigDecimal?,
        @Param("precioMax") precioMax: BigDecimal?,
        @Param("texto") texto: String?,
        @Param("region") region: RegionJuego? = null,
        // El nombre de un valor de Completitud; las reglas son las mismas que las de la función completitud()
        @Param("completitud") completitud: String? = null,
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

    // Ofertas abiertas (pendientes o con contraoferta): un comprador solo puede tener una por anuncio u objeto
    fun existsByAnuncioIdAndCompradorIdAndEstadoIn(anuncioId: Long, compradorId: Long, estados: Collection<EstadoOferta>): Boolean

    fun existsByElementoBibliotecaIdAndCompradorIdAndEstadoIn(elementoId: Long, compradorId: Long, estados: Collection<EstadoOferta>): Boolean

    fun findByAnuncioIdAndEstadoIn(anuncioId: Long, estados: Collection<EstadoOferta>): List<Oferta>

    // Para las notificaciones: ofertas que esperan mi respuesta como vendedor, y contraofertas que me han hecho
    @Query(
        """
        SELECT COUNT(o) FROM Oferta o
          LEFT JOIN o.anuncio a
          LEFT JOIN o.elementoBiblioteca e
        WHERE o.estado = com.alejandro.gametrader.api.model.EstadoOferta.PENDIENTE
          AND (a.vendedor.id = :vendedorId OR e.usuario.id = :vendedorId)
        """
    )
    fun contarPorResponder(@Param("vendedorId") vendedorId: Long): Long

    fun countByCompradorIdAndEstado(compradorId: Long, estado: EstadoOferta): Long
}

interface ElementoBibliotecaRepository : JpaRepository<ElementoBiblioteca, Long> {

    @Query(
        """
        SELECT e FROM ElementoBiblioteca e
          JOIN FETCH e.producto p
          JOIN FETCH p.plataforma
          JOIN FETCH e.usuario
        WHERE e.usuario.id = :usuarioId
        ORDER BY e.destacado DESC, e.fechaAlta DESC
        """
    )
    fun findDelUsuario(@Param("usuarioId") usuarioId: Long): List<ElementoBiblioteca>

    fun countByUsuarioId(usuarioId: Long): Long

    fun countByUsuarioIdAndDestacadoTrue(usuarioId: Long): Long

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

interface AmistadRepository : JpaRepository<Amistad, Long> {

    // La amistad o solicitud entre dos usuarios, la haya enviado quien la haya enviado
    @Query(
        """
        SELECT a FROM Amistad a
        WHERE (a.solicitante.id = :usuario1 AND a.destinatario.id = :usuario2)
           OR (a.solicitante.id = :usuario2 AND a.destinatario.id = :usuario1)
        """
    )
    fun entre(@Param("usuario1") usuario1: Long, @Param("usuario2") usuario2: Long): Amistad?

    // Mis amigos: amistades aceptadas en las que estoy, como solicitante o como destinatario
    @Query(
        """
        SELECT a FROM Amistad a
          JOIN FETCH a.solicitante
          JOIN FETCH a.destinatario
        WHERE a.estado = com.alejandro.gametrader.api.model.EstadoAmistad.ACEPTADA
          AND (a.solicitante.id = :usuarioId OR a.destinatario.id = :usuarioId)
        """
    )
    fun aceptadasDe(@Param("usuarioId") usuarioId: Long): List<Amistad>

    // Solicitudes que me han enviado y aún no he respondido, la más reciente primero
    @Query(
        """
        SELECT a FROM Amistad a
          JOIN FETCH a.solicitante
        WHERE a.estado = com.alejandro.gametrader.api.model.EstadoAmistad.PENDIENTE
          AND a.destinatario.id = :usuarioId
        ORDER BY a.fecha DESC
        """
    )
    fun pendientesRecibidas(@Param("usuarioId") usuarioId: Long): List<Amistad>

    fun countByDestinatarioIdAndEstado(destinatarioId: Long, estado: EstadoAmistad): Long
}

interface ConversacionRepository : JpaRepository<Conversacion, Long> {
    fun findByUsuario1IdAndUsuario2Id(usuario1Id: Long, usuario2Id: Long): Conversacion?

    // Mis conversaciones, la del último mensaje más reciente primero
    @Query(
        """
        SELECT c FROM Conversacion c
          JOIN FETCH c.usuario1
          JOIN FETCH c.usuario2
        WHERE c.usuario1.id = :usuarioId OR c.usuario2.id = :usuarioId
        ORDER BY c.fechaUltimoMensaje DESC
        """
    )
    fun delUsuario(@Param("usuarioId") usuarioId: Long): List<Conversacion>
}

interface MensajeRepository : JpaRepository<Mensaje, Long> {
    // Mensajes de una conversación posteriores a uno dado (0 = todos), en orden. La app los pide cada
    // pocos segundos con el id del último que tiene, y así solo recibe los nuevos
    fun findByConversacionIdAndIdGreaterThanOrderByIdAsc(conversacionId: Long, desdeId: Long): List<Mensaje>

    fun findFirstByConversacionIdOrderByIdDesc(conversacionId: Long): Mensaje?

    fun countByConversacionIdAndAutorIdNotAndLeidoFalse(conversacionId: Long, autorId: Long): Long

    // Mensajes sin leer que me han enviado, en todas mis conversaciones
    @Query(
        """
        SELECT COUNT(m) FROM Mensaje m
        WHERE (m.conversacion.usuario1.id = :usuarioId OR m.conversacion.usuario2.id = :usuarioId)
          AND m.autor.id <> :usuarioId AND m.leido = false
        """
    )
    fun contarNoLeidos(@Param("usuarioId") usuarioId: Long): Long

    // Marca como leídos los mensajes que el otro usuario me ha enviado en esa conversación
    @Modifying
    @Query("UPDATE Mensaje m SET m.leido = true WHERE m.conversacion.id = :conversacionId AND m.autor.id <> :lectorId AND m.leido = false")
    fun marcarLeidos(@Param("conversacionId") conversacionId: Long, @Param("lectorId") lectorId: Long): Int
}

interface ResenaRepository : JpaRepository<Resena, Long> {

    // Reseñas de un usuario, la más reciente primero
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

    // Feed: las últimas reseñas de todos los usuarios. La página limita cuántas se devuelven
    @Query(
        """
        SELECT r FROM Resena r
          JOIN FETCH r.producto p
          JOIN FETCH p.plataforma
          JOIN FETCH r.usuario
        ORDER BY r.fecha DESC
        """
    )
    fun recientes(pagina: Pageable): List<Resena>

    // Feed de amigos: las últimas reseñas de los usuarios indicados
    @Query(
        """
        SELECT r FROM Resena r
          JOIN FETCH r.producto p
          JOIN FETCH p.plataforma
          JOIN FETCH r.usuario
        WHERE r.usuario.id IN :usuarioIds
        ORDER BY r.fecha DESC
        """
    )
    fun recientesDe(@Param("usuarioIds") usuarioIds: Collection<Long>, pagina: Pageable): List<Resena>

    fun findByUsuarioIdAndProductoId(usuarioId: Long, productoId: Long): Resena?

    fun countByUsuarioId(usuarioId: Long): Long
}

// Cuántos "me gusta" o comentarios tiene cada reseña. Se cuentan todas las reseñas de una lista en una sola
// consulta, en vez de una consulta por reseña
interface RecuentoResena {
    val resenaId: Long
    val cantidad: Long
}

interface MeGustaResenaRepository : JpaRepository<MeGustaResena, Long> {

    fun findByUsuarioIdAndResenaId(usuarioId: Long, resenaId: Long): MeGustaResena?

    fun countByResenaId(resenaId: Long): Long

    @Query(
        """
        SELECT m.resena.id AS resenaId, COUNT(m) AS cantidad FROM MeGustaResena m
        WHERE m.resena.id IN :resenaIds
        GROUP BY m.resena.id
        """
    )
    fun contarPorResena(@Param("resenaIds") resenaIds: Collection<Long>): List<RecuentoResena>

    // De esas reseñas, a cuáles les ha dado "me gusta" el usuario
    @Query("SELECT m.resena.id FROM MeGustaResena m WHERE m.usuario.id = :usuarioId AND m.resena.id IN :resenaIds")
    fun resenasConMeGusta(@Param("usuarioId") usuarioId: Long, @Param("resenaIds") resenaIds: Collection<Long>): List<Long>
}

interface ComentarioResenaRepository : JpaRepository<ComentarioResena, Long> {

    // Comentarios de una reseña, del más antiguo al más nuevo, con su autor
    @Query(
        """
        SELECT c FROM ComentarioResena c
          JOIN FETCH c.usuario
        WHERE c.resena.id = :resenaId
        ORDER BY c.fecha, c.id
        """
    )
    fun findDeResena(@Param("resenaId") resenaId: Long): List<ComentarioResena>

    @Query(
        """
        SELECT c.resena.id AS resenaId, COUNT(c) AS cantidad FROM ComentarioResena c
        WHERE c.resena.id IN :resenaIds
        GROUP BY c.resena.id
        """
    )
    fun contarPorResena(@Param("resenaIds") resenaIds: Collection<Long>): List<RecuentoResena>
}

interface DeseoRepository : JpaRepository<Deseo, Long> {

    // Quién desea un producto, para avisarle cuando alguien lo pone a la venta
    @Query("SELECT d FROM Deseo d JOIN FETCH d.usuario WHERE d.producto.id = :productoId")
    fun findDeQuienDesea(@Param("productoId") productoId: Long): List<Deseo>

    // Lista de deseos de un usuario, el más reciente primero
    @Query(
        """
        SELECT d FROM Deseo d
          JOIN FETCH d.producto p
          JOIN FETCH p.plataforma
        WHERE d.usuario.id = :usuarioId
        ORDER BY d.fecha DESC
        """
    )
    fun findDelUsuario(@Param("usuarioId") usuarioId: Long): List<Deseo>

    fun existsByUsuarioIdAndProductoId(usuarioId: Long, productoId: Long): Boolean

    fun countByUsuarioId(usuarioId: Long): Long
}

interface AvisoRepository : JpaRepository<Aviso, Long> {
    // Los avisos de un usuario, el más reciente primero (como mucho los últimos 50)
    fun findTop50ByUsuarioIdOrderByFechaDescIdDesc(usuarioId: Long): List<Aviso>

    fun countByUsuarioIdAndLeidoFalse(usuarioId: Long): Long

    @Modifying
    @Query("UPDATE Aviso a SET a.leido = true WHERE a.usuario.id = :usuarioId AND a.leido = false")
    fun marcarLeidos(@Param("usuarioId") usuarioId: Long): Int
}

interface ReporteRepository : JpaRepository<Reporte, Long> {
    // Mis reportes, el más reciente primero
    fun findByAutorIdOrderByFechaDescIdDesc(autorId: Long): List<Reporte>

    // Cuántos ha enviado un usuario desde una hora (para el límite diario)
    fun countByAutorIdAndFechaAfter(autorId: Long, desde: LocalDateTime): Long
}

interface PeticionDesbloqueoRepository : JpaRepository<PeticionDesbloqueo, Long> {
    // La última petición de un usuario, para saber si tiene una pendiente o cómo acabó
    fun findFirstByUsuarioIdOrderByFechaDescIdDesc(usuarioId: Long): PeticionDesbloqueo?
}

interface FavoritoRepository : JpaRepository<Favorito, Long> {

    fun findByUsuarioIdAndAnuncioId(usuarioId: Long, anuncioId: Long): Favorito?

    // Favoritos de un usuario, el último guardado primero, con su anuncio cargado entero (producto, plataforma,
    // vendedor y modelo) para convertirlos en respuesta sin más consultas
    @Query(
        """
        SELECT f FROM Favorito f
          JOIN FETCH f.anuncio a
          JOIN FETCH a.producto p
          JOIN FETCH p.plataforma
          JOIN FETCH a.vendedor
          LEFT JOIN FETCH a.modelo
        WHERE f.usuario.id = :usuarioId
        ORDER BY f.fecha DESC, f.id DESC
        """
    )
    fun findDelUsuario(@Param("usuarioId") usuarioId: Long): List<Favorito>

    // Quién tiene un anuncio en favoritos, para avisarle si cambia de precio
    @Query("SELECT f FROM Favorito f JOIN FETCH f.usuario WHERE f.anuncio.id = :anuncioId")
    fun findDeQuienGuardo(@Param("anuncioId") anuncioId: Long): List<Favorito>
}

interface JuegoCatalogoRepository : JpaRepository<JuegoCatalogo, Long> {

    // Buscador del catálogo: el texto puede estar en el título o en el código de serie (SLES-00972). Primero los títulos
    // con una palabra que empieza por el texto ("zelda": Zelda II, The Legend of Zelda...) y después los que solo lo
    // contienen; dentro de cada grupo, por título y con las ediciones españolas y PAL delante (el ENUM de MySQL se
    // ordena en el orden en que se declaran sus valores: PAL_ESP, PAL, NTSC_U, NTSC_J, OTRA)
    @Query(
        """
        SELECT j FROM JuegoCatalogo j JOIN FETCH j.plataforma p
        WHERE (:plataformaId IS NULL OR p.id = :plataformaId)
          AND (LOWER(j.titulo) LIKE :contiene OR LOWER(j.codigoSerie) LIKE :contiene)
        ORDER BY CASE
            WHEN LOWER(j.titulo) LIKE :empieza OR LOWER(j.titulo) LIKE :palabra THEN 0
            ELSE 1 END,
          j.titulo, j.region
        """
    )
    fun buscar(
        @Param("plataformaId") plataformaId: Long?,
        @Param("contiene") contiene: String,
        @Param("empieza") empieza: String,
        @Param("palabra") palabra: String,
        pagina: Pageable,
    ): List<JuegoCatalogo>

    // La carátula en JPG, leída directamente de su tabla (no hace falta una entidad solo para una columna)
    @Query(value = "SELECT imagen FROM caratula_juego WHERE juego_id = :id", nativeQuery = true)
    fun caratula(@Param("id") id: Long): ByteArray?
}

interface CaratulaPropuestaRepository : JpaRepository<CaratulaPropuesta, Long> {

    // Si el usuario ya tiene una portada pendiente para ese juego (no hace falta mandar otra)
    fun existsByUsuarioIdAndJuegoIdAndEstado(usuarioId: Long, juegoId: Long, estado: EstadoPropuesta): Boolean

    // Portadas que ha mandado desde una fecha, para el límite diario
    fun countByUsuarioIdAndFechaAfter(usuarioId: Long, desde: LocalDateTime): Long
}
