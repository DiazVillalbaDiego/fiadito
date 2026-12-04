package pe.upc.fiadito.ventas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.clientes.Cliente;
import pe.upc.fiadito.estadoscuenta.EstadoCuenta;
import pe.upc.fiadito.shared.Estados.EstadoVenta;
import pe.upc.fiadito.shared.Estados.Modalidad;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Venta al crédito. Guarda una copia de la tasa usada y el ciclo (corte y pago) que le toca.
 */
@Entity
@Table(name = "venta", indexes = @Index(name = "ix_venta_cliente_ciclo", columnList = "id_cliente, fecha_corte"))
@Getter
@Setter
@NoArgsConstructor
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_venta")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente")
    private Cliente cliente;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "monto_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Modalidad modalidad;

    @Column(name = "n_cuotas", nullable = false)
    private short nCuotas = 1;

    @Column(nullable = false, precision = 14, scale = 9)
    private BigDecimal ted;

    @Column(nullable = false, precision = 14, scale = 9)
    private BigDecimal tem;

    @Column(name = "ted_mor", nullable = false, precision = 14, scale = 9)
    private BigDecimal tedMor;

    /** Tasa con la que se hizo la venta, en texto (por ejemplo "TEA 60%"). */
    @Column(name = "tasa_texto", length = 40)
    private String tasaTexto;

    /** true si en esta venta se usó una tasa distinta a la pactada con el cliente. */
    @Column(name = "tasa_especial")
    private Boolean tasaEspecial;

    /** Capital que falta pagar después de los pagos anticipados (vacío = monto total). */
    @Column(name = "saldo_capital", precision = 10, scale = 2)
    private BigDecimal saldoCapital;

    /** Desde esta fecha corre el interés de una compra a fin de mes con pago anticipado. */
    @Column(name = "fecha_base")
    private LocalDate fechaBase;

    @Column(name = "fecha_corte", nullable = false)
    private LocalDate fechaCorte;

    @Column(name = "fecha_pago", nullable = false)
    private LocalDate fechaPago;

    /** Interés compensatorio de la compra a fin de mes (se calcula en la fecha de corte). */
    @Column(precision = 10, scale = 2)
    private BigDecimal interes;

    /** Deuda capitalizada al final de la gracia (solo en cuotas). */
    @Column(name = "capital_gracia", precision = 10, scale = 2)
    private BigDecimal capitalGracia;

    @Column(name = "dias_gracia")
    private Short diasGracia;

    @Column(name = "cuota_fija", precision = 10, scale = 2)
    private BigDecimal cuotaFija;

    @Column(precision = 12, scale = 7)
    private BigDecimal tcea;

    @ManyToOne
    @JoinColumn(name = "id_estado_cuenta")
    private EstadoCuenta estadoCuenta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoVenta estado = EstadoVenta.PENDIENTE;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DetalleVenta> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numero")
    private List<Cuota> cuotas = new ArrayList<>();

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL)
    @OrderBy("fechaReal, id")
    private List<Prepago> prepagos = new ArrayList<>();

    /** Capital que falta pagar (descuenta los pagos anticipados). */
    public BigDecimal capitalPendiente() {
        return saldoCapital != null ? saldoCapital : montoTotal;
    }

    /** Fecha desde la que corre el interés de una compra a fin de mes. */
    public LocalDate fechaInicioInteres() {
        return fechaBase != null ? fechaBase : fechaHora.toLocalDate();
    }

    /** Suma de los pagos anticipados de la venta. */
    public BigDecimal totalPrepagado() {
        return prepagos.stream().map(Prepago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Texto corto con los ítems de la venta. */
    public String descripcion() {
        return detalles.stream().map(d -> d.getItem().getNombre()).reduce((a, b) -> a + ", " + b).orElse("");
    }
}
