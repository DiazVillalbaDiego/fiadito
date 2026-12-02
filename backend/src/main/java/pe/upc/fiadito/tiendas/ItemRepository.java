package pe.upc.fiadito.tiendas;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;

import java.util.List;
import java.util.Optional;

/**
 * Acceso al catálogo de productos y servicios.
 */
public interface ItemRepository extends JpaRepository<Item, Long> {
    List<Item> findByTiendaIdAndEstadoOrderByNombreAsc(Long idTienda, EstadoRegistro estado);

    List<Item> findByTiendaIdOrderByNombreAsc(Long idTienda);

    Optional<Item> findByIdAndTiendaId(Long id, Long idTienda);
}
