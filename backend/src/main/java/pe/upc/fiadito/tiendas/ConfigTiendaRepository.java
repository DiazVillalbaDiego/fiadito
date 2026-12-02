package pe.upc.fiadito.tiendas;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Acceso a la configuración de cada tienda.
 */
public interface ConfigTiendaRepository extends JpaRepository<ConfigTienda, Long> {
    Optional<ConfigTienda> findByTiendaId(Long idTienda);
}
