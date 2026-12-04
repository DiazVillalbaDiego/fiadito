package pe.upc.fiadito.clientes;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.iam.Usuario;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;
import pe.upc.fiadito.tiendas.Tienda;

import java.time.LocalDateTime;

/**
 * Vecino que recibe crédito de una tienda, con su consentimiento de datos personales.
 */
@Entity
@Table(name = "cliente", uniqueConstraints = @UniqueConstraint(name = "uk_cliente_dni_tienda", columnNames = {"id_tienda", "dni"}))
@Getter
@Setter
@NoArgsConstructor
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cliente")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tienda")
    private Tienda tienda;

    @ManyToOne
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @Column(nullable = false, length = 8)
    private String dni;

    @Column(nullable = false, length = 100)
    private String nombres;

    @Column(length = 15)
    private String telefono;

    @Column(length = 100)
    private String correo;

    @Column(nullable = false, length = 150)
    private String direccion;

    @Column(nullable = false, length = 60)
    private String distrito;

    @Column(name = "acepta_politica", nullable = false)
    private boolean aceptaPolitica;

    @Column(name = "fecha_consentimiento", nullable = false)
    private LocalDateTime fechaConsentimiento;

    /** Fecha en que autorizó el tratamiento de sus datos personales. */
    @Column(name = "fecha_tratamiento")
    private LocalDateTime fechaTratamiento;

    /** Fecha en que aceptó la política de seguridad y confidencialidad de sus datos. */
    @Column(name = "fecha_confidencialidad")
    private LocalDateTime fechaConfidencialidad;

    /** Fecha en que autorizó el almacenamiento de sus datos mientras tenga crédito en la tienda. */
    @Column(name = "fecha_almacenamiento")
    private LocalDateTime fechaAlmacenamiento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoRegistro estado = EstadoRegistro.ACTIVO;

    @OneToOne(mappedBy = "cliente", cascade = CascadeType.ALL)
    private CondicionCredito condicion;
}
