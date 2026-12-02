package pe.upc.fiadito.plataforma;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla de rubros.
 */
public interface RubroRepository extends JpaRepository<Rubro, Long> {
    boolean existsByNombreIgnoreCase(String nombre);
}
