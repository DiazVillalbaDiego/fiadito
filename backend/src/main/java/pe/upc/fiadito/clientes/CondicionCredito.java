package pe.upc.fiadito.clientes;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.finanzas.Periodo;
import pe.upc.fiadito.finanzas.TasaPactada;
import pe.upc.fiadito.finanzas.TasaPactada.TipoTasa;
import pe.upc.fiadito.shared.Estados.Moneda;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * Condiciones de crédito pactadas con el cliente: tasas, moneda, límite, cuotas y fechas de corte y pago.
 */
@Entity
@Table(name = "condicion_credito")
@Getter
@Setter
@NoArgsConstructor
public class CondicionCredito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_condicion")
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_cliente", unique = true)
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_tasa", nullable = false, length = 10)
    private TipoTasa tipoTasa;

    @Column(name = "valor_tasa", nullable = false, precision = 12, scale = 7)
    private BigDecimal valorTasa;

    @Enumerated(EnumType.STRING)
    @Column(name = "periodo_tasa", nullable = false, length = 14)
    private Periodo periodoTasa;

    @Enumerated(EnumType.STRING)
    @Column(length = 14)
    private Periodo capitalizacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_tasa_mor", nullable = false, length = 10)
    private TipoTasa tipoTasaMor;

    @Column(name = "valor_tasa_mor", nullable = false, precision = 12, scale = 7)
    private BigDecimal valorTasaMor;

    @Enumerated(EnumType.STRING)
    @Column(name = "periodo_tasa_mor", nullable = false, length = 14)
    private Periodo periodoTasaMor;

    @Enumerated(EnumType.STRING)
    @Column(name = "capitalizacion_mor", length = 14)
    private Periodo capitalizacionMor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Moneda moneda = Moneda.PEN;

    @Column(name = "limite_credito", nullable = false, precision = 10, scale = 2)
    private BigDecimal limiteCredito;

    @Column(name = "max_meses", nullable = false)
    private short maxMeses;

    @Column(name = "dia_corte", nullable = false)
    private short diaCorte;

    @Column(name = "hora_corte", nullable = false)
    private LocalTime horaCorte = LocalTime.of(23, 59);

    @Column(name = "dia_pago", nullable = false)
    private short diaPago;

    public TasaPactada tasa() {
        return new TasaPactada(tipoTasa, valorTasa, periodoTasa, capitalizacion);
    }

    public TasaPactada tasaMoratoria() {
        return new TasaPactada(tipoTasaMor, valorTasaMor, periodoTasaMor, capitalizacionMor);
    }
}
