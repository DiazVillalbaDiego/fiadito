package pe.upc.fiadito.ventas;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;

/**
 * Acceso a los pagos anticipados.
 */
public interface PrepagoRepository extends JpaRepository<Prepago, Long> {

    @Query("select coalesce(sum(p.interes), 0) from Prepago p where p.venta.cliente.tienda.id = :idTienda")
    BigDecimal interesesCobrados(Long idTienda);
}
