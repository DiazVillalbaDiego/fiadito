package pe.upc.fiadito.clientes;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.auditoria.AuditoriaService;
import pe.upc.fiadito.clientes.ClienteDtos.*;
import pe.upc.fiadito.estadoscuenta.EstadoCuenta;
import pe.upc.fiadito.estadoscuenta.EstadoCuentaRepository;
import pe.upc.fiadito.finanzas.Fechas;
import pe.upc.fiadito.finanzas.TasaPactada;
import pe.upc.fiadito.finanzas.Tasas;
import pe.upc.fiadito.iam.CorreoService;
import pe.upc.fiadito.iam.PoliticaClave;
import pe.upc.fiadito.iam.Usuario;
import pe.upc.fiadito.iam.UsuarioActual;
import pe.upc.fiadito.iam.UsuarioRepository;
import pe.upc.fiadito.pagos.PagoRepository;
import pe.upc.fiadito.plataforma.ParametroGlobal;
import pe.upc.fiadito.plataforma.ParametroService;
import pe.upc.fiadito.shared.Estados;
import pe.upc.fiadito.shared.Estados.*;
import pe.upc.fiadito.shared.NegocioException;
import pe.upc.fiadito.shared.NoEncontradoException;
import pe.upc.fiadito.shared.Reloj;
import pe.upc.fiadito.tiendas.Tienda;
import pe.upc.fiadito.tiendas.TiendaRepository;
import pe.upc.fiadito.tiendas.ZonaInfluenciaRepository;
import pe.upc.fiadito.ventas.VentaDtos.VentaFila;
import pe.upc.fiadito.ventas.VentaRepository;
import pe.upc.fiadito.ventas.VentaService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Alta, edición y consulta de clientes con sus condiciones de crédito.
 */
@Service
public class ClienteService {

    private final ClienteRepository clientes;
    private final TiendaRepository tiendas;
    private final ZonaInfluenciaRepository zonas;
    private final UsuarioRepository usuarios;
    private final VentaRepository ventas;
    private final EstadoCuentaRepository estados;
    private final PagoRepository pagos;
    private final ParametroService parametros;
    private final AuditoriaService auditoria;
    private final PasswordEncoder encoder;
    private final CorreoService correo;
    private final Reloj reloj;

    public ClienteService(ClienteRepository clientes, TiendaRepository tiendas, ZonaInfluenciaRepository zonas,
                          UsuarioRepository usuarios, VentaRepository ventas, EstadoCuentaRepository estados,
                          PagoRepository pagos, ParametroService parametros, AuditoriaService auditoria,
                          PasswordEncoder encoder, CorreoService correo, Reloj reloj) {
        this.clientes = clientes;
        this.tiendas = tiendas;
        this.zonas = zonas;
        this.usuarios = usuarios;
        this.ventas = ventas;
        this.estados = estados;
        this.pagos = pagos;
        this.parametros = parametros;
        this.auditoria = auditoria;
        this.encoder = encoder;
        this.correo = correo;
        this.reloj = reloj;
    }

    /** Situación de pago de un cliente a una fecha. */
    public record Situacion(String codigo, int diasMora, EstadoCuenta proximo) {
    }

    public Cliente clienteDeMiTienda(Long id) {
        return clientes.findByIdAndTiendaId(id, UsuarioActual.idTienda())
                .orElseThrow(() -> new NoEncontradoException("El cliente no existe"));
    }

    public BigDecimal deuda(Long idCliente) {
        return ventas.deudaDelCliente(idCliente, EstadoVenta.PAGADA);
    }

    public Situacion situacion(Cliente c, LocalDate hoy) {
        Optional<EstadoCuenta> pendiente = estados.findFirstByClienteIdAndEstadoOrderByFechaPagoAsc(c.getId(), Estados.EstadoCuenta.PENDIENTE);
        if (pendiente.isEmpty()) {
            return new Situacion(deuda(c.getId()).signum() > 0 ? "AL_DIA" : "SIN_DEUDA", 0, null);
        }
        EstadoCuenta e = pendiente.get();
        if (hoy.isAfter(e.getFechaPago())) {
            return new Situacion("EN_MORA", Fechas.dias360(e.getFechaPago(), hoy), e);
        }
        if (!hoy.plusDays(7).isBefore(e.getFechaPago())) {
            return new Situacion("POR_VENCER", 0, e);
        }
        return new Situacion("AL_DIA", 0, e);
    }

    @Transactional(readOnly = true)
    public List<ClienteResumen> listar(LocalDate hoy) {
        LocalDate fecha = hoy == null ? reloj.hoy() : hoy;
        return clientes.findByTiendaIdOrderByNombresAsc(UsuarioActual.idTienda()).stream().map(c -> {
            BigDecimal deuda = deuda(c.getId());
            BigDecimal limite = c.getCondicion().getLimiteCredito();
            int uso = deuda.multiply(BigDecimal.valueOf(100)).divide(limite, 0, RoundingMode.HALF_UP).intValue();
            Situacion s = situacion(c, fecha);
            return new ClienteResumen(c.getId(), c.getNombres(), c.getDni(), c.getCondicion().getMoneda().name(),
                    limite, deuda, uso, s.proximo() == null ? null : s.proximo().getFechaPago(),
                    s.proximo() == null ? null : s.proximo().getTotal(), s.codigo(), s.diasMora(), c.getEstado().name());
        }).toList();
    }

    @Transactional
    public ClienteGuardado crear(ClienteRequest req) {
        Long idTienda = UsuarioActual.idTienda();
        Tienda tienda = tiendas.findById(idTienda).orElseThrow();
        if (clientes.existsByTiendaIdAndDni(idTienda, req.dni())) {
            throw new NegocioException("Ya tienes un cliente con el DNI " + req.dni());
        }
        validar(req, idTienda);
        Cliente c = new Cliente();
        c.setTienda(tienda);
        c.setAceptaPolitica(true);
        c.setFechaConsentimiento(reloj.ahora());
        aplicarConsentimiento(c);
        aplicarDatos(c, req);
        CondicionCredito cc = new CondicionCredito();
        cc.setCliente(c);
        aplicarCondicion(cc, req);
        c.setCondicion(cc);
        c = clientes.save(c);

        String clave = null;
        if (req.crearAcceso()) {
            clave = crearAcceso(c);
        }
        auditoria.registrar("ALTA_CLIENTE", "CLIENTE", c.getId(), null, AuditoriaService.datos(
                "dni", c.getDni(), "tasa", TextoTasa.de(cc.tasa()), "limite", cc.getLimiteCredito(),
                "corte", cc.getDiaCorte(), "pago", cc.getDiaPago(), "consentimiento", c.getFechaConsentimiento(),
                "tratamiento", c.getFechaTratamiento(), "confidencialidad", c.getFechaConfidencialidad(),
                "almacenamiento", c.getFechaAlmacenamiento()));
        return new ClienteGuardado(c.getId(), c.getUsuario() == null ? null : c.getUsuario().getCorreo(), clave);
    }

    @Transactional
    public ClienteGuardado editar(Long id, ClienteRequest req) {
        Cliente c = clienteDeMiTienda(id);
        if (!c.getDni().equals(req.dni()) && clientes.existsByTiendaIdAndDni(c.getTienda().getId(), req.dni())) {
            throw new NegocioException("Ya tienes un cliente con el DNI " + req.dni());
        }
        validar(req, c.getTienda().getId());
        CondicionCredito cc = c.getCondicion();
        var antes = AuditoriaService.datos("tasa", TextoTasa.de(cc.tasa()), "limite", cc.getLimiteCredito(),
                "corte", cc.getDiaCorte(), "pago", cc.getDiaPago());
        if (req.limiteCredito().compareTo(deuda(id)) < 0) {
            throw new NegocioException("El nuevo límite no puede ser menor que la deuda actual del cliente");
        }
        aplicarConsentimiento(c);
        aplicarDatos(c, req);
        aplicarCondicion(cc, req);
        String clave = null;
        if (req.crearAcceso() && c.getUsuario() == null) {
            clave = crearAcceso(c);
        }
        auditoria.registrar("EDITAR_CLIENTE", "CLIENTE", id, antes, AuditoriaService.datos("tasa", TextoTasa.de(cc.tasa()),
                "limite", cc.getLimiteCredito(), "corte", cc.getDiaCorte(), "pago", cc.getDiaPago()));
        return new ClienteGuardado(c.getId(), c.getUsuario() == null ? null : c.getUsuario().getCorreo(), clave);
    }

    @Transactional
    public void cambiarEstado(Long id, String estado) {
        Cliente c = clienteDeMiTienda(id);
        EstadoRegistro nuevo = EstadoRegistro.valueOf(estado);
        if (nuevo == EstadoRegistro.BAJA && deuda(id).signum() > 0) {
            throw new NegocioException("No puedes dar de baja a un cliente con deuda pendiente");
        }
        c.setEstado(nuevo);
        auditoria.registrar(nuevo == EstadoRegistro.BAJA ? "BAJA_CLIENTE" : "REACTIVAR_CLIENTE", "CLIENTE", id, null,
                AuditoriaService.datos("estado", nuevo));
    }

    @Transactional(readOnly = true)
    public ClienteDetalle detalle(Long id, LocalDate hoy) {
        Cliente c = clienteDeMiTienda(id);
        return detalleDe(c, hoy == null ? reloj.hoy() : hoy);
    }

    public ClienteDetalle detalleDe(Cliente c, LocalDate hoy) {
        CondicionCredito cc = c.getCondicion();
        BigDecimal deuda = deuda(c.getId());
        Situacion s = situacion(c, hoy);
        Condicion condicion = new Condicion(cc.getTipoTasa().name(), cc.getValorTasa(), cc.getPeriodoTasa().name(),
                cc.getCapitalizacion() == null ? null : cc.getCapitalizacion().name(), cc.getTipoTasaMor().name(),
                cc.getValorTasaMor(), cc.getPeriodoTasaMor().name(),
                cc.getCapitalizacionMor() == null ? null : cc.getCapitalizacionMor().name(), cc.getMoneda().name(),
                cc.getLimiteCredito(), cc.getMaxMeses(), cc.getDiaCorte(), cc.getHoraCorte(), cc.getDiaPago(),
                TextoTasa.de(cc.tasa()), "TEA " + TextoTasa.porcentaje(Tasas.anual(cc.tasa())), TextoTasa.de(cc.tasaMoratoria()));
        List<VentaFila> compras = ventas.findByClienteIdOrderByFechaHoraDesc(c.getId()).stream()
                .map(VentaService::fila).toList();
        List<EstadoFila> ecs = estados.findByClienteIdOrderByFechaCorteDesc(c.getId()).stream()
                .map(e -> new EstadoFila(e.getId(), e.getFechaCorte(), e.getFechaPago(), e.getTotal(), e.getEstado().name())).toList();
        List<PagoFila> ps = pagos.findByEstadoCuentaClienteIdOrderByFechaRealDesc(c.getId()).stream()
                .map(p -> new PagoFila(p.getId(), p.getFechaReal(), p.getEstadoCuenta().getFechaCorte(), p.getDiasMora(), p.getTotal())).toList();
        return new ClienteDetalle(c.getId(), c.getDni(), c.getNombres(), c.getTelefono(), c.getCorreo(), c.getDireccion(),
                c.getDistrito(), c.isAceptaPolitica(), c.getFechaConsentimiento(),
                new Consentimiento(c.getFechaTratamiento(), c.getFechaConfidencialidad(), c.getFechaAlmacenamiento()),
                c.getEstado().name(),
                c.getUsuario() != null, condicion, deuda, cc.getLimiteCredito().subtract(deuda),
                s.proximo() == null ? null : s.proximo().getFechaPago(), s.proximo() == null ? null : s.proximo().getTotal(),
                s.codigo(), s.diasMora(), compras, ecs, ps);
    }

    private void validar(ClienteRequest req, Long idTienda) {
        if (!req.aceptaTratamiento() || !req.aceptaConfidencialidad() || !req.aceptaAlmacenamiento()) {
            throw new NegocioException("El cliente debe marcar las tres autorizaciones de datos personales (Ley N° 29733)");
        }
        if (req.diaPago() <= req.diaCorte()) {
            throw new NegocioException("El día de pago debe ser posterior al día de corte");
        }
        var zs = zonas.findByTiendaIdOrderByDistritoAsc(idTienda);
        if (!zs.isEmpty() && zs.stream().noneMatch(z -> z.getDistrito().equalsIgnoreCase(req.distrito().trim()))) {
            throw new NegocioException("El distrito " + req.distrito() + " no está en la zona de influencia de tu tienda");
        }
        if (req.crearAcceso() && (req.correo() == null || req.correo().isBlank())) {
            throw new NegocioException("Para darle acceso al cliente necesitas su correo");
        }
        Moneda moneda = Moneda.valueOf(req.moneda());
        ParametroGlobal p = parametros.vigente();
        BigDecimal tope = moneda == Moneda.USD ? p.getTasaMaxUsd() : p.getTasaMaxPen();
        TasaPactada tasa = tasa(req.tipoTasa(), req.valorTasa(), req.periodoTasa(), req.capitalizacion());
        TasaPactada mor = tasa(req.tipoTasaMor(), req.valorTasaMor(), req.periodoTasaMor(), req.capitalizacionMor());
        if (!Tasas.dentroDelTope(tasa, tope)) {
            throw new NegocioException("La tasa equivale a una TEA de " + TextoTasa.porcentaje(Tasas.anual(tasa))
                    + ", mayor que la tasa máxima del BCRP (" + TextoTasa.porcentaje(tope) + ")");
        }
        if (!Tasas.moratoriaDentroDelTope(mor, tope, p.getFactorMoratoria())) {
            throw new NegocioException("La tasa moratoria equivale a una TEA de " + TextoTasa.porcentaje(Tasas.anual(mor))
                    + ", mayor que el máximo moratorio (" + TextoTasa.porcentaje(tope.multiply(p.getFactorMoratoria())) + ")");
        }
    }

    private static TasaPactada tasa(String tipo, BigDecimal valor, String periodo, String capitalizacion) {
        return TasaPactada.de(tipo, valor, periodo, capitalizacion);
    }

    /** Guarda la fecha de cada autorización la primera vez que se marca (al editar se conserva la original). */
    private void aplicarConsentimiento(Cliente c) {
        var ahora = reloj.ahora();
        if (c.getFechaTratamiento() == null) {
            c.setFechaTratamiento(ahora);
        }
        if (c.getFechaConfidencialidad() == null) {
            c.setFechaConfidencialidad(ahora);
        }
        if (c.getFechaAlmacenamiento() == null) {
            c.setFechaAlmacenamiento(ahora);
        }
    }

    private void aplicarDatos(Cliente c, ClienteRequest req) {
        c.setDni(req.dni());
        c.setNombres(req.nombres().trim());
        c.setTelefono(req.telefono());
        c.setCorreo(req.correo() == null ? null : req.correo().trim().toLowerCase());
        c.setDireccion(req.direccion().trim());
        c.setDistrito(req.distrito().trim());
    }

    private void aplicarCondicion(CondicionCredito cc, ClienteRequest req) {
        TasaPactada t = tasa(req.tipoTasa(), req.valorTasa(), req.periodoTasa(), req.capitalizacion());
        TasaPactada m = tasa(req.tipoTasaMor(), req.valorTasaMor(), req.periodoTasaMor(), req.capitalizacionMor());
        cc.setTipoTasa(t.tipo());
        cc.setValorTasa(t.valor());
        cc.setPeriodoTasa(t.periodo());
        cc.setCapitalizacion(t.capitalizacion());
        cc.setTipoTasaMor(m.tipo());
        cc.setValorTasaMor(m.valor());
        cc.setPeriodoTasaMor(m.periodo());
        cc.setCapitalizacionMor(m.capitalizacion());
        cc.setMoneda(Moneda.valueOf(req.moneda()));
        cc.setLimiteCredito(req.limiteCredito().setScale(2, RoundingMode.HALF_UP));
        cc.setMaxMeses((short) req.maxMeses());
        cc.setDiaCorte((short) req.diaCorte());
        cc.setHoraCorte(req.horaCorte() == null ? LocalTime.of(23, 59) : req.horaCorte());
        cc.setDiaPago((short) req.diaPago());
    }

    private String crearAcceso(Cliente c) {
        Optional<Usuario> existente = usuarios.findByCorreoIgnoreCase(c.getCorreo());
        if (existente.isPresent()) {
            if (existente.get().getPerfil() != Perfil.CLIENTE) {
                throw new NegocioException("Ese correo ya se usa en otro tipo de cuenta");
            }
            c.setUsuario(existente.get());
            return null;
        }
        String clave = PoliticaClave.temporal();
        Usuario u = usuarios.save(new Usuario(c.getCorreo(), c.getNombres(), encoder.encode(clave), Perfil.CLIENTE));
        c.setUsuario(u);
        correo.enviar(u.getCorreo(), "Tu cuenta en Fiadito",
                c.getTienda().getNombre() + " te dio acceso para consultar tu deuda. Tu contraseña temporal es " + clave);
        return clave;
    }
}
