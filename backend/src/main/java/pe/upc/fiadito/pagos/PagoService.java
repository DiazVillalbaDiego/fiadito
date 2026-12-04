package pe.upc.fiadito.pagos;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.auditoria.AuditoriaService;
import pe.upc.fiadito.clientes.CondicionCredito;
import pe.upc.fiadito.clientes.TextoTasa;
import pe.upc.fiadito.estadoscuenta.EstadoCuenta;
import pe.upc.fiadito.estadoscuenta.EstadoCuentaRepository;
import pe.upc.fiadito.finanzas.*;
import pe.upc.fiadito.iam.UsuarioActual;
import pe.upc.fiadito.pagos.PagoDtos.*;
import pe.upc.fiadito.shared.Estados;
import pe.upc.fiadito.shared.Estados.*;
import pe.upc.fiadito.shared.NegocioException;
import pe.upc.fiadito.shared.NoEncontradoException;
import pe.upc.fiadito.shared.Reloj;
import pe.upc.fiadito.ventas.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Registra el pago total de un estado de cuenta: calcula la mora si se paga tarde y aplica la prelación.
 */
@Service
public class PagoService {

    private final PagoRepository pagos;
    private final EstadoCuentaRepository estados;
    private final VentaRepository ventas;
    private final CuotaRepository cuotas;
    private final AuditoriaService auditoria;
    private final Reloj reloj;

    public PagoService(PagoRepository pagos, EstadoCuentaRepository estados, VentaRepository ventas,
                       CuotaRepository cuotas, AuditoriaService auditoria, Reloj reloj) {
        this.pagos = pagos;
        this.estados = estados;
        this.ventas = ventas;
        this.cuotas = cuotas;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    private EstadoCuenta estadoDeMiTienda(Long id) {
        return estados.findByIdAndClienteTiendaId(id, UsuarioActual.idTienda())
                .orElseThrow(() -> new NoEncontradoException("El estado de cuenta no existe"));
    }

    @Transactional(readOnly = true)
    public PagoVista simular(SimularPagoRequest req) {
        EstadoCuenta e = estadoDeMiTienda(req.idEstadoCuenta());
        return calcular(e, req.fechaReal(), null);
    }

    @Transactional
    public PagoVista registrar(PagoRequest req) {
        EstadoCuenta e = estadoDeMiTienda(req.idEstadoCuenta());
        if (e.getEstado() == Estados.EstadoCuenta.PAGADO) {
            throw new NegocioException("Este estado de cuenta ya está pagado");
        }
        if (req.fechaReal().isAfter(reloj.hoy())) {
            throw new NegocioException("La fecha de pago no puede ser futura");
        }
        PagoVista v = calcular(e, req.fechaReal(), null);
        if (req.monto().setScale(2, RoundingMode.HALF_UP).compareTo(v.total()) != 0) {
            throw new NegocioException("No se aceptan pagos parciales: el monto debe ser exactamente S/ " + v.total());
        }
        Pago p = new Pago();
        p.setEstadoCuenta(e);
        p.setFechaReal(req.fechaReal());
        p.setDiasMora((short) v.diasMora());
        p.setIntCompMora(v.intCompMora());
        p.setIntMoratorio(v.intMoratorio());
        p.setTotal(v.total());
        p.setImputadoMora(v.imputadoMora());
        p.setImputadoInteres(v.imputadoInteres());
        p.setImputadoCapital(v.imputadoCapital());
        p.setTcea(v.tcea());
        p.setRegistradoEn(reloj.ahora());
        p = pagos.save(p);

        e.setEstado(Estados.EstadoCuenta.PAGADO);
        for (Venta venta : ventas.findByEstadoCuentaIdOrderByFechaHoraAsc(e.getId())) {
            venta.setEstado(EstadoVenta.PAGADA);
        }
        for (Cuota q : cuotas.findByEstadoCuentaIdOrderByFechaVencAsc(e.getId())) {
            q.setEstado(EstadoCuota.PAGADA);
            Venta venta = q.getVenta();
            boolean todasPagadas = venta.getCuotas().stream().allMatch(x -> x.getEstado() == EstadoCuota.PAGADA);
            if (todasPagadas) {
                venta.setEstado(EstadoVenta.PAGADA);
            }
        }
        auditoria.registrar("PAGO", "PAGO", p.getId(), AuditoriaService.datos("estado_cuenta", "PENDIENTE"),
                AuditoriaService.datos("estado_cuenta", e.getId(), "fecha_real", p.getFechaReal(),
                        "dias_mora", p.getDiasMora(), "total", p.getTotal(), "imputado_mora", p.getImputadoMora(),
                        "imputado_interes", p.getImputadoInteres(), "imputado_capital", p.getImputadoCapital()));
        return calcular(e, req.fechaReal(), p.getId());
    }

    /** Calcula deuda, mora, total e imputación de un estado de cuenta a una fecha de pago. */
    PagoVista calcular(EstadoCuenta e, LocalDate fechaReal, Long idPago) {
        if (fechaReal.isBefore(e.getFechaCorte())) {
            throw new NegocioException("La fecha de pago no puede ser anterior a la fecha de corte (" + e.getFechaCorte() + ")");
        }
        CondicionCredito cc = e.getCliente().getCondicion();
        Mora.Resultado m = Mora.calcular(e.getTotal(), e.getTed().doubleValue(), e.getTedMor().doubleValue(),
                e.getFechaPago(), fechaReal);
        BigDecimal interes = e.getInteresComp().add(m.interesCompensatorio());
        Mora.Imputacion imp = Mora.imputar(m.total(), m.interesMoratorio(), interes, e.getCapital());
        BigDecimal tcea = tceaDelCiclo(e, fechaReal, m.total());
        return new PagoVista(e.getId(), e.getCliente().getNombres(), e.getFechaCorte(), e.getFechaPago(), fechaReal,
                TextoTasa.de(cc.tasa()), TextoTasa.de(cc.tasaMoratoria()), e.getCapital(), e.getInteresComp(),
                e.getTotal(), m.diasMora(), m.interesCompensatorio(), m.interesMoratorio(), m.total(),
                imp.mora(), imp.interes(), imp.capital(), tcea, idPago);
    }

    /** TCEA de un ciclo con solo compras a fin de mes: compras como salidas y el pago como entrada. */
    private BigDecimal tceaDelCiclo(EstadoCuenta e, LocalDate fechaReal, BigDecimal total) {
        List<Venta> compras = ventas.findByEstadoCuentaIdOrderByFechaHoraAsc(e.getId());
        boolean conCuotas = !cuotas.findByEstadoCuentaIdOrderByFechaVencAsc(e.getId()).isEmpty();
        if (compras.isEmpty() || conCuotas) {
            return null;
        }
        LocalDate inicio = compras.stream().map(Venta::fechaInicioInteres).min(LocalDate::compareTo).orElseThrow();
        List<Tcea.Flujo> flujos = new ArrayList<>();
        for (Venta v : compras) {
            flujos.add(new Tcea.Flujo(Fechas.dias360(inicio, v.fechaInicioInteres()), v.capitalPendiente().negate()));
        }
        LocalDate fechaCobro = fechaReal.isAfter(e.getFechaPago()) ? fechaReal : e.getFechaPago();
        flujos.add(new Tcea.Flujo(Fechas.dias360(inicio, fechaCobro), total));
        return BigDecimal.valueOf(Tcea.calcular(flujos)).setScale(7, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public TableroPagos tablero(LocalDate hoy) {
        LocalDate fecha = hoy == null ? reloj.hoy() : hoy;
        Long idTienda = UsuarioActual.idTienda();
        List<PorCobrar> pendientes = new ArrayList<>();
        BigDecimal porCobrar = BigDecimal.ZERO, vencido = BigDecimal.ZERO;
        int nPor = 0, nMora = 0;
        for (EstadoCuenta e : estados.findByClienteTiendaIdAndEstadoOrderByFechaPagoAsc(idTienda, Estados.EstadoCuenta.PENDIENTE)) {
            Mora.Resultado m = Mora.calcular(e.getTotal(), e.getTed().doubleValue(), e.getTedMor().doubleValue(),
                    e.getFechaPago(), fecha);
            int paraVencer = fecha.isAfter(e.getFechaPago()) ? 0 : Fechas.dias360(fecha, e.getFechaPago());
            pendientes.add(new PorCobrar(e.getId(), e.getCliente().getId(), e.getCliente().getNombres(), e.getFechaPago(),
                    e.getTotal(), m.total(), m.diasMora(), paraVencer));
            if (m.diasMora() > 0) {
                vencido = vencido.add(e.getTotal());
                nMora++;
            } else {
                porCobrar = porCobrar.add(e.getTotal());
                nPor++;
            }
        }
        List<PagoHistorial> historial = pagos.findByEstadoCuentaClienteTiendaIdOrderByFechaRealDescIdDesc(idTienda).stream()
                .map(p -> new PagoHistorial(p.getId(), p.getFechaReal(), p.getEstadoCuenta().getCliente().getNombres(),
                        p.getEstadoCuenta().getFechaCorte(), p.getDiasMora(), p.getTotal())).toList();
        YearMonth mes = YearMonth.from(fecha);
        List<PagoHistorial> delMes = historial.stream().filter(h -> YearMonth.from(h.fechaReal()).equals(mes)).toList();
        BigDecimal cobradoMes = delMes.stream().map(PagoHistorial::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TableroPagos(porCobrar, nPor, vencido, nMora, cobradoMes, delMes.size(), pendientes, historial);
    }
}
