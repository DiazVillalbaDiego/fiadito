package pe.upc.fiadito.estadoscuenta;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.auditoria.AuditoriaService;
import pe.upc.fiadito.clientes.Cliente;
import pe.upc.fiadito.clientes.ClienteRepository;
import pe.upc.fiadito.clientes.ClienteService;
import pe.upc.fiadito.clientes.CondicionCredito;
import pe.upc.fiadito.clientes.TextoTasa;
import pe.upc.fiadito.estadoscuenta.EstadoCuentaDtos.*;
import pe.upc.fiadito.finanzas.*;
import pe.upc.fiadito.iam.UsuarioActual;
import pe.upc.fiadito.pagos.PagoRepository;
import pe.upc.fiadito.shared.Estados;
import pe.upc.fiadito.shared.Estados.*;
import pe.upc.fiadito.shared.NegocioException;
import pe.upc.fiadito.shared.NoEncontradoException;
import pe.upc.fiadito.shared.Reloj;
import pe.upc.fiadito.ventas.Cuota;
import pe.upc.fiadito.ventas.CuotaRepository;
import pe.upc.fiadito.ventas.Venta;
import pe.upc.fiadito.ventas.VentaRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Genera en la fecha de corte el listado de pago de cada cliente: compras a fin de mes con su interés
 * y las cuotas que vencen en la fecha de pago.
 */
@Service
public class EstadoCuentaService {

    private static final Logger log = LoggerFactory.getLogger(EstadoCuentaService.class);

    private final EstadoCuentaRepository estados;
    private final ClienteRepository clientes;
    private final ClienteService clienteService;
    private final VentaRepository ventas;
    private final CuotaRepository cuotas;
    private final PagoRepository pagos;
    private final AuditoriaService auditoria;
    private final Reloj reloj;

    public EstadoCuentaService(EstadoCuentaRepository estados, ClienteRepository clientes, ClienteService clienteService,
                               VentaRepository ventas, CuotaRepository cuotas, PagoRepository pagos,
                               AuditoriaService auditoria, Reloj reloj) {
        this.estados = estados;
        this.clientes = clientes;
        this.clienteService = clienteService;
        this.ventas = ventas;
        this.cuotas = cuotas;
        this.pagos = pagos;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    /** ¿La fecha indicada es el día de corte del cliente en ese mes? */
    public static boolean esDiaDeCorte(Cliente c, LocalDate fecha) {
        return Fechas.diaDelMes(YearMonth.from(fecha), c.getCondicion().getDiaCorte()).equals(fecha);
    }

    /** Genera el estado de cuenta de un cliente para una fecha de corte; devuelve null si no hay nada que cobrar. */
    @Transactional
    public EstadoCuenta generar(Cliente c, LocalDate fechaCorte) {
        if (estados.existsByClienteIdAndFechaCorte(c.getId(), fechaCorte)) {
            return null;
        }
        CondicionCredito cc = c.getCondicion();
        Fechas.Ciclo ciclo = Fechas.cicloConCorte(fechaCorte, cc.getDiaPago());
        List<Venta> compras = ventas.findByClienteIdAndModalidadAndFechaCorteAndEstadoOrderByFechaHoraAsc(
                c.getId(), Modalidad.FIN_MES, fechaCorte, EstadoVenta.PENDIENTE);
        List<Cuota> cuotasMes = cuotas.findByVentaClienteIdAndFechaVencAndEstado(c.getId(), ciclo.fechaPago(), EstadoCuota.PENDIENTE);
        if (compras.isEmpty() && cuotasMes.isEmpty()) {
            return null;
        }

        BigDecimal capital = BigDecimal.ZERO;
        BigDecimal interes = BigDecimal.ZERO;
        EstadoCuenta e = new EstadoCuenta();
        e.setCliente(c);
        e.setFechaCorte(fechaCorte);
        e.setFechaPago(ciclo.fechaPago());
        e.setTed(Redondeo.tasa(Tasas.diaria(cc.tasa())));
        e.setTedMor(Redondeo.tasa(Tasas.diaria(cc.tasaMoratoria())));
        e.setGeneradoEn(reloj.ahora());
        e.setCapital(BigDecimal.ZERO);
        e.setInteresComp(BigDecimal.ZERO);
        e.setTotal(BigDecimal.ZERO);
        e = estados.save(e);

        for (Venta v : compras) {
            BigDecimal i = InteresFinDeMes.interes(v.capitalPendiente(), v.getTed().doubleValue(),
                    v.fechaInicioInteres(), v.getFechaPago());
            v.setInteres(i);
            v.setEstadoCuenta(e);
            v.setEstado(EstadoVenta.EN_ESTADO);
            capital = capital.add(v.capitalPendiente());
            interes = interes.add(i);
        }
        for (Cuota q : cuotasMes) {
            q.setEstadoCuenta(e);
            q.setEstado(EstadoCuota.EN_ESTADO);
            capital = capital.add(q.getAmortizacion());
            interes = interes.add(q.getInteres());
        }
        e.setCapital(Redondeo.monto(capital));
        e.setInteresComp(Redondeo.monto(interes));
        e.setTotal(Redondeo.monto(capital.add(interes)));
        auditoria.registrar("GENERAR_ESTADO_CUENTA", "ESTADO_CUENTA", e.getId(), null,
                AuditoriaService.datos("cliente", c.getDni(), "corte", fechaCorte, "pago", e.getFechaPago(),
                        "capital", e.getCapital(), "interes", e.getInteresComp(), "total", e.getTotal()));
        return e;
    }

    /** Genera los estados de cuenta de la tienda del usuario para una fecha de corte. */
    @Transactional
    public List<EstadoResumen> generarEnMiTienda(GenerarRequest req) {
        LocalDate fecha = req.fechaCorte() == null ? reloj.hoy() : req.fechaCorte();
        if (fecha.isAfter(reloj.hoy())) {
            throw new NegocioException("No se puede generar un estado de cuenta con fecha de corte futura");
        }
        List<Cliente> lista = req.idCliente() != null
                ? List.of(clienteService.clienteDeMiTienda(req.idCliente()))
                : clientes.findByTiendaIdAndEstado(UsuarioActual.idTienda(), EstadoRegistro.ACTIVO);
        List<EstadoResumen> generados = new ArrayList<>();
        for (Cliente c : lista) {
            if (!esDiaDeCorte(c, fecha)) {
                if (req.idCliente() != null) {
                    throw new NegocioException("El " + fecha + " no es el día de corte de " + c.getNombres()
                            + " (su corte es el día " + c.getCondicion().getDiaCorte() + ")");
                }
                continue;
            }
            if (fecha.equals(reloj.hoy()) && reloj.ahora().toLocalTime().isBefore(c.getCondicion().getHoraCorte())) {
                if (req.idCliente() != null) {
                    throw new NegocioException("El corte de hoy se cierra a las " + c.getCondicion().getHoraCorte()
                            + "; el estado de cuenta se genera después de esa hora");
                }
                continue;
            }
            EstadoCuenta e = generar(c, fecha);
            if (e != null) {
                generados.add(resumen(e, reloj.hoy()));
            }
        }
        return generados;
    }

    /** Lo usa la tarea diaria: genera todos los estados cuyo corte fue la fecha indicada. */
    @Transactional
    public int generarTodos(LocalDate fechaCorte) {
        int total = 0;
        for (Cliente c : clientes.findAll()) {
            if (c.getEstado() == EstadoRegistro.ACTIVO && esDiaDeCorte(c, fechaCorte) && generar(c, fechaCorte) != null) {
                total++;
            }
        }
        log.info("Estados de cuenta generados para el corte {}: {}", fechaCorte, total);
        return total;
    }

    @Transactional(readOnly = true)
    public Tablero tablero(LocalDate hoy) {
        LocalDate fecha = hoy == null ? reloj.hoy() : hoy;
        List<EstadoResumen> lista = estados.findByClienteTiendaIdOrderByFechaPagoDescIdDesc(UsuarioActual.idTienda())
                .stream().map(e -> resumen(e, fecha)).toList();
        BigDecimal porCobrar = BigDecimal.ZERO, pagado = BigDecimal.ZERO, vencido = BigDecimal.ZERO;
        int pendientes = 0, pagados = 0, vencidos = 0;
        for (EstadoResumen r : lista) {
            switch (r.situacion()) {
                case "PAGADO" -> { pagados++; pagado = pagado.add(r.total()); }
                case "VENCIDO" -> { vencidos++; vencido = vencido.add(r.total()); }
                default -> { pendientes++; porCobrar = porCobrar.add(r.total()); }
            }
        }
        return new Tablero(lista.size(), porCobrar, pendientes, pagados, pagado, vencidos, vencido, lista);
    }

    public static EstadoResumen resumen(EstadoCuenta e, LocalDate hoy) {
        String situacion;
        int dias = 0;
        if (e.getEstado() == Estados.EstadoCuenta.PAGADO) {
            situacion = "PAGADO";
        } else if (hoy.isAfter(e.getFechaPago())) {
            situacion = "VENCIDO";
            dias = Fechas.dias360(e.getFechaPago(), hoy);
        } else {
            situacion = "PENDIENTE";
        }
        return new EstadoResumen(e.getId(), e.getCliente().getId(), e.getCliente().getNombres(), e.getFechaCorte(),
                e.getFechaPago(), e.getCapital(), e.getInteresComp(), e.getTotal(), e.getEstado().name(), situacion, dias);
    }

    @Transactional(readOnly = true)
    public EstadoDetalle detalle(Long id) {
        EstadoCuenta e = estados.findByIdAndClienteTiendaId(id, UsuarioActual.idTienda())
                .orElseThrow(() -> new NoEncontradoException("El estado de cuenta no existe"));
        return detalleDe(e);
    }

    public EstadoDetalle detalleDe(EstadoCuenta e) {
        Cliente c = e.getCliente();
        CondicionCredito cc = c.getCondicion();
        List<CompraEstado> compras = ventas.findByEstadoCuentaIdOrderByFechaHoraAsc(e.getId()).stream()
                .map(v -> compra(v, v.getInteres())).toList();
        List<CuotaEstado> qs = cuotas.findByEstadoCuentaIdOrderByFechaVencAsc(e.getId()).stream()
                .map(q -> new CuotaEstado(q.getVenta().getId(), q.getVenta().descripcion(), q.getNumero(),
                        q.getVenta().getNCuotas(), q.getFechaVenc(), q.getInteres(), q.getAmortizacion(), q.getMonto()))
                .toList();
        BigDecimal totalCuotas = qs.stream().map(CuotaEstado::monto).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<CompraEstado> siguiente = ventas.findByClienteIdAndModalidadOrderByFechaHoraDesc(c.getId(), Modalidad.FIN_MES)
                .stream().filter(v -> v.getEstado() == EstadoVenta.PENDIENTE && v.getFechaCorte().isAfter(e.getFechaCorte()))
                .map(v -> compra(v, null)).toList();
        PagoEstado pago = pagos.findByEstadoCuentaId(e.getId()).map(p -> new PagoEstado(p.getId(), p.getFechaReal(),
                p.getDiasMora(), p.getIntCompMora(), p.getIntMoratorio(), p.getTotal(), p.getImputadoMora(),
                p.getImputadoInteres(), p.getImputadoCapital(), p.getTcea())).orElse(null);
        return new EstadoDetalle(e.getId(), c.getId(), c.getNombres(), cc.getMoneda().name(), e.getFechaCorte(),
                cc.getHoraCorte(), e.getFechaPago(), TextoTasa.de(cc.tasa()),
                "TEA " + TextoTasa.porcentaje(Tasas.anual(cc.tasa())), TextoTasa.de(cc.tasaMoratoria()),
                e.getCapital(), e.getInteresComp(), e.getTotal(), Redondeo.monto(totalCuotas), e.getEstado().name(),
                compras, qs, siguiente, pago);
    }

    private static CompraEstado compra(Venta v, BigDecimal interes) {
        int dias = Math.max(0, Fechas.dias360(v.fechaInicioInteres(), v.getFechaPago()));
        BigDecimal subtotal = interes == null ? v.capitalPendiente() : v.capitalPendiente().add(interes);
        return new CompraEstado(v.getId(), v.getFechaHora(), v.descripcion(), v.capitalPendiente(), dias, interes, subtotal);
    }
}
