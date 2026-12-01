package pe.upc.fiadito.iam;

import org.springframework.stereotype.Service;
import pe.upc.fiadito.shared.NegocioException;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Captcha simple de suma: el servidor guarda la respuesta y el usuario debe escribirla.
 */
@Service
public class CaptchaService {

    public record Captcha(String token, String pregunta) {
    }

    private record Pendiente(int respuesta, Instant vence) {
    }

    private final Map<String, Pendiente> pendientes = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public Captcha nuevo() {
        pendientes.entrySet().removeIf(e -> e.getValue().vence().isBefore(Instant.now()));
        int a = 1 + random.nextInt(9);
        int b = 1 + random.nextInt(9);
        String token = UUID.randomUUID().toString();
        pendientes.put(token, new Pendiente(a + b, Instant.now().plusSeconds(300)));
        return new Captcha(token, "¿Cuánto es " + a + " + " + b + "?");
    }

    public void validar(String token, String respuesta) {
        Pendiente p = token == null ? null : pendientes.remove(token);
        if (p == null || p.vence().isBefore(Instant.now())) {
            throw new NegocioException("El captcha venció. Vuelve a intentarlo.");
        }
        if (respuesta == null || !respuesta.trim().equals(String.valueOf(p.respuesta()))) {
            throw new NegocioException("La respuesta del captcha no es correcta");
        }
    }
}
