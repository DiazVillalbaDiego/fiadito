package pe.upc.fiadito.pagos;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import pe.upc.fiadito.pagos.PagoDtos.*;

import java.time.LocalDate;

/**
 * Endpoints de cobros y pagos del administrador del negocio.
 */
@RestController
@RequestMapping("/api/negocio/pagos")
public class PagoController {

    private final PagoService service;

    public PagoController(PagoService service) {
        this.service = service;
    }

    @GetMapping
    public TableroPagos tablero(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hoy) {
        return service.tablero(hoy);
    }

    @PostMapping("/simular")
    public PagoVista simular(@Valid @RequestBody SimularPagoRequest req) {
        return service.simular(req);
    }

    @PostMapping
    public PagoVista registrar(@Valid @RequestBody PagoRequest req) {
        return service.registrar(req);
    }
}
