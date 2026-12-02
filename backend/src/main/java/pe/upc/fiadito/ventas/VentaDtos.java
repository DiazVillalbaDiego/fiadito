package pe.upc.fiadito.ventas;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Datos de una venta al crédito y su vista previa.
 */
public final class VentaDtos {

    private VentaDtos() {
    }

    public record ItemVenta(@NotNull(message = "Falta el ítem") Long idItem,
                            @NotNull(message = "Falta la cantidad") @DecimalMin(value = "0.001", message = "La cantidad debe ser mayor que cero") BigDecimal cantidad) {
    }

    public record VentaRequest(
            @NotNull(message = "Elige el cliente") Long idCliente,
            @NotEmpty(message = "Agrega al menos un ítem") List<@Valid ItemVenta> items,
            @NotBlank(message = "Elige la modalidad") String modalidad,
            Integer nCuotas,
            LocalDateTime fechaHora) {
    }

    public record LineaVenta(Long idItem, String nombre, String unidad, BigDecimal cantidad, BigDecimal precioUnitario,
                             BigDecimal subtotal, boolean permiteCuotas) {
    }

    public record FilaCronograma(int numero, LocalDate fecha, BigDecimal saldoInicial, BigDecimal interes,
                                 BigDecimal amortizacion, BigDecimal cuota, BigDecimal saldoFinal, String estado) {
    }

    public record VentaVista(Long id, Long idCliente, String cliente, String moneda, LocalDateTime fechaHora,
                             List<LineaVenta> lineas, BigDecimal monto, BigDecimal limite, BigDecimal deudaActual,
                             BigDecimal disponible, BigDecimal disponibleDespues, String modalidad, int nCuotas,
                             int maxMeses, boolean todosPermitenCuotas,
                             LocalDate fechaCorte, LocalTime horaCorte, LocalDate fechaPago, boolean despuesDelCorte,
                             String tasaTexto, BigDecimal ted, BigDecimal tem, String teaTexto,
                             Integer diasHastaPago, BigDecimal interesEstimado, BigDecimal totalEstimado,
                             Integer diasGracia, BigDecimal capitalGracia, BigDecimal cuota, BigDecimal tcea,
                             List<FilaCronograma> cronograma, String estado) {
    }
}
