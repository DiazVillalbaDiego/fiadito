package pe.upc.fiadito.ventas;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import pe.upc.fiadito.ventas.VentaDtos.VentaRequest;
import pe.upc.fiadito.ventas.VentaDtos.VentaVista;

/**
 * Endpoints para simular y registrar ventas al crédito.
 */
@RestController
@RequestMapping("/api/negocio/ventas")
public class VentaController {

    private final VentaService service;

    public VentaController(VentaService service) {
        this.service = service;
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
}
