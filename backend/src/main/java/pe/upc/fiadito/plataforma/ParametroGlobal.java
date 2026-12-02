package pe.upc.fiadito.plataforma;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Tasa máxima del BCRP vigente en un periodo (TEA en soles y en dólares).
 */
@Entity
@Table(name = "parametro_global")
@Getter
@Setter
@NoArgsConstructor
public class ParametroGlobal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_parametro")
    private Long id;

    @Column(name = "tasa_max_pen", nullable = false, precision = 12, scale = 7)
    private BigDecimal tasaMaxPen;

    @Column(name = "tasa_max_usd", nullable = false, precision = 12, scale = 7)
    private BigDecimal tasaMaxUsd;

    @Column(name = "factor_moratoria", nullable = false, precision = 5, scale = 4)
    private BigDecimal factorMoratoria;

    @Column(name = "vigencia_desde", nullable = false)
    private LocalDate vigenciaDesde;

    @Column(name = "vigencia_hasta", nullable = false)
    private LocalDate vigenciaHasta;

    @Column(length = 150)
    private String fuente;
}
