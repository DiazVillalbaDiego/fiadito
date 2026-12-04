package pe.upc.fiadito.ventas;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.auditoria.AuditoriaService;
import pe.upc.fiadito.clientes.Cliente;
import pe.upc.fiadito.clientes.ClienteService;
import pe.upc.fiadito.clientes.CondicionCredito;
import pe.upc.fiadito.clientes.TextoTasa;
import pe.upc.fiadito.finanzas.*;
import pe.upc.fiadito.iam.UsuarioActual;
import pe.upc.fiadito.plataforma.ParametroService;
import pe.upc.fiadito.shared.Estados.*;
import pe.upc.fiadito.shared.NegocioException;
import pe.upc.fiadito.shared.NoEncontradoException;
import pe.upc.fiadito.shared.Reloj;
import pe.upc.fiadito.tiendas.Item;
import pe.upc.fiadito.tiendas.ItemRepository;
import pe.upc.fiadito.ventas.VentaDtos.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Registra ventas al crédito: valida el límite, ubica el ciclo y, si es en cuotas, arma el cronograma.
 */
@Service
public class VentaService {

    private final VentaRepository ventas;
    private final pe.upc.fiadito.estadoscuenta.EstadoCuentaRepository estados;
    private final ItemRepository items;
    private final ClienteService clientes;
    private final ParametroService parametros;
    private final AuditoriaService auditoria;
    private final Reloj reloj;

    public VentaService(VentaRepository ventas, pe.upc.fiadito.estadoscuenta.EstadoCuentaRepository estados,
                        ItemRepository items, ClienteService clientes, ParametroService parametros,
                        AuditoriaService auditoria, Reloj reloj) {
        this.ventas = ventas;
        this.estados = estados;
        this.items = items;
        this.clientes = clientes;
        this.parametros = parametros;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    /** Resultado interno del cálculo, antes de guardar. */
    private record Calculo(Cliente cliente, List<LineaVenta> lineas, List<Item> itemsVenta, VentaVista vista,
                           MetodoFrances.Resultado frances, Fechas.Ciclo ciclo, double ted, double tem, double tedMor) {
    }

    @Transactional(readOnly = true)
    public VentaVista simular(VentaRequest req) {
        return calcular(req).vista();
    }

    @Transactional
    public VentaVista registrar(VentaRequest req) {
        Calculo c = calcular(req);
        VentaVista v = c.vista();
        Venta venta = new Venta();
        venta.setCliente(c.cliente());
        venta.setFechaHora(v.fechaHora());
        venta.setMontoTotal(v.monto());
        venta.setModalidad(Modalidad.valueOf(v.modalidad()));
        venta.setNCuotas((short) v.nCuotas());
        venta.setTed(Redondeo.tasa(c.ted()));
        venta.setTem(Redondeo.tasa(c.tem()));
        venta.setTedMor(Redondeo.tasa(c.tedMor()));
        venta.setTasaTexto(v.tasaTexto());
        venta.setTasaEspecial(v.tasaEspecial());
        venta.setFechaCorte(c.ciclo().fechaCorte());
        venta.setFechaPago(c.ciclo().fechaPago());

        for (int i = 0; i < c.lineas().size(); i++) {
            LineaVenta l = c.lineas().get(i);
            DetalleVenta d = new DetalleVenta();
            d.setVenta(venta);
            d.setItem(c.itemsVenta().get(i));
            d.setCantidad(l.cantidad());
            d.setPrecioUnitario(l.precioUnitario());
            d.setSubtotal(l.subtotal());
            venta.getDetalles().add(d);
        }
        if (c.frances() != null) {
            MetodoFrances.Resultado r = c.frances();
            venta.setDiasGracia((short) r.diasGracia());
            venta.setCapitalGracia(r.capitalCapitalizado());
            venta.setCuotaFija(r.cuota());
            venta.setTcea(BigDecimal.valueOf(r.tcea()).setScale(7, java.math.RoundingMode.HALF_UP));
            for (MetodoFrances.Fila f : r.cronograma()) {
                Cuota q = new Cuota();
                q.setVenta(venta);
                q.setNumero((short) f.numero());
                q.setFechaVenc(f.fecha());
                q.setSaldoIni(f.saldoInicial());
                q.setInteres(f.interes());
                q.setAmortizacion(f.amortizacion());
                q.setMonto(f.cuota());
                q.setSaldoFinal(f.saldoFinal());
                venta.getCuotas().add(q);
            }
        }
        venta = ventas.save(venta);
        auditoria.registrar(venta.getModalidad() == Modalidad.CUOTAS ? "VENTA_CUOTAS" : "VENTA_FIN_MES", "VENTA",
                venta.getId(), null, AuditoriaService.datos("monto_total", venta.getMontoTotal(),
                        "modalidad", venta.getModalidad(), "n_cuotas", venta.getNCuotas(), "tasa", venta.getTasaTexto(),
                        "tasa_especial", venta.getTasaEspecial(), "fecha_pago", venta.getFechaPago(),
                        "cliente", c.cliente().getDni()));
        return vista(venta);
    }

    @Transactional(readOnly = true)
    public VentaVista obtener(Long id) {
        return vista(ventaDeMiTienda(id));
    }

    /** Ventas de la tienda, de la más reciente a la más antigua. */
    @Transactional(readOnly = true)
    public List<VentaFila> listar() {
        return ventas.findByClienteTiendaIdOrderByFechaHoraDesc(UsuarioActual.idTienda()).stream()
                .map(VentaService::fila).toList();
    }

    public Venta guardar(Venta v) {
        return ventas.saveAndFlush(v);
    }

    public Venta ventaDeMiTienda(Long id) {
        return ventas.findById(id).filter(x -> x.getCliente().getTienda().getId().equals(UsuarioActual.idTienda()))
                .orElseThrow(() -> new NoEncontradoException("La venta no existe"));
    }

    private Calculo calcular(VentaRequest req) {
        Cliente cliente = clientes.clienteDeMiTienda(req.idCliente());
        if (cliente.getEstado() != EstadoRegistro.ACTIVO) {
            throw new NegocioException("El cliente está dado de baja");
        }
        CondicionCredito cc = cliente.getCondicion();
        Modalidad modalidad = Modalidad.valueOf(req.modalidad());
        int n = modalidad == Modalidad.CUOTAS ? (req.nCuotas() == null ? 0 : req.nCuotas()) : 1;
        LocalDateTime fechaHora = req.fechaHora() == null ? reloj.ahora() : req.fechaHora();
        if (fechaHora.isAfter(reloj.ahora().plusMinutes(5))) {
            throw new NegocioException("La fecha de la compra no puede ser futura");
        }

        List<LineaVenta> lineas = new ArrayList<>();
        List<Item> itemsVenta = new ArrayList<>();
        BigDecimal monto = BigDecimal.ZERO;
        boolean todosCuotas = true;
        for (ItemVenta iv : req.items()) {
            Item item = items.findByIdAndTiendaId(iv.idItem(), cliente.getTienda().getId())
                    .filter(x -> x.getEstado() == EstadoRegistro.ACTIVO)
                    .orElseThrow(() -> new NoEncontradoException("Uno de los productos no existe o está de baja"));
            BigDecimal subtotal = Redondeo.monto(item.getPrecioCredito().multiply(iv.cantidad()));
            lineas.add(new LineaVenta(item.getId(), item.getNombre(), item.getUnidad().getNombre(), iv.cantidad(),
                    item.getPrecioCredito(), subtotal, item.isPermiteCuotas()));
            itemsVenta.add(item);
            monto = monto.add(subtotal);
            todosCuotas &= item.isPermiteCuotas();
        }
        monto = Redondeo.monto(monto);

        if (modalidad == Modalidad.CUOTAS) {
            if (!todosCuotas) {
                throw new NegocioException("Hay productos que solo se pueden pagar a fin de mes; quítalos o elige fin de mes");
            }
            if (n < 1 || n > cc.getMaxMeses()) {
                throw new NegocioException("El número de cuotas debe estar entre 1 y " + cc.getMaxMeses());
            }
        }
        BigDecimal deuda = clientes.deuda(cliente.getId());
        BigDecimal disponible = cc.getLimiteCredito().subtract(deuda);
        if (monto.compareTo(disponible) > 0) {
            throw new NegocioException("La venta (S/ " + monto + ") supera el crédito disponible del cliente (S/ " + disponible + ")");
        }

        TasaPactada pactada = cc.tasa();
        TasaPactada tasa = pactada;
        if (req.valorTasa() != null && req.tipoTasa() != null && req.periodoTasa() != null) {
            tasa = TasaPactada.de(req.tipoTasa(), req.valorTasa(), req.periodoTasa(), req.capitalizacion());
        }
        boolean especial = !tasa.igualA(pactada);
        BigDecimal tope = parametros.topePara(cc.getMoneda());
        if (especial && !Tasas.dentroDelTope(tasa, tope)) {
            throw new NegocioException("La tasa de esta venta equivale a una TEA de " + TextoTasa.porcentaje(Tasas.anual(tasa))
                    + ", mayor que la tasa máxima del BCRP (" + TextoTasa.porcentaje(tope) + ")");
        }

        double ted = Tasas.diaria(tasa);
        double tem = Tasas.mensualDesdeDiaria(ted);
        double tedMor = Tasas.diaria(cc.tasaMoratoria());
        Fechas.Ciclo ciclo = Fechas.cicloDeCompra(fechaHora, cc.getDiaCorte(), cc.getHoraCorte(), cc.getDiaPago());
        if (estados.existsByClienteIdAndFechaCorte(cliente.getId(), ciclo.fechaCorte())) {
            throw new NegocioException("El estado de cuenta del corte " + ciclo.fechaCorte()
                    + " ya se generó; esta compra no puede entrar en un ciclo cerrado");
        }
        boolean despues = !java.time.YearMonth.from(fechaHora).equals(java.time.YearMonth.from(ciclo.fechaCorte()));

        Integer diasPago = null;
        BigDecimal interes = null;
        BigDecimal totalEstimado = null;
        MetodoFrances.Resultado r = null;
        List<FilaCronograma> cronograma = List.of();
        if (modalidad == Modalidad.FIN_MES) {
            diasPago = Fechas.dias360(fechaHora.toLocalDate(), ciclo.fechaPago());
            interes = InteresFinDeMes.interes(monto, ted, diasPago);
            totalEstimado = monto.add(interes);
        } else {
            r = MetodoFrances.calcular(monto, ted, n, fechaHora.toLocalDate(), ciclo.fechaPago());
            cronograma = r.cronograma().stream().map(f -> new FilaCronograma(f.numero(), f.fecha(), f.saldoInicial(),
                    f.interes(), f.amortizacion(), f.cuota(), f.saldoFinal(), "PENDIENTE")).toList();
        }
        VentaVista vista = new VentaVista(null, cliente.getId(), cliente.getNombres(), cc.getMoneda().name(), fechaHora,
                lineas, monto, cc.getLimiteCredito(), deuda, disponible, disponible.subtract(monto), modalidad.name(), n,
                cc.getMaxMeses(), todosCuotas, ciclo.fechaCorte(), cc.getHoraCorte(), ciclo.fechaPago(), despues,
                TextoTasa.de(tasa), Redondeo.tasa(ted), Redondeo.tasa(tem), "TEA " + TextoTasa.porcentaje(Tasas.anual(tasa)),
                especial, new TasaVenta(tasa.tipo().name(), tasa.valor(), tasa.periodo().name(),
                        tasa.capitalizacion() == null ? null : tasa.capitalizacion().name()),
                condiciones(cc, tope), diasPago, interes, totalEstimado,
                r == null ? null : r.diasGracia(), r == null ? null : r.capitalCapitalizado(), r == null ? null : r.cuota(),
                r == null ? null : BigDecimal.valueOf(r.tcea()).setScale(7, java.math.RoundingMode.HALF_UP),
                cronograma, monto, BigDecimal.ZERO, List.of(), null);
        return new Calculo(cliente, lineas, itemsVenta, vista, r, ciclo, ted, tem, tedMor);
    }

    /** Condiciones pactadas con el cliente que se muestran junto a la venta. */
    private static CondicionesVenta condiciones(CondicionCredito cc, BigDecimal tope) {
        return new CondicionesVenta(TextoTasa.de(cc.tasa()), "TEA " + TextoTasa.porcentaje(Tasas.anual(cc.tasa())),
                TextoTasa.de(cc.tasaMoratoria()), cc.getDiaCorte(), cc.getDiaPago(), tope);
    }

    /** Tasa con la que se hizo la venta (las ventas antiguas usan la pactada con el cliente). */
    public static String textoTasa(Venta v) {
        return v.getTasaTexto() != null ? v.getTasaTexto() : TextoTasa.de(v.getCliente().getCondicion().tasa());
    }

    /** TEA equivalente a la tasa diaria guardada en la venta. */
    public static String textoTea(Venta v) {
        return "TEA " + TextoTasa.porcentaje(Math.pow(1 + v.getTed().doubleValue(), 360) - 1);
    }

    /** Interés que falta de una compra a fin de mes, desde su fecha base hasta su fecha de pago. */
    public static BigDecimal interesPendienteFinMes(Venta v) {
        if (v.capitalPendiente().signum() == 0) {
            return Redondeo.monto(BigDecimal.ZERO);
        }
        if (v.getInteres() != null) {
            return v.getInteres();
        }
        return InteresFinDeMes.interes(v.capitalPendiente(), v.getTed().doubleValue(), v.fechaInicioInteres(), v.getFechaPago());
    }

    /** Fila resumen de una venta: ítems, tasa, interés total, lo pagado por adelantado y lo que falta pagar. */
    public static VentaFila fila(Venta v) {
        List<ItemComprado> items = v.getDetalles().stream().map(d -> new ItemComprado(d.getItem().getNombre(),
                d.getCantidad(), d.getItem().getUnidad().getNombre(), d.getPrecioUnitario(), d.getSubtotal())).toList();
        BigDecimal prepagado = v.totalPrepagado();
        BigDecimal interes;
        BigDecimal total;
        BigDecimal porPagar;
        int pagadas = 0;
        if (v.getModalidad() == Modalidad.CUOTAS) {
            BigDecimal cuotas = v.getCuotas().stream().map(Cuota::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
            total = cuotas.add(prepagado);
            interes = total.subtract(v.getMontoTotal());
            porPagar = v.getCuotas().stream().filter(q -> q.getEstado() != EstadoCuota.PAGADA)
                    .map(Cuota::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
            pagadas = (int) v.getCuotas().stream().filter(q -> q.getEstado() == EstadoCuota.PAGADA).count();
        } else {
            BigDecimal pendiente = interesPendienteFinMes(v);
            BigDecimal interesPrepagos = v.getPrepagos().stream().map(Prepago::getInteres).reduce(BigDecimal.ZERO, BigDecimal::add);
            interes = interesPrepagos.add(pendiente);
            total = v.getMontoTotal().add(interes);
            porPagar = v.getEstado() == EstadoVenta.PAGADA ? BigDecimal.ZERO : v.capitalPendiente().add(pendiente);
        }
        Cliente c = v.getCliente();
        return new VentaFila(v.getId(), v.getFechaHora(), c.getId(), c.getNombres(), v.descripcion(), items,
                v.getModalidad().name(), v.getNCuotas(), pagadas, v.getMontoTotal(), textoTasa(v), textoTea(v),
                Boolean.TRUE.equals(v.getTasaEspecial()), v.getCuotaFija(), Redondeo.monto(interes), Redondeo.monto(total),
                Redondeo.monto(prepagado), Redondeo.monto(porPagar), v.getFechaCorte(), v.getFechaPago(), v.getEstado().name());
    }

    public static PrepagoFila prepago(Prepago p) {
        return new PrepagoFila(p.getId(), p.getFechaReal(), p.getMonto(), p.getInteres(), p.getCapital(),
                p.getSaldoDespues(), p.getEfecto().name(), p.getCuotasAntes() == null ? null : p.getCuotasAntes().intValue(),
                p.getCuotasDespues() == null ? null : p.getCuotasDespues().intValue(), p.getCuotaAntes(), p.getCuotaDespues());
    }

    /** Vista de una venta ya guardada. */
    public static VentaVista vista(Venta v) {
        Cliente c = v.getCliente();
        CondicionCredito cc = c.getCondicion();
        List<LineaVenta> lineas = v.getDetalles().stream().map(d -> new LineaVenta(d.getItem().getId(),
                d.getItem().getNombre(), d.getItem().getUnidad().getNombre(), d.getCantidad(), d.getPrecioUnitario(),
                d.getSubtotal(), d.getItem().isPermiteCuotas())).toList();
        List<FilaCronograma> cronograma = v.getCuotas().stream().map(q -> new FilaCronograma(q.getNumero(),
                q.getFechaVenc(), q.getSaldoIni(), q.getInteres(), q.getAmortizacion(), q.getMonto(), q.getSaldoFinal(),
                q.getEstado().name())).toList();
        boolean finMes = v.getModalidad() == Modalidad.FIN_MES;
        Integer diasPago = finMes ? Math.max(0, Fechas.dias360(v.fechaInicioInteres(), v.getFechaPago())) : null;
        BigDecimal interes = finMes ? interesPendienteFinMes(v) : null;
        return new VentaVista(v.getId(), c.getId(), c.getNombres(), cc.getMoneda().name(), v.getFechaHora(), lineas,
                v.getMontoTotal(), cc.getLimiteCredito(), null, null, null, v.getModalidad().name(), v.getNCuotas(),
                cc.getMaxMeses(), lineas.stream().allMatch(LineaVenta::permiteCuotas), v.getFechaCorte(), cc.getHoraCorte(),
                v.getFechaPago(), false, textoTasa(v), v.getTed(), v.getTem(), textoTea(v),
                Boolean.TRUE.equals(v.getTasaEspecial()), null, condiciones(cc, null),
                diasPago, interes, interes == null ? null : v.capitalPendiente().add(interes),
                v.getDiasGracia() == null ? null : v.getDiasGracia().intValue(), v.getCapitalGracia(), v.getCuotaFija(),
                v.getTcea(), cronograma, v.capitalPendiente(), v.totalPrepagado(),
                v.getPrepagos().stream().map(VentaService::prepago).toList(), v.getEstado().name());
    }
}
