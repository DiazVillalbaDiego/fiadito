package pe.upc.fiadito.iam;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.auditoria.AuditoriaService;
import pe.upc.fiadito.clientes.Cliente;
import pe.upc.fiadito.clientes.ClienteRepository;
import pe.upc.fiadito.iam.AuthDtos.*;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;
import pe.upc.fiadito.shared.Estados.EstadoUsuario;
import pe.upc.fiadito.shared.Estados.Perfil;
import pe.upc.fiadito.shared.NegocioException;
import pe.upc.fiadito.shared.Reloj;
import pe.upc.fiadito.tiendas.Tienda;
import pe.upc.fiadito.tiendas.TiendaRepository;

import java.security.SecureRandom;
import java.util.List;

/**
 * Login en dos pasos: contraseña + captcha, y luego código de 6 dígitos enviado al correo.
 */
@Service
public class AuthService {

    private static final int MAX_INTENTOS = 5;
    private static final int MINUTOS_INACTIVIDAD = 15;
    private static final String MENSAJE_LOGIN = "Correo o contraseña incorrectos";

    private final UsuarioRepository usuarios;
    private final TiendaRepository tiendas;
    private final ClienteRepository clientes;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final CaptchaService captcha;
    private final CorreoService correo;
    private final AuditoriaService auditoria;
    private final Reloj reloj;
    private final int minutosMfa;
    private final boolean mostrarCodigoDev;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UsuarioRepository usuarios, TiendaRepository tiendas, ClienteRepository clientes,
                       PasswordEncoder encoder, JwtService jwt, CaptchaService captcha, CorreoService correo,
                       AuditoriaService auditoria, Reloj reloj,
                       @Value("${app.mfa.minutos}") int minutosMfa,
                       @Value("${app.mfa.mostrar-codigo-dev}") boolean mostrarCodigoDev) {
        this.usuarios = usuarios;
        this.tiendas = tiendas;
        this.clientes = clientes;
        this.encoder = encoder;
        this.jwt = jwt;
        this.captcha = captcha;
        this.correo = correo;
        this.auditoria = auditoria;
        this.reloj = reloj;
        this.minutosMfa = minutosMfa;
        this.mostrarCodigoDev = mostrarCodigoDev;
    }

    public CaptchaService.Captcha captcha() {
        return captcha.nuevo();
    }

    @Transactional(noRollbackFor = NegocioException.class)
    public LoginPaso1 login(LoginRequest req) {
        captcha.validar(req.captchaToken(), req.captchaRespuesta());
        Usuario u = usuarios.findByCorreoIgnoreCase(req.correo().trim())
                .orElseThrow(() -> new NegocioException(MENSAJE_LOGIN));

        if (u.getEstado() == EstadoUsuario.BLOQUEADO) {
            throw new NegocioException("Tu cuenta está bloqueada por " + MAX_INTENTOS
                    + " intentos fallidos. Pide al administrador que la desbloquee.");
        }
        if (u.getEstado() == EstadoUsuario.BAJA) {
            throw new NegocioException("Tu cuenta está dada de baja");
        }
        if (!encoder.matches(req.clave(), u.getClaveHash())) {
            u.setIntentosFallidos((short) (u.getIntentosFallidos() + 1));
            if (u.getIntentosFallidos() >= MAX_INTENTOS) {
                u.setEstado(EstadoUsuario.BLOQUEADO);
            }
            usuarios.save(u);
            auditoria.registrarComo(u.getId(), u.getCorreo(), null, "LOGIN_FALLIDO", "USUARIO", u.getId(),
                    null, AuditoriaService.datos("intentos", u.getIntentosFallidos()));
            int quedan = MAX_INTENTOS - u.getIntentosFallidos();
            throw new NegocioException(quedan > 0
                    ? MENSAJE_LOGIN + ". Te quedan " + quedan + " intentos."
                    : "Tu cuenta se bloqueó por " + MAX_INTENTOS + " intentos fallidos.");
        }
        validarTiendaActiva(u);

        u.setIntentosFallidos((short) 0);
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        u.setMfaCodigo(codigo);
        u.setMfaExpira(reloj.ahora().plusMinutes(minutosMfa));
        usuarios.save(u);
        correo.enviar(u.getCorreo(), "Fiadito: tu código de verificación",
                "Tu código es " + codigo + ". Vence en " + minutosMfa + " minutos.");
        return new LoginPaso1(u.getCorreo(), enmascarar(u.getCorreo()), minutosMfa, mostrarCodigoDev ? codigo : null);
    }

    @Transactional
    public LoginPaso1 reenviar(ReenviarRequest req) {
        Usuario u = usuarios.findByCorreoIgnoreCase(req.correo())
                .orElseThrow(() -> new NegocioException("Vuelve a iniciar sesión"));
        if (u.getMfaCodigo() == null) {
            throw new NegocioException("Vuelve a iniciar sesión");
        }
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        u.setMfaCodigo(codigo);
        u.setMfaExpira(reloj.ahora().plusMinutes(minutosMfa));
        correo.enviar(u.getCorreo(), "Fiadito: tu nuevo código de verificación",
                "Tu código es " + codigo + ". Vence en " + minutosMfa + " minutos.");
        return new LoginPaso1(u.getCorreo(), enmascarar(u.getCorreo()), minutosMfa, mostrarCodigoDev ? codigo : null);
    }

    @Transactional
    public Sesion verificar(VerificarRequest req) {
        Usuario u = usuarios.findByCorreoIgnoreCase(req.correo())
                .orElseThrow(() -> new NegocioException("Vuelve a iniciar sesión"));
        if (u.getMfaCodigo() == null || u.getMfaExpira() == null || u.getMfaExpira().isBefore(reloj.ahora())) {
            throw new NegocioException("El código venció. Pide uno nuevo.");
        }
        if (!u.getMfaCodigo().equals(req.codigo().trim())) {
            throw new NegocioException("El código no es correcto");
        }
        u.setMfaCodigo(null);
        u.setMfaExpira(null);

        Long idTienda = null;
        String nombreTienda = null;
        if (u.getPerfil() == Perfil.ADMIN_NEGOCIO) {
            Tienda t = tiendas.findFirstByAdminUsuarioId(u.getId())
                    .orElseThrow(() -> new NegocioException("Tu usuario no tiene una tienda asignada"));
            idTienda = t.getId();
            nombreTienda = t.getNombre();
        } else if (u.getPerfil() == Perfil.CLIENTE) {
            List<Cliente> cs = clientes.findByUsuarioIdAndEstado(u.getId(), EstadoRegistro.ACTIVO);
            if (cs.isEmpty()) {
                throw new NegocioException("No tienes una cuenta activa en ninguna tienda");
            }
            idTienda = cs.get(0).getTienda().getId();
            nombreTienda = cs.get(0).getTienda().getNombre();
        }
        UsuarioAutenticado ua = new UsuarioAutenticado(u.getId(), u.getCorreo(), u.getPerfil(), idTienda);
        auditoria.registrarComo(u.getId(), u.getCorreo(), idTienda, "LOGIN", "USUARIO", u.getId(), null, null);
        return new Sesion(jwt.generar(ua), u.getPerfil().name(), u.getNombre(), u.getCorreo(),
                idTienda, nombreTienda, MINUTOS_INACTIVIDAD);
    }

    @Transactional
    public void cambiarClave(CambiarClaveRequest req) {
        UsuarioAutenticado ua = UsuarioActual.get();
        Usuario u = usuarios.findById(ua.id()).orElseThrow(() -> new NegocioException("Usuario no encontrado"));
        if (!encoder.matches(req.actual(), u.getClaveHash())) {
            throw new NegocioException("La contraseña actual no es correcta");
        }
        PoliticaClave.validar(req.nueva());
        u.setClaveHash(encoder.encode(req.nueva()));
        auditoria.registrar("CAMBIO_CLAVE", "USUARIO", u.getId(), null, null);
    }

    public void logout() {
        UsuarioAutenticado u = UsuarioActual.get();
        if (u != null) {
            auditoria.registrar("LOGOUT", "USUARIO", u.id(), null, null);
        }
    }

    private void validarTiendaActiva(Usuario u) {
        if (u.getPerfil() == Perfil.ADMIN_NEGOCIO) {
            tiendas.findFirstByAdminUsuarioId(u.getId())
                    .filter(t -> t.getEstado() == EstadoRegistro.ACTIVO)
                    .orElseThrow(() -> new NegocioException("La tienda está dada de baja en la plataforma"));
        }
    }

    static String enmascarar(String correo) {
        int arroba = correo.indexOf('@');
        if (arroba <= 1) {
            return correo;
        }
        return correo.charAt(0) + "•••" + correo.substring(arroba);
    }
}
