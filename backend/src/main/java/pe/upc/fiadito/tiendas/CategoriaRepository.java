package pe.upc.fiadito.tiendas;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso a las categorías.
 */
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    List<Categoria> findByTiendaIdOrderByNombreAsc(Long idTienda);
}
