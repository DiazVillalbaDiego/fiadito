package pe.upc.fiadito.tiendas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.shared.Estados.Moneda;
import pe.upc.fiadito.shared.Estados.TipoItems;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * Configuración de cada tienda para adaptarse a su rubro y valores por defecto de nuevos clientes.
 */
@Entity
@Table(name = "config_tienda")
@Getter
@Setter
@NoArgsConstructor
public class ConfigTienda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_config")
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_tienda", unique = true)
    private Tienda tienda;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_items", nullable = false, length = 12)
    private TipoItems tipoItems = TipoItems.PRODUCTOS;

    @Column(name = "controla_stock", nullable = false)
    private boolean controlaStock = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "moneda_def", nullable = false, length = 3)
    private Moneda monedaDef = Moneda.PEN;

    @Column(name = "tasa_def", precision = 12, scale = 7)
    private BigDecimal tasaDef;

    @Column(name = "dia_corte_def", nullable = false)
    private short diaCorteDef = 20;

    @Column(name = "hora_corte_def", nullable = false)
    private LocalTime horaCorteDef = LocalTime.of(23, 59);

    @Column(name = "dia_pago_def", nullable = false)
    private short diaPagoDef = 26;
}
