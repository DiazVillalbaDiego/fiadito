package pe.upc.fiadito.ventas;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import pe.upc.fiadito.ventas.VentaDtos.PrepagoRequest;
import pe.upc.fiadito.ventas.VentaDtos.PrepagoVista;
import pe.upc.fiadito.ventas.VentaDtos.VentaFila;
import pe.upc.fiadito.ventas.VentaDtos.VentaRequest;
import pe.upc.fiadito.ventas.VentaDtos.VentaVista;

import java.util.List;

/**
 * Endpoints para listar, simular y registrar ventas al crédito y sus pagos anticipados.
 */
@RestController
@RequestMapping("/api/negocio/ventas")
public class VentaController {

    private final VentaService service;
    private final PrepagoService prepagos;

    public VentaController(VentaService service, PrepagoService prepagos) {
        this.service = service;
        this.prepagos = prepagos;
    }

    @GetMapping
    public List<VentaFila> listar() {
        return service.listar();
    }

    @PostMapping("/simular")
    public VentaVista simular(@Valid @RequestBody VentaRequest req) {
        return service.simular(req);
    }

    @PostMapping
    public VentaVista registrar(@Valid @RequestBody VentaRequest req) {
        return service.registrar(req);
    }

    @GetMapping("/{id}")
    public VentaVista obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping("/{id}/prepago/simular")
    public PrepagoVista simularPrepago(@PathVariable Long id, @Valid @RequestBody PrepagoRequest req) {
        return prepagos.simular(id, req);
    }

    @PostMapping("/{id}/prepago")
    public PrepagoVista registrarPrepago(@PathVariable Long id, @Valid @RequestBody PrepagoRequest req) {
        return prepagos.registrar(id, req);
    }
}
