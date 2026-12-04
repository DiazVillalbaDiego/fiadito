package pe.upc.fiadito.ventas;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.upc.fiadito.shared.Estados.EstadoVenta;
import pe.upc.fiadito.shared.Estados.Modalidad;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Acceso a las ventas.
 */
public interface VentaRepository extends JpaRepository<Venta, Long> {
    List<Venta> findByClienteIdOrderByFechaHoraDesc(Long idCliente);

    List<Venta> findByClienteIdAndModalidadAndFechaCorteAndEstadoOrderByFechaHoraAsc(
            Long idCliente, Modalidad modalidad, LocalDate fechaCorte, EstadoVenta estado);

    List<Venta> findByEstadoCuentaIdOrderByFechaHoraAsc(Long idEstadoCuenta);

    List<Venta> findByClienteIdAndModalidadOrderByFechaHoraDesc(Long idCliente, Modalidad modalidad);

    List<Venta> findByClienteTiendaIdOrderByFechaHoraDesc(Long idTienda);

    @Query("select coalesce(sum(coalesce(v.saldoCapital, v.montoTotal)), 0) from Venta v where v.cliente.id = :idCliente and v.estado <> :pagada")
    BigDecimal deudaDelCliente(Long idCliente, EstadoVenta pagada);

    @Query("select coalesce(sum(coalesce(v.saldoCapital, v.montoTotal)), 0) from Venta v where v.cliente.tienda.id = :idTienda and v.estado <> :pagada")
    BigDecimal deudaDeLaTienda(Long idTienda, EstadoVenta pagada);

    @Query("select v from Venta v where v.cliente.tienda.id = :idTienda and v.fechaHora >= :desde and v.fechaHora < :hasta")
    List<Venta> ventasDeLaTiendaEntre(Long idTienda, LocalDateTime desde, LocalDateTime hasta);
}
