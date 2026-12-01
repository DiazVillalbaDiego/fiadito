package pe.upc.fiadito.iam;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pe.upc.fiadito.shared.NegocioException;

/**
 * Devuelve el usuario que hizo la petición y su IP.
 */
public final class UsuarioActual {

    private UsuarioActual() {
    }

    public static UsuarioAutenticado get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UsuarioAutenticado u)) {
            return null;
        }
        return u;
    }

    public static Long idTienda() {
        UsuarioAutenticado u = get();
        if (u == null || u.idTienda() == null) {
            throw new NegocioException("Tu usuario no está asociado a una tienda");
        }
        return u.idTienda();
    }

    public static String ip() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs)) {
            return null;
        }
        HttpServletRequest req = attrs.getRequest();
        String reenviada = req.getHeader("X-Forwarded-For");
        if (reenviada != null && !reenviada.isBlank()) {
            return reenviada.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}
