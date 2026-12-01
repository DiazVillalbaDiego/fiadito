package pe.upc.fiadito.estadoscuenta;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.clientes.Cliente;
import pe.upc.fiadito.shared.Estados;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Listado de pago que se genera en la fecha de corte: compras del ciclo, cuotas del mes e intereses.
 */
@Entity
@Table(name = "estado_cuenta", uniqueConstraints = @UniqueConstraint(name = "uk_estado_cliente_corte", columnNames = {"id_cliente", "fecha_corte"}))
@Getter
@Setter
@NoArgsConstructor
public class EstadoCuenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente")
    private Cliente cliente;

    @Column(name = "fecha_corte", nullable = false)
    private LocalDate fechaCorte;

    @Column(name = "fecha_pago", nullable = false)
    private LocalDate fechaPago;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal capital;

    @Column(name = "interes_comp", nullable = false, precision = 10, scale = 2)
    private BigDecimal interesComp;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "ted", nullable = false, precision = 14, scale = 9)
    private BigDecimal ted;

    @Column(name = "ted_mor", nullable = false, precision = 14, scale = 9)
    private BigDecimal tedMor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Estados.EstadoCuenta estado = Estados.EstadoCuenta.PENDIENTE;

    @Column(name = "generado_en", nullable = false)
    private LocalDateTime generadoEn;
}
