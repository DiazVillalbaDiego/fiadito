package pe.upc.fiadito.iam;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pe.upc.fiadito.shared.Estados.Perfil;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Crea y valida los tokens JWT de sesión.
 */
@Service
public class JwtService {

    private final SecretKey clave;
    private final long minutos;

    public JwtService(@Value("${app.jwt.secret}") String secreto, @Value("${app.jwt.minutos}") long minutos) {
        if (secreto == null || secreto.length() < 32) {
            throw new IllegalStateException("Configura la variable JWT_SECRET con al menos 32 caracteres");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.minutos = minutos;
    }

    public String generar(UsuarioAutenticado u) {
        Instant ahora = Instant.now();
        var builder = Jwts.builder()
                .subject(u.correo())
                .claim("id", u.id())
                .claim("perfil", u.perfil().name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(minutos, ChronoUnit.MINUTES)));
        if (u.idTienda() != null) {
            builder.claim("tienda", u.idTienda());
        }
        return builder.signWith(clave).compact();
    }

    public UsuarioAutenticado leer(String token) {
        Claims c = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
        Number tienda = c.get("tienda", Number.class);
        return new UsuarioAutenticado(
                c.get("id", Number.class).longValue(),
                c.getSubject(),
                Perfil.valueOf(c.get("perfil", String.class)),
                tienda == null ? null : tienda.longValue());
    }
}
