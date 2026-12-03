package pe.upc.fiadito.estadoscuenta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Datos de estados de cuenta.
 */
public final class EstadoCuentaDtos {

    private EstadoCuentaDtos() {
    }

    public record GenerarRequest(LocalDate fechaCorte, Long idCliente) {
    }

    public record EstadoResumen(Long id, Long idCliente, String cliente, LocalDate fechaCorte, LocalDate fechaPago,
                                BigDecimal capital, BigDecimal interes, BigDecimal total, String estado,
                                String situacion, int diasMora) {
    }

    public record Tablero(int generados, BigDecimal porCobrar, int pendientes, int pagados, BigDecimal totalPagado,
                          int vencidos, BigDecimal totalVencido, List<EstadoResumen> estados) {
    }

    public record CompraEstado(Long idVenta, LocalDateTime fechaHora, String descripcion, BigDecimal monto, int dias,
                               BigDecimal interes, BigDecimal subtotal) {
    }

    public record CuotaEstado(Long idVenta, String descripcion, int numero, int de, LocalDate fechaVenc,
                              BigDecimal interes, BigDecimal amortizacion, BigDecimal monto) {
    }

    public record PagoEstado(Long id, LocalDate fechaReal, int diasMora, BigDecimal intCompMora,
                             BigDecimal intMoratorio, BigDecimal total, BigDecimal imputadoMora,
                             BigDecimal imputadoInteres, BigDecimal imputadoCapital, BigDecimal tcea) {
    }

    public record EstadoDetalle(Long id, Long idCliente, String cliente, String moneda, LocalDate fechaCorte,
                                LocalTime horaCorte, LocalDate fechaPago, String tasaTexto, String teaTexto,
                                String tasaMorTexto, BigDecimal capital, BigDecimal interes, BigDecimal total,
                                BigDecimal totalCuotas, String estado, List<CompraEstado> compras,
                                List<CuotaEstado> cuotas, List<CompraEstado> siguienteCiclo, PagoEstado pago) {
    }
}
