package pe.upc.fiadito.tiendas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Unidad de medida (unidad, kg, docena, sesión...).
 */
@Entity
@Table(name = "unidad_medida")
@Getter
@Setter
@NoArgsConstructor
public class UnidadMedida {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_unidad")
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String nombre;

    public UnidadMedida(String nombre) {
        this.nombre = nombre;
    }
}
