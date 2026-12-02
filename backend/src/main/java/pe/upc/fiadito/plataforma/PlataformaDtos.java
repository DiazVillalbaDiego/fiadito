package pe.upc.fiadito.plataforma;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos que usa el administrador de la plataforma.
 */
public final class PlataformaDtos {

    private PlataformaDtos() {
    }

    public record TiendaRequest(
            @NotBlank(message = "Ingresa el RUC") @Pattern(regexp = "\\d{11}", message = "El RUC debe tener 11 dígitos") String ruc,
            @NotBlank(message = "Ingresa el nombre comercial") @Size(max = 100) String nombre,
            @NotNull(message = "Elige el rubro") Long idRubro,
            @NotBlank(message = "Ingresa la dirección") @Size(max = 150) String direccion,
            List<String> distritos,
            @NotBlank(message = "Ingresa el nombre del administrador") String adminNombre,
            @NotBlank(message = "Ingresa el correo del administrador") @Email(message = "El correo no es válido") String adminCorreo) {
    }

    public record TiendaResumen(Long id, String ruc, String nombre, Long idRubro, String rubro, String direccion,
                                List<String> zonas, String adminNombre, String adminCorreo, String estado) {
    }

    public record TiendaCreada(Long id, String adminCorreo, String claveTemporal) {
    }

    public record EstadoRequest(@NotBlank(message = "Falta el estado") String estado) {
    }

    public record RubroRequest(@NotBlank(message = "Ingresa el nombre del rubro") @Size(max = 50) String nombre,
                               @Size(max = 20) String unidadSugerida) {
    }

    public record RubroResumen(Long id, String nombre, String unidadSugerida, long tiendas, String estado) {
    }

    public record ParametroRequest(
            @NotNull(message = "Ingresa la tasa máxima en soles") @DecimalMin(value = "0.0", inclusive = false) BigDecimal tasaMaxPen,
            @NotNull(message = "Ingresa la tasa máxima en dólares") @DecimalMin(value = "0.0", inclusive = false) BigDecimal tasaMaxUsd,
            @NotNull(message = "Ingresa el inicio de la vigencia") LocalDate vigenciaDesde,
            @NotNull(message = "Ingresa el fin de la vigencia") LocalDate vigenciaHasta,
            @Size(max = 150) String fuente) {
    }

    public record ParametroResponse(Long id, BigDecimal tasaMaxPen, BigDecimal tasaMaxUsd, BigDecimal factorMoratoria,
                                    BigDecimal moratoriaMaxPen, BigDecimal moratoriaMaxUsd,
                                    LocalDate vigenciaDesde, LocalDate vigenciaHasta, String fuente, boolean vigente) {
    }

    public record AuditoriaFila(Long id, LocalDateTime fechaHora, String usuario, String operacion, String tabla,
                                Long idRegistro, String ip, String valorAnterior, String valorNuevo) {
    }

    public record Pagina<T>(List<T> contenido, int pagina, int totalPaginas, long total) {
    }

    public record UsuarioBloqueado(Long id, String correo, String nombre, String perfil) {
    }

    public record Resumen(long tiendasActivas, long tiendasTotal, long rubros, ParametroResponse parametroVigente) {
    }
}
