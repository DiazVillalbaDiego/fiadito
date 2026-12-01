package pe.upc.fiadito.ventas;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.upc.fiadito.shared.Estados.EstadoCuota;

import java.time.LocalDate;
import java.util.List;

/**
 * Acceso a las cuotas.
 */
public interface CuotaRepository extends JpaRepository<Cuota, Long> {
    List<Cuota> findByVentaClienteIdAndFechaVencAndEstado(Long idCliente, LocalDate fechaVenc, EstadoCuota estado);

    List<Cuota> findByEstadoCuentaIdOrderByFechaVencAsc(Long idEstadoCuenta);

    List<Cuota> findByVentaIdAndEstado(Long idVenta, EstadoCuota estado);
}
