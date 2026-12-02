package pe.upc.fiadito.plataforma;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a los periodos de tasa máxima.
 */
public interface ParametroGlobalRepository extends JpaRepository<ParametroGlobal, Long> {
    Optional<ParametroGlobal> findFirstByVigenciaDesdeLessThanEqualAndVigenciaHastaGreaterThanEqualOrderByVigenciaDesdeDesc(
            LocalDate fecha1, LocalDate fecha2);

    Optional<ParametroGlobal> findFirstByOrderByVigenciaDesdeDesc();

    List<ParametroGlobal> findAllByOrderByVigenciaDesdeDesc();
}
