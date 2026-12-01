package pe.upc.fiadito.auditoria;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.iam.UsuarioActual;
import pe.upc.fiadito.iam.UsuarioAutenticado;
import pe.upc.fiadito.shared.Reloj;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Guarda una fila de auditoría por cada operación importante.
 */
@Service
public class AuditoriaService {

    private final AuditoriaRepository repo;
    private final Reloj reloj;

    public AuditoriaService(AuditoriaRepository repo, Reloj reloj) {
        this.repo = repo;
        this.reloj = reloj;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String operacion, String tabla, Long idRegistro, Map<String, ?> anterior, Map<String, ?> nuevo) {
        UsuarioAutenticado u = UsuarioActual.get();
        registrarComo(u == null ? null : u.id(), u == null ? "sistema" : u.correo(),
                u == null ? null : u.idTienda(), operacion, tabla, idRegistro, anterior, nuevo);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarComo(Long idUsuario, String usuario, Long idTienda, String operacion, String tabla,
                              Long idRegistro, Map<String, ?> anterior, Map<String, ?> nuevo) {
        Auditoria a = new Auditoria();
        a.setIdUsuario(idUsuario);
        a.setUsuario(usuario);
        a.setIdTienda(idTienda);
        a.setFechaHora(reloj.ahora());
        a.setIp(UsuarioActual.ip());
        a.setOperacion(operacion);
        a.setTabla(tabla);
        a.setIdRegistro(idRegistro);
        a.setValorAnterior(json(anterior));
        a.setValorNuevo(json(nuevo));
        repo.save(a);
    }

    /** Convierte un mapa simple a texto con formato JSON. */
    static String json(Map<String, ?> datos) {
        if (datos == null || datos.isEmpty()) {
            return null;
        }
        return datos.entrySet().stream()
                .map(e -> "\"" + e.getKey() + "\": " + valor(e.getValue()))
                .collect(Collectors.joining(", ", "{ ", " }"));
    }

    private static String valor(Object v) {
        if (v == null) {
            return "null";
        }
        if (v instanceof Number || v instanceof Boolean) {
            return v.toString();
        }
        return "\"" + v.toString().replace("\"", "'") + "\"";
    }

    /** Atajo para armar los datos que se guardan en la auditoría. */
    public static Map<String, Object> datos(Object... pares) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pares.length; i += 2) {
            m.put(String.valueOf(pares[i]), pares[i + 1]);
        }
        return m;
    }
}
