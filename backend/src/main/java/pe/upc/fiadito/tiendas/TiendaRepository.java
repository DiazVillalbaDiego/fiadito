package pe.upc.fiadito.tiendas;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla de tiendas.
 */
public interface TiendaRepository extends JpaRepository<Tienda, Long> {
    Optional<Tienda> findFirstByAdminUsuarioId(Long idUsuario);

    boolean existsByRuc(String ruc);

    long countByEstado(EstadoRegistro estado);

    long countByRubroIdAndEstado(Long idRubro, EstadoRegistro estado);

    List<Tienda> findByEstado(EstadoRegistro estado);

    List<Tienda> findAllByOrderByNombreAsc();
}
