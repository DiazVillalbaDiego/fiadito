package pe.upc.fiadito.tiendas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Distrito o urbanización donde viven los clientes de una tienda.
 */
@Entity
@Table(name = "zona_influencia")
@Getter
@Setter
@NoArgsConstructor
public class ZonaInfluencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_zona")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tienda")
    private Tienda tienda;

    @Column(nullable = false, length = 60)
    private String distrito;

    public ZonaInfluencia(Tienda tienda, String distrito) {
        this.tienda = tienda;
        this.distrito = distrito;
    }
}
