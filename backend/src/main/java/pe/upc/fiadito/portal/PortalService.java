package pe.upc.fiadito.portal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.clientes.Cliente;
import pe.upc.fiadito.clientes.ClienteDtos.ClienteDetalle;
import pe.upc.fiadito.clientes.ClienteRepository;
import pe.upc.fiadito.clientes.ClienteService;
import pe.upc.fiadito.estadoscuenta.EstadoCuenta;
import pe.upc.fiadito.estadoscuenta.EstadoCuentaDtos.EstadoDetalle;
import pe.upc.fiadito.estadoscuenta.EstadoCuentaRepository;
import pe.upc.fiadito.estadoscuenta.EstadoCuentaService;
import pe.upc.fiadito.iam.UsuarioActual;
import pe.upc.fiadito.iam.UsuarioAutenticado;
import pe.upc.fiadito.pagos.PagoRepository;
import pe.upc.fiadito.shared.Estados;
import pe.upc.fiadito.shared.Estados.*;
import pe.upc.fiadito.shared.NoEncontradoException;
import pe.upc.fiadito.shared.Reloj;
import pe.upc.fiadito.ventas.*;
import pe.upc.fiadito.ventas.VentaDtos.VentaVista;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Consultas del cliente (vecino): su deuda, su cronograma, su historial y sus datos. Solo lectura.
 */
@Service
public class PortalService {

    private final ClienteRepository clientes;
    private final ClienteService clienteService;
    private final EstadoCuentaRepository estados;
    private final EstadoCuentaService estadoService;
    private final VentaRepository ventas;
    private final PagoRepository pagos;
    private final Reloj reloj;

    public PortalService(ClienteRepository clientes, ClienteService clienteService, EstadoCuentaRepository estados,
                         EstadoCuentaService estadoService, VentaRepository ventas, PagoRepository pagos, Reloj reloj) {
        this.clientes = clientes;
        this.clienteService = clienteService;
        this.estados = estados;
        this.estadoService = estadoService;
        this.ventas = ventas;
        this.pagos = pagos;
        this.reloj = reloj;
    }

    public record CompraAbierta(Long idVenta, java.time.LocalDateTime fechaHora, String descripcion, BigDecimal monto,
                                LocalDate fechaPago, BigDecimal interesAlPago) {
    }

    public record CuotaProxima(Long idVenta, String descripcion, int numero, int de, LocalDate fechaVenc, BigDecimal monto) {
    }

    public record MiDeuda(String tienda, String moneda, BigDecimal limite, BigDecimal deuda, BigDecimal disponible,
                          String tasaMorTexto, EstadoDetalle estadoPendiente, String situacion, int diasMora,
                          CuotaProxima proximaCuota, List<CompraAbierta> comprasDelCiclo) {
    }

    public record Movimiento(LocalDate fecha, String tipo, String descripcion, String modalidad, BigDecimal monto, String estado) {
    }

    private Cliente miCliente() {
        UsuarioAutenticado u = UsuarioActual.get();
        return clientes.findFirstByUsuarioIdAndTiendaId(u.id(), u.idTienda())
                .orElseThrow(() -> new NoEncontradoException("No encontramos tu cuenta en esta tienda"));
    }

    @Transactional(readOnly = true)
    public MiDeuda miDeuda(LocalDate hoy) {
        LocalDate fecha = hoy == null ? reloj.hoy() : hoy;
        Cliente c = miCliente();
        ClienteDetalle d = clienteService.detalleDe(c, fecha);
        EstadoDetalle pendiente = estados.findFirstByClienteIdAndEstadoOrderByFechaPagoAsc(c.getId(), Estados.EstadoCuenta.PENDIENTE)
                .map(estadoService::detalleDe).orElse(null);
        CuotaProxima cuota = ventas.findByClienteIdAndModalidadOrderByFechaHoraDesc(c.getId(), Modalidad.CUOTAS).stream()
                .flatMap(v -> v.getCuotas().stream())
                .filter(q -> q.getEstado() == EstadoCuota.PENDIENTE)
                .min(Comparator.comparing(Cuota::getFechaVenc))
                .map(q -> new CuotaProxima(q.getVenta().getId(), q.getVenta().descripcion(), q.getNumero(),
                        q.getVenta().getNCuotas(), q.getFechaVenc(), q.getMonto()))
                .orElse(null);
        List<CompraAbierta> abiertas = ventas.findByClienteIdAndModalidadOrderByFechaHoraDesc(c.getId(), Modalidad.FIN_MES).stream()
                .filter(v -> v.getEstado() == EstadoVenta.PENDIENTE)
                .map(v -> new CompraAbierta(v.getId(), v.getFechaHora(), v.descripcion(), v.capitalPendiente(), v.getFechaPago(),
                        VentaService.interesPendienteFinMes(v)))
                .toList();
        return new MiDeuda(c.getTienda().getNombre(), d.condicion().moneda(), d.condicion().limiteCredito(), d.deuda(),
                d.disponible(), d.condicion().tasaMorTexto(), pendiente, d.situacion(), d.diasMora(), cuota, abiertas);
    }

    @Transactional(readOnly = true)
    public List<VentaVista> cronograma() {
        Cliente c = miCliente();
        return ventas.findByClienteIdAndModalidadOrderByFechaHoraDesc(c.getId(), Modalidad.CUOTAS).stream()
                .map(VentaService::vista).toList();
    }

    @Transactional(readOnly = true)
    public List<Movimiento> historial() {
        Cliente c = miCliente();
        List<Movimiento> movs = new ArrayList<>();
        for (Venta v : ventas.findByClienteIdOrderByFechaHoraDesc(c.getId())) {
            movs.add(new Movimiento(v.getFechaHora().toLocalDate(), "COMPRA", "Compra #" + v.getId() + " · " + v.descripcion(),
                    v.getModalidad() == Modalidad.CUOTAS ? v.getNCuotas() + " cuotas" : "Fin de mes", v.getMontoTotal(),
                    v.getEstado().name()));
            for (Prepago p : v.getPrepagos()) {
                movs.add(new Movimiento(p.getFechaReal(), "PAGO", "Pago anticipado de la compra #" + v.getId(), null,
                        p.getMonto(), "PAGADO"));
            }
        }
        for (EstadoCuenta e : estados.findByClienteIdOrderByFechaCorteDesc(c.getId())) {
            movs.add(new Movimiento(e.getFechaCorte(), "ESTADO_CUENTA", "Estado de cuenta (corte)", null, e.getTotal(),
                    e.getEstado().name()));
        }
        pagos.findByEstadoCuentaClienteIdOrderByFechaRealDesc(c.getId()).forEach(p -> movs.add(new Movimiento(
                p.getFechaReal(), "PAGO", "Pago del estado de cuenta " + p.getEstadoCuenta().getFechaCorte(), null,
                p.getTotal(), p.getDiasMora() > 0 ? "PAGADO CON " + p.getDiasMora() + " DÍAS DE MORA" : "PAGADO")));
        movs.sort(Comparator.comparing(Movimiento::fecha).reversed());
        return movs;
    }

    /** Compras del cliente con sus ítems, tasa, interés, cuotas y pagos anticipados. */
    @Transactional(readOnly = true)
    public List<VentaDtos.VentaFila> compras() {
        return ventas.findByClienteIdOrderByFechaHoraDesc(miCliente().getId()).stream().map(VentaService::fila).toList();
    }

    @Transactional(readOnly = true)
    public ClienteDetalle misDatos() {
        return clienteService.detalleDe(miCliente(), reloj.hoy());
    }
}
