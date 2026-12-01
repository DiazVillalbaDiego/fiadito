package pe.upc.fiadito.clientes;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.upc.fiadito.clientes.ClienteDtos.*;
import pe.upc.fiadito.plataforma.PlataformaDtos.EstadoRequest;

import java.time.LocalDate;
import java.util.List;

/**
 * Endpoints de clientes del administrador del negocio.
 */
@RestController
@RequestMapping("/api/negocio/clientes")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @GetMapping
    public List<ClienteResumen> listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hoy) {
        return service.listar(hoy);
    }

    @GetMapping("/{id}")
    public ClienteDetalle detalle(@PathVariable Long id,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hoy) {
        return service.detalle(id, hoy);
    }

    @PostMapping
    public ClienteGuardado crear(@Valid @RequestBody ClienteRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{id}")
    public ClienteGuardado editar(@PathVariable Long id, @Valid @RequestBody ClienteRequest req) {
        return service.editar(id, req);
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<Void> estado(@PathVariable Long id, @Valid @RequestBody EstadoRequest req) {
        service.cambiarEstado(id, req.estado());
        return ResponseEntity.noContent().build();
    }
}
