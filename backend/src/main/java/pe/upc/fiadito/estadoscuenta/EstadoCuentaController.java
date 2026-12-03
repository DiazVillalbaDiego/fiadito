package pe.upc.fiadito.estadoscuenta;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import pe.upc.fiadito.estadoscuenta.EstadoCuentaDtos.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Endpoints de estados de cuenta del administrador del negocio.
 */
@RestController
@RequestMapping("/api/negocio/estados-cuenta")
public class EstadoCuentaController {

    private final EstadoCuentaService service;

    public EstadoCuentaController(EstadoCuentaService service) {
        this.service = service;
    }

    @GetMapping
    public Tablero tablero(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hoy) {
        return service.tablero(hoy);
    }

    @GetMapping("/{id}")
    public EstadoDetalle detalle(@PathVariable Long id) {
        return service.detalle(id);
    }

    @PostMapping("/generar")
    public List<EstadoResumen> generar(@RequestBody GenerarRequest req) {
        return service.generarEnMiTienda(req);
    }
}
