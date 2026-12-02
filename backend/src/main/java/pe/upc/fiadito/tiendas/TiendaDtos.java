package pe.upc.fiadito.tiendas;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

/**
 * Datos de configuración de la tienda y de su catálogo.
 */
public final class TiendaDtos {

    private TiendaDtos() {
    }

    public record Opcion(Long id, String nombre) {
    }

    public record ConfigResponse(Long idTienda, String nombre, String ruc, String rubro, String direccion,
                                 String tipoItems, boolean controlaStock, String monedaDef, BigDecimal tasaDef,
                                 int diaCorteDef, LocalTime horaCorteDef, int diaPagoDef,
                                 List<Opcion> zonas, List<Opcion> categorias, List<Opcion> unidades) {
    }

    public record ConfigRequest(
            @NotBlank(message = "Elige el tipo de ítems") String tipoItems,
            boolean controlaStock,
            @NotBlank(message = "Elige la moneda") String monedaDef,
            @DecimalMin(value = "0.0", message = "La tasa no puede ser negativa") BigDecimal tasaDef,
            @Min(value = 1, message = "El día de corte va de 1 a 28") @Max(value = 28, message = "El día de corte va de 1 a 28") int diaCorteDef,
            @NotNull(message = "Ingresa la hora de corte") LocalTime horaCorteDef,
            @Min(value = 2, message = "El día de pago va de 2 a 30") @Max(value = 30, message = "El día de pago va de 2 a 30") int diaPagoDef) {
    }

    public record NombreRequest(@NotBlank(message = "Ingresa el nombre") @Size(max = 60) String nombre) {
    }

    public record ItemRequest(
            @NotBlank(message = "Elige si es producto o servicio") String tipo,
            @NotBlank(message = "Ingresa el nombre") @Size(max = 100) String nombre,
            @Size(max = 50) String marca,
            @Size(max = 100) String proveedor,
            @Size(max = 255) String descripcion,
            @NotNull(message = "Elige la categoría") Long idCategoria,
            @NotNull(message = "Elige la unidad de medida") Long idUnidad,
            String imagen,
            @NotNull(message = "Ingresa el precio al contado") @DecimalMin(value = "0.01", message = "El precio debe ser mayor que cero") BigDecimal precioContado,
            @NotNull(message = "Ingresa el precio al crédito") @DecimalMin(value = "0.01", message = "El precio debe ser mayor que cero") BigDecimal precioCredito,
            boolean permiteCuotas,
            @Min(value = 0, message = "El stock no puede ser negativo") Integer stock) {
    }

    public record ItemResponse(Long id, String tipo, String nombre, String marca, String proveedor, String descripcion,
                               Long idCategoria, String categoria, Long idUnidad, String unidad, String imagen,
                               BigDecimal precioContado, BigDecimal precioCredito, boolean permiteCuotas,
                               Integer stock, String estado) {
    }
}
