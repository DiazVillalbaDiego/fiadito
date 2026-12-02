package pe.upc.fiadito.tiendas;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a las unidades de medida.
 */
public interface UnidadMedidaRepository extends JpaRepository<UnidadMedida, Long> {
    List<UnidadMedida> findAllByOrderByNombreAsc();

    Optional<UnidadMedida> findByNombreIgnoreCase(String nombre);
}
