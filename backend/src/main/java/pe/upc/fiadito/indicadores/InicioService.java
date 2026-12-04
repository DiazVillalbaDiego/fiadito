package pe.upc.fiadito.indicadores;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.upc.fiadito.clientes.Cliente;
import pe.upc.fiadito.clientes.ClienteRepository;
import pe.upc.fiadito.finanzas.Tasas;
import pe.upc.fiadito.iam.UsuarioActual;
import pe.upc.fiadito.pagos.PagoDtos.PorCobrar;
import pe.upc.fiadito.pagos.PagoRepository;
import pe.upc.fiadito.pagos.PagoService;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;
import pe.upc.fiadito.shared.Estados.EstadoVenta;
import pe.upc.fiadito.shared.Reloj;
import pe.upc.fiadito.ventas.PrepagoRepository;
import pe.upc.fiadito.ventas.Venta;
import pe.upc.fiadito.ventas.VentaRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Indicadores del negocio para la pantalla de inicio: cartera, cobros, mora, ventas y rendimiento.
 */
@Service
public class InicioService {

    private final VentaRepository ventas;
    private final ClienteRepository clientes;
    private final PagoRepository pagos;
    private final PrepagoRepository prepagos;
    private final PagoService pagoService;
    private final Reloj reloj;

    public InicioService(VentaRepository ventas, ClienteRepository clientes, PagoRepository pagos,
                         PrepagoRepository prepagos, PagoService pagoService, Reloj reloj) {
        this.ventas = ventas;
        this.clientes = clientes;
        this.pagos = pagos;
        this.prepagos = prepagos;
        this.pagoService = pagoService;
        this.reloj = reloj;
    }

    public record Inicio(LocalDate hoy, BigDecimal totalFiado, long clientesConDeuda, BigDecimal limiteOtorgado,
                         int usoCartera, BigDecimal porCobrar, int estadosPorCobrar, BigDecimal enMora,
                         int clientesEnMora, int maxDiasMora, BigDecimal morosidad, BigDecimal ventasMes,
                         int nVentasMes, BigDecimal interesesCobrados, BigDecimal teaPromedio,
                         List<PorCobrar> proximos, List<PorCobrar> enMoraLista) {
    }

    @Transactional(readOnly = true)
    public Inicio inicio(LocalDate hoy) {
        LocalDate fecha = hoy == null ? reloj.hoy() : hoy;
        Long idTienda = UsuarioActual.idTienda();
        List<Cliente> activos = clientes.findByTiendaIdAndEstado(idTienda, EstadoRegistro.ACTIVO);
        BigDecimal totalFiado = ventas.deudaDeLaTienda(idTienda, EstadoVenta.PAGADA);
        long conDeuda = activos.stream().filter(c -> ventas.deudaDelCliente(c.getId(), EstadoVenta.PAGADA).signum() > 0).count();
        BigDecimal limite = activos.stream().map(c -> c.getCondicion().getLimiteCredito()).reduce(BigDecimal.ZERO, BigDecimal::add);
        int uso = limite.signum() == 0 ? 0 : totalFiado.multiply(BigDecimal.valueOf(100)).divide(limite, 0, RoundingMode.HALF_UP).intValue();

        var tablero = pagoService.tablero(fecha);
        List<PorCobrar> proximos = tablero.pendientes().stream()
                .filter(p -> p.diasMora() == 0 && p.diasParaVencer() <= 7).toList();
        List<PorCobrar> mora = tablero.pendientes().stream().filter(p -> p.diasMora() > 0).toList();
        int maxDias = mora.stream().mapToInt(PorCobrar::diasMora).max().orElse(0);
        BigDecimal morosidad = totalFiado.signum() == 0 ? BigDecimal.ZERO
                : tablero.vencido().multiply(BigDecimal.valueOf(100)).divide(totalFiado, 2, RoundingMode.HALF_UP);

        YearMonth mes = YearMonth.from(fecha);
        List<Venta> delMes = ventas.ventasDeLaTiendaEntre(idTienda, mes.atDay(1).atStartOfDay(), mes.plusMonths(1).atDay(1).atStartOfDay());
        BigDecimal ventasMes = delMes.stream().map(Venta::getMontoTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        double teaProm = activos.stream().mapToDouble(c -> Tasas.anual(c.getCondicion().tasa())).average().orElse(0);
        return new Inicio(fecha, totalFiado, conDeuda, limite, uso, tablero.porCobrar(), tablero.clientesPorCobrar(),
                tablero.vencido(), tablero.clientesEnMora(), maxDias, morosidad, ventasMes, delMes.size(),
                pagos.interesesCobrados(idTienda).add(prepagos.interesesCobrados(idTienda)),
                BigDecimal.valueOf(teaProm).setScale(7, RoundingMode.HALF_UP),
                proximos, mora);
    }
}
