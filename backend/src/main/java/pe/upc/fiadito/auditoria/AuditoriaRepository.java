package pe.upc.fiadito.auditoria;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla de auditoría.
 */
public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {
    Page<Auditoria> findAllByOrderByFechaHoraDesc(Pageable pageable);

    Page<Auditoria> findByOperacionOrderByFechaHoraDesc(String operacion, Pageable pageable);
}
