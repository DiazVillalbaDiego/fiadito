package pe.upc.fiadito.ventas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Pago anticipado (parcial o total) de una venta antes de su fecha de pago: primero cubre el interés
 * de los días usados y el resto baja el capital.
 */
@Entity
@Table(name = "prepago")
@Getter
@Setter
@NoArgsConstructor
public class Prepago {

    /** Qué pasa con la deuda después del pago anticipado. */
    public enum Efecto { REDUCIR_CUOTA, REDUCIR_PLAZO, REDUCIR_SALDO, CANCELACION }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_prepago")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_venta")
    private Venta venta;

    @Column(name = "fecha_real", nullable = false)
    private LocalDate fechaReal;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    /** Interés de los días usados hasta la fecha del pago. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal interes;

    /** Parte del pago que bajó el capital. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal capital;

    /** Deuda a la fecha del pago (capital más interés de los días usados). */
    @Column(name = "deuda_antes", nullable = false, precision = 10, scale = 2)
    private BigDecimal deudaAntes;

    @Column(name = "saldo_despues", nullable = false, precision = 10, scale = 2)
    private BigDecimal saldoDespues;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 14)
    private Efecto efecto;

    @Column(name = "cuotas_antes")
    private Short cuotasAntes;

    @Column(name = "cuotas_despues")
    private Short cuotasDespues;

    @Column(name = "cuota_antes", precision = 10, scale = 2)
    private BigDecimal cuotaAntes;

    @Column(name = "cuota_despues", precision = 10, scale = 2)
    private BigDecimal cuotaDespues;

    @Column(name = "registrado_en", nullable = false)
    private LocalDateTime registradoEn;
}
