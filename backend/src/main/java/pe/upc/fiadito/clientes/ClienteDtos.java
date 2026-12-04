package pe.upc.fiadito.clientes;

import jakarta.validation.constraints.*;
import pe.upc.fiadito.ventas.VentaDtos.VentaFila;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Datos de clientes y de sus condiciones de crédito.
 */
public final class ClienteDtos {

    private ClienteDtos() {
    }

    public record ClienteRequest(
            @NotBlank(message = "Ingresa el DNI") @Pattern(regexp = "\\d{8}", message = "El DNI debe tener 8 dígitos") String dni,
            @NotBlank(message = "Ingresa los nombres y apellidos") @Size(max = 100) String nombres,
            @Size(max = 15) String telefono,
            @Email(message = "El correo no es válido") @Size(max = 100) String correo,
            @NotBlank(message = "Ingresa la dirección") @Size(max = 150) String direccion,
            @NotBlank(message = "Elige el distrito") String distrito,
            boolean aceptaTratamiento,
            boolean aceptaConfidencialidad,
            boolean aceptaAlmacenamiento,
            @NotBlank(message = "Elige el tipo de tasa") String tipoTasa,
            @NotNull(message = "Ingresa el valor de la tasa") @DecimalMin(value = "0.0", inclusive = false, message = "La tasa debe ser mayor que cero") BigDecimal valorTasa,
            @NotBlank(message = "Elige el periodo de la tasa") String periodoTasa,
            String capitalizacion,
            @NotBlank(message = "Elige el tipo de tasa moratoria") String tipoTasaMor,
            @NotNull(message = "Ingresa la tasa moratoria") @DecimalMin(value = "0.0", inclusive = false, message = "La tasa moratoria debe ser mayor que cero") BigDecimal valorTasaMor,
            @NotBlank(message = "Elige el periodo de la tasa moratoria") String periodoTasaMor,
            String capitalizacionMor,
            @NotBlank(message = "Elige la moneda") String moneda,
            @NotNull(message = "Ingresa el límite de crédito") @DecimalMin(value = "0.01", message = "El límite debe ser mayor que cero") BigDecimal limiteCredito,
            @Min(value = 1, message = "Mínimo 1 mes") @Max(value = 12, message = "Máximo 12 meses") int maxMeses,
            @Min(value = 1, message = "El día de corte va de 1 a 28") @Max(value = 28, message = "El día de corte va de 1 a 28") int diaCorte,
            LocalTime horaCorte,
            @Min(value = 2, message = "El día de pago va de 2 a 30") @Max(value = 30, message = "El día de pago va de 2 a 30") int diaPago,
            boolean crearAcceso) {
    }

    public record ClienteGuardado(Long id, String accesoCorreo, String claveTemporal) {
    }

    public record ClienteResumen(Long id, String nombres, String dni, String moneda, BigDecimal limite, BigDecimal deuda,
                                 int usoPct, LocalDate proximoPago, BigDecimal proximoTotal, String situacion,
                                 int diasMora, String estado) {
    }

    public record Condicion(String tipoTasa, BigDecimal valorTasa, String periodoTasa, String capitalizacion,
                            String tipoTasaMor, BigDecimal valorTasaMor, String periodoTasaMor, String capitalizacionMor,
                            String moneda, BigDecimal limiteCredito, int maxMeses, int diaCorte, LocalTime horaCorte,
                            int diaPago, String tasaTexto, String teaTexto, String tasaMorTexto) {
    }

    public record EstadoFila(Long id, LocalDate fechaCorte, LocalDate fechaPago, BigDecimal total, String estado) {
    }

    public record PagoFila(Long id, LocalDate fechaReal, LocalDate fechaCorte, int diasMora, BigDecimal total) {
    }

    /** Las tres autorizaciones de datos personales (Ley N° 29733) con la fecha en que se dieron. */
    public record Consentimiento(LocalDateTime tratamiento, LocalDateTime confidencialidad, LocalDateTime almacenamiento) {
    }

    public record ClienteDetalle(Long id, String dni, String nombres, String telefono, String correo, String direccion,
                                 String distrito, boolean aceptaPolitica, LocalDateTime fechaConsentimiento,
                                 Consentimiento consentimiento, String estado, boolean tieneAcceso, Condicion condicion,
                                 BigDecimal deuda, BigDecimal disponible, LocalDate proximoPago, BigDecimal proximoTotal,
                                 String situacion, int diasMora,
                                 List<VentaFila> compras, List<EstadoFila> estados, List<PagoFila> pagos) {
    }
}
