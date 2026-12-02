package pe.upc.fiadito.tiendas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Categoría del catálogo de una tienda (abarrotes, bebidas, cortes...).
 */
@Entity
@Table(name = "categoria")
@Getter
@Setter
@NoArgsConstructor
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tienda")
    private Tienda tienda;

    @Column(nullable = false, length = 50)
    private String nombre;

    public Categoria(Tienda tienda, String nombre) {
        this.tienda = tienda;
        this.nombre = nombre;
    }
}
