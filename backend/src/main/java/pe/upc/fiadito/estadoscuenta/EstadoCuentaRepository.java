package pe.upc.fiadito.estadoscuenta;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.upc.fiadito.shared.Estados;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a los estados de cuenta.
 */
public interface EstadoCuentaRepository extends JpaRepository<EstadoCuenta, Long> {
    List<EstadoCuenta> findByClienteTiendaIdOrderByFechaPagoDescIdDesc(Long idTienda);

    List<EstadoCuenta> findByClienteTiendaIdAndEstadoOrderByFechaPagoAsc(Long idTienda, Estados.EstadoCuenta estado);

    List<EstadoCuenta> findByClienteIdOrderByFechaCorteDesc(Long idCliente);

    Optional<EstadoCuenta> findByIdAndClienteTiendaId(Long id, Long idTienda);

    boolean existsByClienteIdAndFechaCorte(Long idCliente, java.time.LocalDate fechaCorte);

    Optional<EstadoCuenta> findFirstByClienteIdAndEstadoOrderByFechaPagoAsc(Long idCliente, Estados.EstadoCuenta estado);
}
