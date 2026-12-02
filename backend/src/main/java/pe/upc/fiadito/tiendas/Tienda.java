package pe.upc.fiadito.tiendas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.iam.Usuario;
import pe.upc.fiadito.plataforma.Rubro;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;

/**
 * Negocio registrado en la plataforma, con su rubro y su administrador.
 */
@Entity
@Table(name = "tienda")
@Getter
@Setter
@NoArgsConstructor
public class Tienda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tienda")
    private Long id;

    @Column(nullable = false, unique = true, length = 11)
    private String ruc;

    @Column(nullable = false, length = 100)
    private String nombre;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_rubro")
    private Rubro rubro;

    @Column(nullable = false, length = 150)
    private String direccion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoRegistro estado = EstadoRegistro.ACTIVO;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario_admin")
    private Usuario adminUsuario;
}
