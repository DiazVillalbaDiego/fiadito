package pe.upc.fiadito.ventas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.estadoscuenta.EstadoCuenta;
import pe.upc.fiadito.shared.Estados.EstadoCuota;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fila del cronograma del método francés; se cobra en el estado de cuenta de su mes.
 */
@Entity
@Table(name = "cuota")
@Getter
@Setter
@NoArgsConstructor
public class Cuota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cuota")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_venta")
    private Venta venta;

    @Column(nullable = false)
    private short numero;

    @Column(name = "fecha_venc", nullable = false)
    private LocalDate fechaVenc;

    @Column(name = "saldo_ini", nullable = false, precision = 10, scale = 2)
    private BigDecimal saldoIni;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal interes;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amortizacion;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(name = "saldo_final", nullable = false, precision = 10, scale = 2)
    private BigDecimal saldoFinal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoCuota estado = EstadoCuota.PENDIENTE;

    @ManyToOne
    @JoinColumn(name = "id_estado_cuenta")
    private EstadoCuenta estadoCuenta;
}
