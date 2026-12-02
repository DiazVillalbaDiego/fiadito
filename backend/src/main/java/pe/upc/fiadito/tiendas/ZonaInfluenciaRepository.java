package pe.upc.fiadito.tiendas;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso a las zonas de influencia.
 */
public interface ZonaInfluenciaRepository extends JpaRepository<ZonaInfluencia, Long> {
    List<ZonaInfluencia> findByTiendaIdOrderByDistritoAsc(Long idTienda);

    boolean existsByTiendaIdAndDistritoIgnoreCase(Long idTienda, String distrito);
}
