package pe.upc.fiadito.iam;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.upc.fiadito.iam.AuthDtos.*;

/**
 * Endpoints de inicio y cierre de sesión.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @GetMapping("/captcha")
    public CaptchaService.Captcha captcha() {
        return service.captcha();
    }

    @PostMapping("/login")
    public LoginPaso1 login(@Valid @RequestBody LoginRequest req) {
        return service.login(req);
    }

    @PostMapping("/reenviar")
    public LoginPaso1 reenviar(@Valid @RequestBody ReenviarRequest req) {
        return service.reenviar(req);
    }

    @PostMapping("/verificar")
    public Sesion verificar(@Valid @RequestBody VerificarRequest req) {
        return service.verificar(req);
    }

    @PostMapping("/cambiar-clave")
    public ResponseEntity<Void> cambiarClave(@Valid @RequestBody CambiarClaveRequest req) {
        service.cambiarClave(req);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        service.logout();
        return ResponseEntity.noContent().build();
    }
}
