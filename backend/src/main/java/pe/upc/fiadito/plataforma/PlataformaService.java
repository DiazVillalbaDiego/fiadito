package pe.upc.fiadito.plataforma;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.auditoria.Auditoria;
import pe.upc.fiadito.auditoria.AuditoriaRepository;
import pe.upc.fiadito.auditoria.AuditoriaService;
import pe.upc.fiadito.iam.CorreoService;
import pe.upc.fiadito.iam.PoliticaClave;
import pe.upc.fiadito.iam.Usuario;
import pe.upc.fiadito.iam.UsuarioRepository;
import pe.upc.fiadito.plataforma.PlataformaDtos.*;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;
import pe.upc.fiadito.shared.Estados.EstadoUsuario;
import pe.upc.fiadito.shared.Estados.Perfil;
import pe.upc.fiadito.shared.NegocioException;
import pe.upc.fiadito.shared.NoEncontradoException;
import pe.upc.fiadito.shared.Reloj;
import pe.upc.fiadito.tiendas.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Alta y baja de tiendas, rubros, tasa máxima del BCRP, usuarios bloqueados y auditoría.
 */
@Service
public class PlataformaService {

    private static final BigDecimal FACTOR_MORATORIA = new BigDecimal("0.15");

    private final TiendaRepository tiendas;
    private final ConfigTiendaRepository configs;
    private final ZonaInfluenciaRepository zonas;
    private final RubroRepository rubros;
    private final ParametroGlobalRepository parametros;
    private final UsuarioRepository usuarios;
    private final AuditoriaRepository auditorias;
    private final AuditoriaService auditoria;
    private final PasswordEncoder encoder;
    private final CorreoService correo;
    private final Reloj reloj;

    public PlataformaService(TiendaRepository tiendas, ConfigTiendaRepository configs, ZonaInfluenciaRepository zonas,
                             RubroRepository rubros, ParametroGlobalRepository parametros, UsuarioRepository usuarios,
                             AuditoriaRepository auditorias, AuditoriaService auditoria, PasswordEncoder encoder,
                             CorreoService correo, Reloj reloj) {
        this.tiendas = tiendas;
        this.configs = configs;
        this.zonas = zonas;
        this.rubros = rubros;
        this.parametros = parametros;
        this.usuarios = usuarios;
        this.auditorias = auditorias;
        this.auditoria = auditoria;
        this.encoder = encoder;
        this.correo = correo;
        this.reloj = reloj;
    }

    // ---------- Tiendas ----------

    @Transactional(readOnly = true)
    public List<TiendaResumen> listarTiendas() {
        return tiendas.findAllByOrderByNombreAsc().stream().map(this::resumen).toList();
    }

    @Transactional
    public TiendaCreada crearTienda(TiendaRequest req) {
        if (tiendas.existsByRuc(req.ruc())) {
            throw new NegocioException("Ya existe una tienda con el RUC " + req.ruc());
        }
        if (usuarios.existsByCorreoIgnoreCase(req.adminCorreo())) {
            throw new NegocioException("El correo " + req.adminCorreo() + " ya tiene una cuenta");
        }
        Rubro rubro = rubroActivo(req.idRubro());
        String claveTemporal = PoliticaClave.temporal();
        Usuario admin = usuarios.save(new Usuario(req.adminCorreo().trim().toLowerCase(), req.adminNombre().trim(),
                encoder.encode(claveTemporal), Perfil.ADMIN_NEGOCIO));

        Tienda t = new Tienda();
        t.setRuc(req.ruc());
        t.setNombre(req.nombre().trim());
        t.setRubro(rubro);
        t.setDireccion(req.direccion().trim());
        t.setAdminUsuario(admin);
        t = tiendas.save(t);

        ConfigTienda c = new ConfigTienda();
        c.setTienda(t);
        configs.save(c);
        guardarZonas(t, req.distritos());

        correo.enviar(admin.getCorreo(), "Bienvenido a Fiadito",
                "Tu tienda " + t.getNombre() + " ya está registrada. Tu contraseña temporal es " + claveTemporal
                        + ". Cámbiala en tu primer ingreso.");
        auditoria.registrar("ALTA_TIENDA", "TIENDA", t.getId(), null,
                AuditoriaService.datos("ruc", t.getRuc(), "nombre", t.getNombre(), "admin", admin.getCorreo()));
        return new TiendaCreada(t.getId(), admin.getCorreo(), claveTemporal);
    }

    @Transactional
    public TiendaResumen editarTienda(Long id, TiendaRequest req) {
        Tienda t = tiendas.findById(id).orElseThrow(() -> new NoEncontradoException("La tienda no existe"));
        var antes = AuditoriaService.datos("nombre", t.getNombre(), "direccion", t.getDireccion(), "rubro", t.getRubro().getNombre());
        if (!t.getRuc().equals(req.ruc()) && tiendas.existsByRuc(req.ruc())) {
            throw new NegocioException("Ya existe una tienda con el RUC " + req.ruc());
        }
        t.setRuc(req.ruc());
        t.setNombre(req.nombre().trim());
        t.setRubro(rubroActivo(req.idRubro()));
        t.setDireccion(req.direccion().trim());
        t.getAdminUsuario().setNombre(req.adminNombre().trim());
        zonas.deleteAll(zonas.findByTiendaIdOrderByDistritoAsc(id));
        zonas.flush();
        guardarZonas(t, req.distritos());
        auditoria.registrar("EDITAR_TIENDA", "TIENDA", id, antes,
                AuditoriaService.datos("nombre", t.getNombre(), "direccion", t.getDireccion(), "rubro", t.getRubro().getNombre()));
        return resumen(t);
    }

    @Transactional
    public TiendaResumen cambiarEstadoTienda(Long id, String estado) {
        Tienda t = tiendas.findById(id).orElseThrow(() -> new NoEncontradoException("La tienda no existe"));
        EstadoRegistro nuevo = EstadoRegistro.valueOf(estado);
        EstadoRegistro anterior = t.getEstado();
        t.setEstado(nuevo);
        t.getAdminUsuario().setEstado(nuevo == EstadoRegistro.ACTIVO ? EstadoUsuario.ACTIVO : EstadoUsuario.BAJA);
        auditoria.registrar(nuevo == EstadoRegistro.BAJA ? "BAJA_TIENDA" : "REACTIVAR_TIENDA", "TIENDA", id,
                AuditoriaService.datos("estado", anterior), AuditoriaService.datos("estado", nuevo));
        return resumen(t);
    }

    private void guardarZonas(Tienda t, List<String> distritos) {
        if (distritos == null) {
            return;
        }
        distritos.stream().map(String::trim).filter(d -> !d.isEmpty()).distinct()
                .forEach(d -> zonas.save(new ZonaInfluencia(t, d)));
    }

    private TiendaResumen resumen(Tienda t) {
        List<String> zs = zonas.findByTiendaIdOrderByDistritoAsc(t.getId()).stream().map(ZonaInfluencia::getDistrito).toList();
        return new TiendaResumen(t.getId(), t.getRuc(), t.getNombre(), t.getRubro().getId(), t.getRubro().getNombre(),
                t.getDireccion(), zs, t.getAdminUsuario().getNombre(), t.getAdminUsuario().getCorreo(), t.getEstado().name());
    }

    // ---------- Rubros ----------

    @Transactional(readOnly = true)
    public List<RubroResumen> listarRubros() {
        return rubros.findAll().stream()
                .map(r -> new RubroResumen(r.getId(), r.getNombre(), r.getUnidadSugerida(),
                        tiendas.countByRubroIdAndEstado(r.getId(), EstadoRegistro.ACTIVO), r.getEstado().name()))
                .toList();
    }

    @Transactional
    public RubroResumen crearRubro(RubroRequest req) {
        if (rubros.existsByNombreIgnoreCase(req.nombre().trim())) {
            throw new NegocioException("El rubro ya existe");
        }
        Rubro r = rubros.save(new Rubro(req.nombre().trim(), req.unidadSugerida()));
        auditoria.registrar("ALTA_RUBRO", "RUBRO", r.getId(), null, AuditoriaService.datos("nombre", r.getNombre()));
        return new RubroResumen(r.getId(), r.getNombre(), r.getUnidadSugerida(), 0, r.getEstado().name());
    }

    @Transactional
    public void cambiarEstadoRubro(Long id, String estado) {
        Rubro r = rubros.findById(id).orElseThrow(() -> new NoEncontradoException("El rubro no existe"));
        EstadoRegistro nuevo = EstadoRegistro.valueOf(estado);
        if (nuevo == EstadoRegistro.BAJA && tiendas.countByRubroIdAndEstado(id, EstadoRegistro.ACTIVO) > 0) {
            throw new NegocioException("Un rubro solo se puede dar de baja si no tiene tiendas activas");
        }
        r.setEstado(nuevo);
        auditoria.registrar("ESTADO_RUBRO", "RUBRO", id, null, AuditoriaService.datos("estado", nuevo));
    }

    private Rubro rubroActivo(Long id) {
        Rubro r = rubros.findById(id).orElseThrow(() -> new NoEncontradoException("El rubro no existe"));
        if (r.getEstado() != EstadoRegistro.ACTIVO) {
            throw new NegocioException("El rubro está dado de baja");
        }
        return r;
    }

    // ---------- Tasa máxima BCRP ----------

    @Transactional(readOnly = true)
    public List<ParametroResponse> listarParametros() {
        var hoy = reloj.hoy();
        return parametros.findAllByOrderByVigenciaDesdeDesc().stream().map(p -> respuesta(p, hoy)).toList();
    }

    @Transactional
    public ParametroResponse crearParametro(ParametroRequest req) {
        if (!req.vigenciaHasta().isAfter(req.vigenciaDesde())) {
            throw new NegocioException("El fin de la vigencia debe ser posterior al inicio");
        }
        ParametroGlobal p = new ParametroGlobal();
        p.setTasaMaxPen(req.tasaMaxPen());
        p.setTasaMaxUsd(req.tasaMaxUsd());
        p.setFactorMoratoria(FACTOR_MORATORIA);
        p.setVigenciaDesde(req.vigenciaDesde());
        p.setVigenciaHasta(req.vigenciaHasta());
        p.setFuente(req.fuente());
        p = parametros.save(p);
        auditoria.registrar("ALTA_TASA_MAXIMA", "PARAMETRO_GLOBAL", p.getId(), null,
                AuditoriaService.datos("tasa_max_pen", p.getTasaMaxPen(), "tasa_max_usd", p.getTasaMaxUsd(),
                        "desde", p.getVigenciaDesde(), "hasta", p.getVigenciaHasta()));
        return respuesta(p, reloj.hoy());
    }

    public static ParametroResponse respuesta(ParametroGlobal p, java.time.LocalDate hoy) {
        boolean vigente = !hoy.isBefore(p.getVigenciaDesde()) && !hoy.isAfter(p.getVigenciaHasta());
        return new ParametroResponse(p.getId(), p.getTasaMaxPen(), p.getTasaMaxUsd(), p.getFactorMoratoria(),
                p.getTasaMaxPen().multiply(p.getFactorMoratoria()), p.getTasaMaxUsd().multiply(p.getFactorMoratoria()),
                p.getVigenciaDesde(), p.getVigenciaHasta(), p.getFuente(), vigente);
    }

    // ---------- Usuarios bloqueados ----------

    @Transactional(readOnly = true)
    public List<UsuarioBloqueado> bloqueados() {
        return usuarios.findAll().stream().filter(u -> u.getEstado() == EstadoUsuario.BLOQUEADO)
                .map(u -> new UsuarioBloqueado(u.getId(), u.getCorreo(), u.getNombre(), u.getPerfil().name())).toList();
    }

    @Transactional
    public void desbloquear(Long id) {
        Usuario u = usuarios.findById(id).orElseThrow(() -> new NoEncontradoException("El usuario no existe"));
        u.setEstado(EstadoUsuario.ACTIVO);
        u.setIntentosFallidos((short) 0);
        auditoria.registrar("DESBLOQUEO", "USUARIO", id, AuditoriaService.datos("estado", "BLOQUEADO"),
                AuditoriaService.datos("estado", "ACTIVO"));
    }

    // ---------- Auditoría y resumen ----------

    @Transactional(readOnly = true)
    public Pagina<AuditoriaFila> auditoria(String operacion, int pagina) {
        var pageable = PageRequest.of(Math.max(pagina, 0), 20);
        var page = (operacion == null || operacion.isBlank())
                ? auditorias.findAllByOrderByFechaHoraDesc(pageable)
                : auditorias.findByOperacionOrderByFechaHoraDesc(operacion, pageable);
        return new Pagina<>(page.getContent().stream().map(this::fila).toList(), page.getNumber(),
                page.getTotalPages(), page.getTotalElements());
    }

    private AuditoriaFila fila(Auditoria a) {
        return new AuditoriaFila(a.getId(), a.getFechaHora(), a.getUsuario(), a.getOperacion(), a.getTabla(),
                a.getIdRegistro(), a.getIp(), a.getValorAnterior(), a.getValorNuevo());
    }

    @Transactional(readOnly = true)
    public Resumen resumenPlataforma() {
        var hoy = reloj.hoy();
        ParametroResponse vigente = parametros
                .findFirstByVigenciaDesdeLessThanEqualAndVigenciaHastaGreaterThanEqualOrderByVigenciaDesdeDesc(hoy, hoy)
                .map(p -> respuesta(p, hoy)).orElse(null);
        return new Resumen(tiendas.countByEstado(EstadoRegistro.ACTIVO), tiendas.count(), rubros.count(), vigente);
    }
}
