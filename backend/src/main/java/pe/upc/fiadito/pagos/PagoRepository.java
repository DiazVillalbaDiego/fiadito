package pe.upc.fiadito.pagos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a los pagos.
 */
public interface PagoRepository extends JpaRepository<Pago, Long> {
    List<Pago> findByEstadoCuentaClienteTiendaIdOrderByFechaRealDescIdDesc(Long idTienda);

    List<Pago> findByEstadoCuentaClienteIdOrderByFechaRealDesc(Long idCliente);

    Optional<Pago> findByEstadoCuentaId(Long idEstado);

    @Query("select coalesce(sum(p.imputadoInteres + p.imputadoMora), 0) from Pago p where p.estadoCuenta.cliente.tienda.id = :idTienda")
    BigDecimal interesesCobrados(Long idTienda);
}
