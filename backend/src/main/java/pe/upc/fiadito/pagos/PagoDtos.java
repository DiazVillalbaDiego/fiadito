package pe.upc.fiadito.pagos;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Datos del registro de pagos.
 */
public final class PagoDtos {

    private PagoDtos() {
    }

    public record SimularPagoRequest(@NotNull(message = "Elige el estado de cuenta") Long idEstadoCuenta,
                                     @NotNull(message = "Ingresa la fecha de pago") LocalDate fechaReal) {
    }

    public record PagoRequest(@NotNull(message = "Elige el estado de cuenta") Long idEstadoCuenta,
                              @NotNull(message = "Ingresa la fecha de pago") LocalDate fechaReal,
                              @NotNull(message = "Ingresa el monto") @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero") BigDecimal monto) {
    }

    public record PagoVista(Long idEstadoCuenta, String cliente, LocalDate fechaCorte, LocalDate fechaPago,
                            LocalDate fechaReal, String tasaTexto, String tasaMorTexto, BigDecimal capital,
                            BigDecimal interesCiclo, BigDecimal deuda, int diasMora, BigDecimal intCompMora,
                            BigDecimal intMoratorio, BigDecimal total, BigDecimal imputadoMora,
                            BigDecimal imputadoInteres, BigDecimal imputadoCapital, BigDecimal tcea, Long idPago) {
    }

    public record PorCobrar(Long idEstadoCuenta, Long idCliente, String cliente, LocalDate fechaPago,
                            BigDecimal total, BigDecimal totalHoy, int diasMora, int diasParaVencer) {
    }

    public record PagoHistorial(Long id, LocalDate fechaReal, String cliente, LocalDate fechaCorte, int diasMora,
                                BigDecimal total) {
    }

    public record TableroPagos(BigDecimal porCobrar, int clientesPorCobrar, BigDecimal vencido, int clientesEnMora,
                               BigDecimal cobradoMes, int pagosMes, List<PorCobrar> pendientes,
                               List<PagoHistorial> historial) {
    }
}
