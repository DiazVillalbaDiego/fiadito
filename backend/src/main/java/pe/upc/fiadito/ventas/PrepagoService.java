package pe.upc.fiadito.ventas;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.auditoria.AuditoriaService;
import pe.upc.fiadito.finanzas.*;
import pe.upc.fiadito.shared.Estados.EstadoCuota;
import pe.upc.fiadito.shared.Estados.EstadoVenta;
import pe.upc.fiadito.shared.Estados.Modalidad;
import pe.upc.fiadito.shared.NegocioException;
import pe.upc.fiadito.shared.Reloj;
import pe.upc.fiadito.ventas.Prepago.Efecto;
import pe.upc.fiadito.ventas.VentaDtos.FilaCronograma;
import pe.upc.fiadito.ventas.VentaDtos.PrepagoRequest;
import pe.upc.fiadito.ventas.VentaDtos.PrepagoVista;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pagos anticipados de una venta: cobra solo el interés de los días usados hasta la fecha del pago y el resto
 * baja el capital. En cuotas, el cliente elige si baja el monto de la cuota o el número de cuotas.
 */
@Service
public class PrepagoService {

    private final VentaService ventaService;
    private final AuditoriaService auditoria;
    private final Reloj reloj;

    public PrepagoService(VentaService ventaService, AuditoriaService auditoria, Reloj reloj) {
        this.ventaService = ventaService;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    /** Cálculo interno antes de guardar; en cuotas incluye las filas nuevas del cronograma. */
    private record Plan(PrepagoVista vista, Efecto efecto, int primeraCuota, List<MetodoFrances.Fila> filas) {
    }

    @Transactional(readOnly = true)
    public PrepagoVista simular(Long idVenta, PrepagoRequest req) {
        return calcular(ventaService.ventaDeMiTienda(idVenta), req).vista();
    }

    @Transactional
    public PrepagoVista registrar(Long idVenta, PrepagoRequest req) {
        Venta v = ventaService.ventaDeMiTienda(idVenta);
        Plan plan = calcular(v, req);
        PrepagoVista r = plan.vista();

        Prepago p = new Prepago();
        p.setVenta(v);
        p.setFechaReal(r.fechaReal());
        p.setMonto(r.monto());
        p.setInteres(r.interes());
        p.setCapital(r.capital());
        p.setDeudaAntes(r.deuda());
        p.setSaldoDespues(r.saldoDespues());
        p.setEfecto(plan.efecto());
        p.setCuotasAntes(r.cuotasAntes() == null ? null : r.cuotasAntes().shortValue());
        p.setCuotasDespues(r.cuotasDespues() == null ? null : r.cuotasDespues().shortValue());
        p.setCuotaAntes(r.cuotaAntes());
        p.setCuotaDespues(r.cuotaDespues());
        p.setRegistradoEn(reloj.ahora());
        v.getPrepagos().add(p);

        BigDecimal capitalAntes = v.capitalPendiente();
        if (v.getModalidad() == Modalidad.FIN_MES) {
            v.setSaldoCapital(r.saldoDespues());
            v.setFechaBase(r.fechaReal());
            if (r.saldoDespues().signum() == 0) {
                v.setEstado(EstadoVenta.PAGADA);
            }
        } else {
            v.setSaldoCapital(capitalAntes.subtract(r.capital()).max(BigDecimal.ZERO));
            reemplazarCuotas(v, plan);
        }
        auditoria.registrar("PAGO_ANTICIPADO", "VENTA", v.getId(),
                AuditoriaService.datos("capital_pendiente", capitalAntes, "cuotas", r.cuotasAntes(), "cuota", r.cuotaAntes()),
                AuditoriaService.datos("fecha", r.fechaReal(), "monto", r.monto(), "interes", r.interes(),
                        "capital", r.capital(), "saldo", r.saldoDespues(), "efecto", plan.efecto(),
                        "cuotas", r.cuotasDespues(), "cuota", r.cuotaDespues()));
        Venta guardada = ventaService.guardar(v);
        Long id = guardada.getPrepagos().get(guardada.getPrepagos().size() - 1).getId();
        return new PrepagoVista(r.idVenta(), r.modalidad(), r.moneda(), r.fechaReal(), r.dias(), r.capitalBase(),
                r.interes(), r.deuda(), r.monto(), r.capital(), r.saldoDespues(), r.efecto(), r.cuotasAntes(),
                r.cuotasDespues(), r.cuotaAntes(), r.cuotaDespues(), r.ahorro(), r.cronograma(), id);
    }

    /** Cambia las cuotas que aún no se cobran por las del nuevo cronograma y recalcula la TCEA. */
    private void reemplazarCuotas(Venta v, Plan plan) {
        v.getCuotas().removeIf(q -> q.getEstado() == EstadoCuota.PENDIENTE);
        for (MetodoFrances.Fila f : plan.filas()) {
            Cuota q = new Cuota();
            q.setVenta(v);
            q.setNumero((short) f.numero());
            q.setFechaVenc(f.fecha());
            q.setSaldoIni(f.saldoInicial());
            q.setInteres(f.interes());
            q.setAmortizacion(f.amortizacion());
            q.setMonto(f.cuota());
            q.setSaldoFinal(f.saldoFinal());
            v.getCuotas().add(q);
        }
        v.setNCuotas((short) (plan.primeraCuota() - 1 + plan.filas().size()));
        if (plan.efecto() == Efecto.REDUCIR_CUOTA) {
            v.setCuotaFija(plan.vista().cuotaDespues());
        }
        LocalDate compra = v.getFechaHora().toLocalDate();
        int gracia = v.getDiasGracia() == null ? 0 : v.getDiasGracia();
        List<Tcea.Flujo> flujos = new ArrayList<>();
        flujos.add(new Tcea.Flujo(0, v.getMontoTotal().negate()));
        for (Cuota q : v.getCuotas()) {
            flujos.add(new Tcea.Flujo(gracia + 30 * q.getNumero(), q.getMonto()));
        }
        for (Prepago p : v.getPrepagos()) {
            flujos.add(new Tcea.Flujo(Fechas.dias360(compra, p.getFechaReal()), p.getMonto()));
        }
        v.setTcea(BigDecimal.valueOf(Tcea.calcular(flujos)).setScale(7, RoundingMode.HALF_UP));
        if (v.getCuotas().stream().allMatch(q -> q.getEstado() == EstadoCuota.PAGADA)) {
            v.setEstado(EstadoVenta.PAGADA);
        }
    }

    private Plan calcular(Venta v, PrepagoRequest req) {
        if (v.getEstado() == EstadoVenta.PAGADA) {
            throw new NegocioException("Esta compra ya está pagada");
        }
        LocalDate fecha = req.fechaReal();
        if (fecha.isBefore(v.getFechaHora().toLocalDate())) {
            throw new NegocioException("La fecha del pago no puede ser anterior a la compra");
        }
        if (fecha.isAfter(reloj.hoy())) {
            throw new NegocioException("La fecha del pago no puede ser futura");
        }
        Prepago ultimo = v.getPrepagos().isEmpty() ? null : v.getPrepagos().get(v.getPrepagos().size() - 1);
        if (ultimo != null && fecha.isBefore(ultimo.getFechaReal())) {
            throw new NegocioException("Ya hay un pago anticipado del " + ultimo.getFechaReal() + "; registra los pagos en orden de fecha");
        }
        BigDecimal monto = Redondeo.monto(req.monto());
        return v.getModalidad() == Modalidad.FIN_MES ? finDeMes(v, fecha, monto) : enCuotas(v, fecha, monto, req.opcion(), ultimo);
    }

    /** Fin de mes: interés de los días usados desde la compra (o el último pago) hasta hoy; el resto baja el capital. */
    private Plan finDeMes(Venta v, LocalDate fecha, BigDecimal monto) {
        if (v.getEstado() != EstadoVenta.PENDIENTE) {
            throw new NegocioException("Esta compra ya está en un estado de cuenta; págala desde Pagos");
        }
        double ted = v.getTed().doubleValue();
        BigDecimal capital = v.capitalPendiente();
        int dias = Math.max(0, Fechas.dias360(v.fechaInicioInteres(), fecha));
        BigDecimal interes = InteresFinDeMes.interes(capital, ted, dias);
        BigDecimal deuda = capital.add(interes);
        validarMonto(monto, interes, deuda, v);
        BigDecimal saldo = deuda.subtract(monto);

        BigDecimal sinPagar = capital.add(InteresFinDeMes.interes(capital, ted, v.fechaInicioInteres(), v.getFechaPago()));
        BigDecimal pagando = monto.add(saldo).add(InteresFinDeMes.interes(saldo, ted, fecha, v.getFechaPago()));
        Efecto efecto = saldo.signum() == 0 ? Efecto.CANCELACION : Efecto.REDUCIR_SALDO;
        PrepagoVista vista = new PrepagoVista(v.getId(), v.getModalidad().name(), moneda(v), fecha, dias, capital,
                interes, deuda, monto, monto.subtract(interes), saldo, efecto.name(), null, null, null, null,
                sinPagar.subtract(pagando).max(BigDecimal.ZERO), List.of(), null);
        return new Plan(vista, efecto, 0, List.of());
    }

    /**
     * Cuotas: lleva el saldo de la primera cuota sin cobrar a la fecha del pago (solo los días usados),
     * descuenta el pago y vuelve a armar las cuotas que faltan con el método francés.
     */
    private Plan enCuotas(Venta v, LocalDate fecha, BigDecimal monto, String opcion, Prepago ultimo) {
        List<Cuota> pendientes = v.getCuotas().stream().filter(q -> q.getEstado() == EstadoCuota.PENDIENTE)
                .sorted(Comparator.comparing(Cuota::getNumero)).toList();
        if (pendientes.isEmpty()) {
            throw new NegocioException("Las cuotas que faltan ya están en estados de cuenta; págalas desde Pagos");
        }
        double ted = v.getTed().doubleValue();
        double tem = v.getTem().doubleValue();
        Cuota primera = pendientes.get(0);
        int j = primera.getNumero();
        LocalDate ancla = v.getFechaPago().plusMonths(j - 1);
        int dias = Fechas.dias360(ancla, fecha);
        if (j > 1) {
            dias = Math.max(0, dias);
        }
        BigDecimal deuda = Redondeo.montoPorFactor(primera.getSaldoIni(), Math.pow(1 + ted, dias));
        LocalDate inicioPeriodo = j == 1 ? v.getFechaHora().toLocalDate() : ancla;
        BigDecimal capitalBase;
        LocalDate fechaBase;
        if (ultimo != null && !ultimo.getFechaReal().isBefore(inicioPeriodo)) {
            capitalBase = ultimo.getSaldoDespues();
            fechaBase = ultimo.getFechaReal();
        } else {
            capitalBase = j == 1 ? v.getMontoTotal() : primera.getSaldoIni();
            fechaBase = inicioPeriodo;
        }
        int diasUsados = Math.max(0, Fechas.dias360(fechaBase, fecha));
        BigDecimal interes = deuda.subtract(capitalBase).max(BigDecimal.ZERO);
        validarMonto(monto, interes, deuda, v);
        BigDecimal saldo = deuda.subtract(monto);

        int cuotasAntes = pendientes.size();
        BigDecimal cuotaAntes = v.getCuotaFija();
        BigDecimal sumaAntes = pendientes.stream().map(Cuota::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
        Efecto efecto;
        List<MetodoFrances.Fila> filas;
        BigDecimal cuotaDespues;
        if (saldo.signum() == 0) {
            efecto = Efecto.CANCELACION;
            filas = List.of();
            cuotaDespues = null;
        } else {
            BigDecimal saldoAncla = Redondeo.montoPorFactor(saldo, Math.pow(1 + ted, -dias));
            int gracia = v.getDiasGracia() == null ? 0 : v.getDiasGracia();
            if ("REDUCIR_PLAZO".equals(opcion)) {
                efecto = Efecto.REDUCIR_PLAZO;
                cuotaDespues = cuotaAntes;
                int n = MetodoFrances.cuotasNecesarias(saldoAncla, tem, cuotaAntes, cuotasAntes);
                filas = MetodoFrances.filas(saldoAncla, tem, cuotaAntes, j, j + n - 1, v.getFechaPago(), gracia);
            } else {
                efecto = Efecto.REDUCIR_CUOTA;
                cuotaDespues = MetodoFrances.cuota(saldoAncla, tem, cuotasAntes);
                filas = MetodoFrances.filas(saldoAncla, tem, cuotaDespues, j, j + cuotasAntes - 1, v.getFechaPago(), gracia);
            }
        }
        BigDecimal sumaDespues = filas.stream().map(MetodoFrances.Fila::cuota).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<FilaCronograma> cronograma = filas.stream().map(f -> new FilaCronograma(f.numero(), f.fecha(),
                f.saldoInicial(), f.interes(), f.amortizacion(), f.cuota(), f.saldoFinal(), "PENDIENTE")).toList();
        PrepagoVista vista = new PrepagoVista(v.getId(), v.getModalidad().name(), moneda(v), fecha, diasUsados, capitalBase,
                interes, deuda, monto, monto.subtract(interes), saldo, efecto.name(), cuotasAntes, filas.size(),
                cuotaAntes, cuotaDespues, sumaAntes.subtract(sumaDespues.add(monto)).max(BigDecimal.ZERO), cronograma, null);
        return new Plan(vista, efecto, j, filas);
    }

    private static void validarMonto(BigDecimal monto, BigDecimal interes, BigDecimal deuda, Venta v) {
        String m = moneda(v).equals("USD") ? "US$ " : "S/ ";
        if (monto.compareTo(deuda) > 0) {
            throw new NegocioException("El monto supera lo que debe a esa fecha (" + m + deuda + ")");
        }
        if (monto.compareTo(interes) <= 0) {
            throw new NegocioException("El pago debe ser mayor que el interés de los días usados (" + m + interes + ")");
        }
    }

    private static String moneda(Venta v) {
        return v.getCliente().getCondicion().getMoneda().name();
    }
}
