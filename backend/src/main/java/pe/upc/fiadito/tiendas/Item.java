package pe.upc.fiadito.tiendas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;
import pe.upc.fiadito.shared.Estados.TipoItem;

import java.math.BigDecimal;

/**
 * Producto o servicio del catálogo, con precio al contado, precio al crédito y si se puede pagar en cuotas.
 */
@Entity
@Table(name = "item")
@Getter
@Setter
@NoArgsConstructor
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tienda")
    private Tienda tienda;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_categoria")
    private Categoria categoria;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_unidad")
    private UnidadMedida unidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoItem tipo = TipoItem.PRODUCTO;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 50)
    private String marca;

    @Column(length = 100)
    private String proveedor;

    @Column(length = 255)
    private String descripcion;

    /** Imagen en formato data URL (JPG/PNG de hasta 2 MB). */
    @Column(columnDefinition = "text")
    private String imagen;

    @Column(name = "precio_contado", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioContado;

    @Column(name = "precio_credito", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioCredito;

    @Column(name = "permite_cuotas", nullable = false)
    private boolean permiteCuotas;

    private Integer stock;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoRegistro estado = EstadoRegistro.ACTIVO;
}
