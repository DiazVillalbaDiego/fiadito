package pe.upc.fiadito.portal;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.upc.fiadito.clientes.ClienteDtos.ClienteDetalle;
import pe.upc.fiadito.ventas.VentaDtos;
import pe.upc.fiadito.ventas.VentaDtos.VentaVista;

import java.time.LocalDate;
import java.util.List;

/**
 * Endpoints de consulta para el cliente.
 */
@RestController
@RequestMapping("/api/portal")
public class PortalController {

    private final PortalService service;

    public PortalController(PortalService service) {
        this.service = service;
    }

    @GetMapping("/mi-deuda")
    public PortalService.MiDeuda miDeuda(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hoy) {
        return service.miDeuda(hoy);
    }

    @GetMapping("/cronograma")
    public List<VentaVista> cronograma() {
        return service.cronograma();
    }

    @GetMapping("/compras")
    public List<VentaDtos.VentaFila> compras() {
        return service.compras();
    }

    @GetMapping("/historial")
    public List<PortalService.Movimiento> historial() {
        return service.historial();
    }

    @GetMapping("/mis-datos")
    public ClienteDetalle misDatos() {
        return service.misDatos();
    }
}
