package pe.upc.fiadito.plataforma;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;

/**
 * Giro del negocio (bodega, pollería, peluquería...).
 */
@Entity
@Table(name = "rubro")
@Getter
@Setter
@NoArgsConstructor
public class Rubro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rubro")
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String nombre;

    @Column(name = "unidad_sugerida", length = 20)
    private String unidadSugerida;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoRegistro estado = EstadoRegistro.ACTIVO;

    public Rubro(String nombre, String unidadSugerida) {
        this.nombre = nombre;
        this.unidadSugerida = unidadSugerida;
    }
}
