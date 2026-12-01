package pe.upc.fiadito.iam;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Datos que entran y salen del login.
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Ingresa tu correo") @Email(message = "El correo no es válido") String correo,
            @NotBlank(message = "Ingresa tu contraseña") String clave,
            @NotBlank(message = "Falta el captcha") String captchaToken,
            @NotBlank(message = "Responde el captcha") String captchaRespuesta) {
    }

    public record LoginPaso1(String correo, String correoEnmascarado, int minutos, String codigoDev) {
    }

    public record VerificarRequest(
            @NotBlank(message = "Falta el correo") String correo,
            @NotBlank(message = "Ingresa el código") String codigo) {
    }

    public record ReenviarRequest(@NotBlank(message = "Falta el correo") String correo) {
    }

    public record Sesion(String token, String perfil, String nombre, String correo,
                         Long idTienda, String nombreTienda, int minutosInactividad) {
    }

    public record CambiarClaveRequest(
            @NotBlank(message = "Ingresa tu contraseña actual") String actual,
            @NotBlank(message = "Ingresa la nueva contraseña") String nueva) {
    }
}
