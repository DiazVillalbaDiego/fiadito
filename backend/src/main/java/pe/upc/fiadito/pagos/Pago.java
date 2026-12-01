package pe.upc.fiadito.pagos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.estadoscuenta.EstadoCuenta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Pago total de un estado de cuenta, con la mora y la imputación (mora, interés y capital).
 */
@Entity
@Table(name = "pago")
@Getter
@Setter
@NoArgsConstructor
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_estado", unique = true)
    private EstadoCuenta estadoCuenta;

    @Column(name = "fecha_real", nullable = false)
    private LocalDate fechaReal;

    @Column(name = "dias_mora", nullable = false)
    private short diasMora;

    @Column(name = "int_comp_mora", nullable = false, precision = 10, scale = 2)
    private BigDecimal intCompMora;

    @Column(name = "int_moratorio", nullable = false, precision = 10, scale = 2)
    private BigDecimal intMoratorio;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "imputado_mora", nullable = false, precision = 10, scale = 2)
    private BigDecimal imputadoMora;

    @Column(name = "imputado_interes", nullable = false, precision = 10, scale = 2)
    private BigDecimal imputadoInteres;

    @Column(name = "imputado_capital", nullable = false, precision = 10, scale = 2)
    private BigDecimal imputadoCapital;

    @Column(precision = 12, scale = 7)
    private BigDecimal tcea;

    @Column(name = "registrado_en", nullable = false)
    private LocalDateTime registradoEn;
}
