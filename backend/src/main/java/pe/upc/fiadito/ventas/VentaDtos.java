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
            LocalDateTime fechaHora,
            String tipoTasa,
            @DecimalMin(value = "0.0", inclusive = false, message = "La tasa debe ser mayor que cero") BigDecimal valorTasa,
            String periodoTasa,
            String capitalizacion) {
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
                             boolean tasaEspecial, TasaVenta tasa, CondicionesVenta condiciones,
                             Integer diasHastaPago, BigDecimal interesEstimado, BigDecimal totalEstimado,
                             Integer diasGracia, BigDecimal capitalGracia, BigDecimal cuota, BigDecimal tcea,
                             List<FilaCronograma> cronograma, BigDecimal capitalPendiente, BigDecimal totalPrepagado,
                             List<PrepagoFila> prepagos, String estado) {
    }

    /** Tasa que se usa en la venta, con sus datos para el formulario. */
    public record TasaVenta(String tipoTasa, BigDecimal valorTasa, String periodoTasa, String capitalizacion) {
    }

    /** Condiciones pactadas con el cliente que aplican a la venta. */
    public record CondicionesVenta(String tasaPactadaTexto, String teaPactadaTexto, String tasaMorTexto,
                                   int diaCorte, int diaPago, BigDecimal topeTea) {
    }

    public record ItemComprado(String nombre, BigDecimal cantidad, String unidad, BigDecimal precioUnitario,
                               BigDecimal subtotal) {
    }

    /** Fila del listado de ventas (y de compras del cliente) con su tasa, interés y lo que falta pagar. */
    public record VentaFila(Long id, LocalDateTime fechaHora, Long idCliente, String cliente, String descripcion,
                            List<ItemComprado> items, String modalidad, int nCuotas, int cuotasPagadas,
                            BigDecimal monto, String tasaTexto, String teaTexto, boolean tasaEspecial,
                            BigDecimal cuota, BigDecimal interes, BigDecimal total, BigDecimal prepagado,
                            BigDecimal porPagar, LocalDate fechaCorte, LocalDate fechaPago, String estado) {
    }

    public record PrepagoRequest(
            @NotNull(message = "Ingresa la fecha del pago") LocalDate fechaReal,
            @NotNull(message = "Ingresa el monto") @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero") BigDecimal monto,
            String opcion) {
    }

    public record PrepagoFila(Long id, LocalDate fechaReal, BigDecimal monto, BigDecimal interes, BigDecimal capital,
                              BigDecimal saldoDespues, String efecto, Integer cuotasAntes, Integer cuotasDespues,
                              BigDecimal cuotaAntes, BigDecimal cuotaDespues) {
    }

    /** Resultado de un pago anticipado: interés de los días usados, nuevo saldo y nuevo cronograma. */
    public record PrepagoVista(Long idVenta, String modalidad, String moneda, LocalDate fechaReal, int dias,
                               BigDecimal capitalBase, BigDecimal interes, BigDecimal deuda, BigDecimal monto,
                               BigDecimal capital, BigDecimal saldoDespues, String efecto,
                               Integer cuotasAntes, Integer cuotasDespues, BigDecimal cuotaAntes,
                               BigDecimal cuotaDespues, BigDecimal ahorro, List<FilaCronograma> cronograma,
                               Long idPrepago) {
    }
}
